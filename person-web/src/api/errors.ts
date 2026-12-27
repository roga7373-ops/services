import type { ErrorResponseDto, FieldErrorResponseDto } from './types';

export class ApiError extends Error {
  readonly status?: number;
  readonly fieldErrors: FieldErrorResponseDto[];

  constructor(
    message: string,
    options?: { status?: number; fieldErrors?: FieldErrorResponseDto[] },
  ) {
    super(message);
    this.name = 'ApiError';
    this.status = options?.status;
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

function isErrorResponseDto(value: unknown): value is ErrorResponseDto {
  return typeof value === 'object' && value !== null;
}

export async function toApiError(response: Response): Promise<ApiError> {
  const payload = await readResponsePayload(response);
  let serverMessage = '';
  let fieldErrors: FieldErrorResponseDto[] = [];

  if (isErrorResponseDto(payload)) {
    const errorPayload = payload;
    const message = errorPayload.message?.trim();
    const error = errorPayload.error?.trim();
    serverMessage = message || error || '';
    if (Array.isArray(errorPayload.fieldErrors)) {
      fieldErrors = errorPayload.fieldErrors;
    }
  } else if (typeof payload === 'string' && payload.trim()) {
    serverMessage = payload.trim().slice(0, 300);
  }

  const fallback = response.statusText || 'Ошибка запроса';
  const statusLabel = `Ошибка ${response.status}`;
  const message = `${statusLabel}: ${serverMessage || fallback}`;
  return new ApiError(message, { status: response.status, fieldErrors });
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
