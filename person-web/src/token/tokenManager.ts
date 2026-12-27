import { tokenConfig } from '../config';
import { ApiError, describeError } from '../api/errors';
import { fetchOrNetworkError, parseJsonResponse } from '../api/httpJson';

export interface StoredToken {
  accessToken: string;
  expiresAt: number;
  expiresIn: number;
}

export interface TokenState {
  token: StoredToken | null;
  isLoading: boolean;
  error: string | null;
}

const STORAGE_KEY = 'person-web.technical-token';
const listeners = new Set<() => void>();

function isStoredToken(value: unknown): value is StoredToken {
  if (typeof value !== 'object' || value === null) {
    return false;
  }

  const candidate = value as Record<string, unknown>;
  return (
    typeof candidate.accessToken === 'string' &&
    candidate.accessToken.length > 0 &&
    typeof candidate.expiresAt === 'number' &&
    Number.isFinite(candidate.expiresAt) &&
    candidate.expiresAt > 0 &&
    typeof candidate.expiresIn === 'number' &&
    Number.isFinite(candidate.expiresIn) &&
    candidate.expiresIn > 0
  );
}

function loadStoredToken(): StoredToken | null {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return null;
    }

    const parsed: unknown = JSON.parse(raw);
    if (isStoredToken(parsed)) {
      return parsed;
    }

    sessionStorage.removeItem(STORAGE_KEY);
    return null;
  } catch {
    return null;
  }
}

function persistToken(token: StoredToken): void {
  try {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(token));
  } catch {
    // sessionStorage может быть недоступен — токен остаётся в памяти.
  }
}

function clearPersistedToken(): void {
  try {
    sessionStorage.removeItem(STORAGE_KEY);
  } catch {
    // sessionStorage может быть недоступен.
  }
}

let currentToken: StoredToken | null = loadStoredToken();
let state: TokenState = {
  token: currentToken,
  isLoading: false,
  error: null,
};
let inflight: Promise<StoredToken> | null = null;

function updateState(patch: Partial<TokenState>): void {
  state = { ...state, ...patch };
  for (const listener of listeners) {
    listener();
  }
}

export function subscribeTokenState(listener: () => void): () => void {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

export function getTokenStateSnapshot(): TokenState {
  return state;
}

export function needsRefresh(token: StoredToken, now = Date.now()): boolean {
  const lifespanMs = token.expiresIn * 1000;
  const marginMs = Math.min(60_000, lifespanMs / 2);
  return token.expiresAt - now <= marginMs;
}

function clearTokenState(): void {
  currentToken = null;
  clearPersistedToken();
  updateState({ token: null, error: null });
}

async function requestToken(): Promise<StoredToken> {
  const response = await fetchOrNetworkError(
    tokenConfig.tokenUrl,
    {
      method: 'POST',
      headers: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        clientId: tokenConfig.clientId,
        secret: tokenConfig.secret,
      }),
    },
    'Не удалось получить технический токен: token-сервис недоступен.',
  );

  const payload = await parseJsonResponse<unknown>(
    response,
    'Token-сервис вернул некорректный JSON.',
  );

  if (typeof payload !== 'object' || payload === null) {
    throw new ApiError('Token-сервис вернул некорректный ответ.');
  }

  const record = payload as Record<string, unknown>;
  const accessToken = record.access_token;
  const expiresIn = record.expires_in;
  const tokenType = record.token_type;

  if (typeof accessToken !== 'string' || accessToken.trim() === '') {
    throw new ApiError('Token-сервис не вернул access_token.');
  }

  if (
    typeof expiresIn !== 'number' ||
    !Number.isFinite(expiresIn) ||
    expiresIn <= 0
  ) {
    throw new ApiError('Token-сервис вернул некорректный expires_in.');
  }

  if (typeof tokenType !== 'string' || tokenType.toLowerCase() !== 'bearer') {
    throw new ApiError('Token-сервис вернул неподдерживаемый token_type.');
  }

  return {
    accessToken,
    expiresIn,
    expiresAt: Date.now() + expiresIn * 1000,
  };
}

function loadFreshToken(): Promise<StoredToken> {
  if (inflight) {
    return inflight;
  }

  updateState({ isLoading: true, error: null });

  const request = requestToken()
    .then((token) => {
      currentToken = token;
      persistToken(token);
      updateState({ token, isLoading: false, error: null });
      return token;
    })
    .catch((error: unknown) => {
      updateState({ isLoading: false, error: describeError(error) });
      throw error;
    })
    .finally(() => {
      inflight = null;
    });

  inflight = request;
  return request;
}

export async function getValidToken(): Promise<string> {
  if (currentToken && !needsRefresh(currentToken)) {
    return currentToken.accessToken;
  }

  if (currentToken) {
    clearTokenState();
  }

  const token = await loadFreshToken();
  return token.accessToken;
}

export async function forceRefreshToken(): Promise<StoredToken> {
  if (inflight) {
    return inflight;
  }

  clearTokenState();
  return loadFreshToken();
}

export function invalidateToken(expectedAccessToken?: string): void {
  if (
    expectedAccessToken &&
    currentToken &&
    currentToken.accessToken !== expectedAccessToken
  ) {
    return;
  }

  clearTokenState();
}

export function maskToken(accessToken: string): string {
  if (accessToken.length <= 6) {
    return '••••••';
  }
  return `••••••${accessToken.slice(-6)}`;
}
