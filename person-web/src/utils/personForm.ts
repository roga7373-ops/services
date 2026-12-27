import type {
  AddressDto,
  IndividualDto,
  IndividualUpdateDto,
  IndividualWriteDto,
} from '../api/types';

export interface PersonFormValues {
  firstName: string;
  lastName: string;
  email: string;
  passport_number: string;
  phone_number: string;
  age?: number | null;
  address?: string;
  zip_code?: string;
  city?: string;
  country_code?: string;
}

export type SavedIdSource = 'registration' | 'update';

export interface SavedIdEntry {
  id: string;
  source: SavedIdSource;
  createdAt: number;
}

export const ADDRESS_FIELDS = [
  'address',
  'zip_code',
  'city',
  'country_code',
] as const;

type AddressFormFields = Pick<
  PersonFormValues,
  (typeof ADDRESS_FIELDS)[number]
>;

function trimmed(value: string | undefined): string {
  return value?.trim() ?? '';
}

function normalizeAge(age: number | null | undefined): number | undefined {
  return typeof age === 'number' && Number.isFinite(age) ? age : undefined;
}

function buildTrimmedAddress(values: PersonFormValues) {
  return {
    address: trimmed(values.address),
    zip_code: trimmed(values.zip_code),
    city: trimmed(values.city),
    country_code: trimmed(values.country_code),
  };
}

function addressHasAnyValue(address: ReturnType<typeof buildTrimmedAddress>) {
  return Object.values(address).some((value) => value.length > 0);
}

export function buildCreateDto(values: PersonFormValues): IndividualWriteDto {
  const dto: IndividualWriteDto = {
    firstName: trimmed(values.firstName),
    lastName: trimmed(values.lastName),
    email: trimmed(values.email),
    passport_number: trimmed(values.passport_number),
    phone_number: trimmed(values.phone_number),
    address: buildTrimmedAddress(values),
  };

  const age = normalizeAge(values.age);
  if (age !== undefined) {
    dto.age = age;
  }

  return dto;
}

export function buildUpdateDto(values: PersonFormValues): IndividualUpdateDto {
  const dto: IndividualUpdateDto = {
    firstName: trimmed(values.firstName),
    lastName: trimmed(values.lastName),
    email: trimmed(values.email),
    passport_number: trimmed(values.passport_number),
    phone_number: trimmed(values.phone_number),
  };

  const age = normalizeAge(values.age);
  if (age !== undefined) {
    dto.age = age;
  }

  const address = buildTrimmedAddress(values);
  if (addressHasAnyValue(address)) {
    dto.address = address;
  }

  return dto;
}

export function personToFormValues(person: IndividualDto): PersonFormValues {
  const address: AddressDto = person.address ?? {};
  return {
    firstName: person.firstName ?? '',
    lastName: person.lastName ?? '',
    email: person.email ?? '',
    passport_number: person.passport_number ?? '',
    phone_number: person.phone_number ?? '',
    age: person.age ?? null,
    address: address.address ?? '',
    zip_code: address.zip_code ?? '',
    city: address.city ?? '',
    country_code: address.country_code ?? '',
  };
}

export function getAddressValues(values: AddressFormFields) {
  return {
    address: trimmed(values.address),
    zip_code: trimmed(values.zip_code),
    city: trimmed(values.city),
    country_code: trimmed(values.country_code),
  };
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
