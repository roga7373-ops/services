import { ApiError, toApiError, toNetworkError } from './errors';

export async function fetchOrNetworkError(
  url: string,
  init: RequestInit,
  networkErrorPrefix: string,
): Promise<Response> {
  try {
    return await fetch(url, init);
  } catch (error) {
    throw toNetworkError(error, networkErrorPrefix);
  }
}

export async function parseJsonResponse<T>(
  response: Response,
  invalidJsonMessage: string,
): Promise<T> {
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
    throw new ApiError(invalidJsonMessage);
  }
}
