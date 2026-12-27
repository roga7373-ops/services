import type { AddressDto, IndividualDto } from '../api/types';

export function formatFullName(
  person: Pick<IndividualDto, 'lastName' | 'firstName'>,
): string {
  return `${person.lastName} ${person.firstName}`;
}

export function formatAddress(address?: AddressDto): string {
  if (!address) {
    return '—';
  }

  const parts = [
    address.country_code,
    address.city,
    address.address,
    address.zip_code,
  ]
    .map((part) => part?.trim())
    .filter((part): part is string => Boolean(part));

  return parts.length > 0 ? parts.join(', ') : '—';
}
