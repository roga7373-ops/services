import type { FieldErrorResponseDto } from './types';

export class ApiError extends Error {
  readonly fieldErrors: FieldErrorResponseDto[];

  constructor(
    message: string,
    options?: { fieldErrors?: FieldErrorResponseDto[] },
  ) {
    super(message);
    this.name = 'ApiError';
    this.fieldErrors = options?.fieldErrors ?? [];
  }
}

async function readResponsePayload(response: Response): Promise<unknown> {
  const text = await response.text();
  if (!text) {
    return null;
  }

  try {
    return JSON.parse(text) as unknown;
  } catch {
    return text;
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null;
}

export async function toApiError(response: Response): Promise<ApiError> {
  if (response.status >= 500) {
    return new ApiError(
      `Ошибка ${response.status}: Внутренняя ошибка сервиса. Попробуйте позже.`,
    );
  }

  const payload = await readResponsePayload(response);
  let serverMessage = '';
  let fieldErrors: FieldErrorResponseDto[] = [];

  if (isRecord(payload)) {
    const message =
      typeof payload.message === 'string' ? payload.message.trim() : '';
    const error =
      typeof payload.error === 'string' ? payload.error.trim() : '';
    serverMessage = message || error || '';
    if (Array.isArray(payload.fieldErrors)) {
      fieldErrors = payload.fieldErrors as FieldErrorResponseDto[];
    }
  } else if (typeof payload === 'string' && payload.trim()) {
    serverMessage = payload.trim().slice(0, 300);
  }

  const fallback = response.statusText || 'Ошибка запроса';
  const statusLabel = `Ошибка ${response.status}`;
  const message = `${statusLabel}: ${serverMessage || fallback}`;
  return new ApiError(message, { fieldErrors });
}

export function toNetworkError(error: unknown, prefix: string): ApiError {
  const details = error instanceof Error && error.message ? ` (${error.message})` : '';
  return new ApiError(`${prefix}${details}`);
}

export function describeError(error: unknown): string {
  if (typeof error === 'string') {
    return error;
  }

  if (error instanceof ApiError) {
    const lines = [error.message];
    if (error.fieldErrors.length > 0) {
      lines.push('Ошибки полей:');
      for (const fieldError of error.fieldErrors) {
        const field = fieldError.field?.trim();
        const message = fieldError.message?.trim() || 'ошибка поля';
        lines.push(field ? `${field}: ${message}` : message);
      }
    }
    return lines.join('\n');
  }

  if (error instanceof Error) {
    return error.message;
  }

  return 'Неизвестная ошибка';
}
