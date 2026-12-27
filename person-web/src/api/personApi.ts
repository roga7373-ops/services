import { apiRequest } from './http';
import type {
  IndividualDto,
  IndividualPageDto,
  IndividualUpdateDto,
  IndividualWriteDto,
  IndividualWriteResponseDto,
} from './types';

export const personApi = {
  register(dto: IndividualWriteDto): Promise<IndividualWriteResponseDto> {
    return apiRequest<IndividualWriteResponseDto>('/v1/persons', {
      method: 'POST',
      body: dto,
    });
  },

  searchByEmails(emails: string[]): Promise<IndividualPageDto> {
    const query = emails
      .map((email) => `email=${encodeURIComponent(email)}`)
      .join('&');
    return apiRequest<IndividualPageDto>(`/v1/persons?${query}`);
  },

  findById(id: string): Promise<IndividualDto> {
    return apiRequest<IndividualDto>(`/v1/persons/${encodeURIComponent(id)}`);
  },

  update(
    id: string,
    dto: IndividualUpdateDto,
  ): Promise<IndividualWriteResponseDto> {
    return apiRequest<IndividualWriteResponseDto>(
      `/v1/persons/${encodeURIComponent(id)}`,
      {
        method: 'PUT',
        body: dto,
      },
    );
  },

  delete(id: string): Promise<void> {
    return apiRequest<void>(`/v1/persons/${encodeURIComponent(id)}`, {
      method: 'DELETE',
    });
  },

  compensateRegistration(id: string): Promise<void> {
    return apiRequest<void>(
      `/v1/persons/compensate-registration/${encodeURIComponent(id)}`,
      {
        method: 'DELETE',
      },
    );
  },
};
