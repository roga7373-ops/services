import { personApiBaseUrl } from '../config';
import { getValidToken, invalidateToken } from '../token/tokenManager';
import { ApiError, toApiError, toNetworkError } from './errors';

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
}

export async function apiRequest<T>(
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const url = `${personApiBaseUrl}${path}`;
  const serializedBody =
    options.body !== undefined ? JSON.stringify(options.body) : undefined;

  const send = async (accessToken: string): Promise<Response> => {
    try {
      return await fetch(url, {
        method: options.method ?? 'GET',
        headers: {
          Accept: 'application/json',
          ...(serializedBody !== undefined
            ? { 'Content-Type': 'application/json' }
            : {}),
          Authorization: `Bearer ${accessToken}`,
        },
        body: serializedBody,
      });
    } catch (error) {
      throw toNetworkError(
        error,
        'Не удалось подключиться к person-service. Проверьте, что сервис запущен и доступен.',
      );
    }
  };

  let accessToken = await getValidToken();
  let response = await send(accessToken);

  if (response.status === 401) {
    invalidateToken(accessToken);
    accessToken = await getValidToken();
    response = await send(accessToken);
  }

  if (!response.ok) {
    throw await toApiError(response);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  const text = await response.text();
  if (!text) {
    return undefined as T;
  }

  try {
    return JSON.parse(text) as T;
  } catch {
    throw new ApiError('Сервер вернул некорректный JSON.');
  }
}
