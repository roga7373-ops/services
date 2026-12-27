import { personApiBaseUrl } from '../config';
import { getValidToken, invalidateToken } from '../token/tokenManager';
import { fetchOrNetworkError, parseJsonResponse } from './httpJson';

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
}

const NETWORK_ERROR_PREFIX =
  'Не удалось подключиться к person-service. Проверьте, что сервис запущен и доступен.';

export async function apiRequest<T>(
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const url = `${personApiBaseUrl}${path}`;
  const serializedBody =
    options.body !== undefined ? JSON.stringify(options.body) : undefined;

  const send = (accessToken: string): Promise<Response> =>
    fetchOrNetworkError(
      url,
      {
        method: options.method ?? 'GET',
        headers: {
          Accept: 'application/json',
          ...(serializedBody !== undefined
            ? { 'Content-Type': 'application/json' }
            : {}),
          Authorization: `Bearer ${accessToken}`,
        },
        body: serializedBody,
      },
      NETWORK_ERROR_PREFIX,
    );

  let accessToken = await getValidToken();
  let response = await send(accessToken);

  if (response.status === 401) {
    invalidateToken(accessToken);
    accessToken = await getValidToken();
    response = await send(accessToken);
  }

  return parseJsonResponse<T>(response, 'Сервер вернул некорректный JSON.');
}
