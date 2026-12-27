import type {
  AddressDto,
  AddressWriteDto,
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

export const ADDRESS_FIELDS = [
  'address',
  'zip_code',
  'city',
  'country_code',
] as const;

type AddressFieldName = (typeof ADDRESS_FIELDS)[number];
type AddressFields = Partial<Record<AddressFieldName, string | undefined>>;

function trimmed(value: string | undefined): string {
  return value?.trim() ?? '';
}

function normalizeAge(age: number | null | undefined): number | undefined {
  return typeof age === 'number' && Number.isFinite(age) ? age : undefined;
}

function toTrimmedAddress(source: AddressFields): AddressWriteDto {
  const address = {} as AddressWriteDto;
  for (const field of ADDRESS_FIELDS) {
    address[field] = trimmed(source[field]);
  }
  return address;
}

function addressHasAnyValue(address: AddressWriteDto): boolean {
  return ADDRESS_FIELDS.some((field) => address[field].length > 0);
}

function buildBaseDto(values: PersonFormValues) {
  return {
    firstName: trimmed(values.firstName),
    lastName: trimmed(values.lastName),
    email: trimmed(values.email),
    passport_number: trimmed(values.passport_number),
    phone_number: trimmed(values.phone_number),
  };
}

export function buildCreateDto(values: PersonFormValues): IndividualWriteDto {
  const dto: IndividualWriteDto = {
    ...buildBaseDto(values),
    address: toTrimmedAddress(values),
  };

  const age = normalizeAge(values.age);
  if (age !== undefined) {
    dto.age = age;
  }

  return dto;
}

export function buildUpdateDto(values: PersonFormValues): IndividualUpdateDto {
  const dto: IndividualUpdateDto = buildBaseDto(values);

  const age = normalizeAge(values.age);
  if (age !== undefined) {
    dto.age = age;
  }

  const address = toTrimmedAddress(values);
  if (addressHasAnyValue(address)) {
    dto.address = address;
  }

  return dto;
}

function addressFieldsFrom(source: AddressDto) {
  const result = {} as Record<AddressFieldName, string>;
  for (const field of ADDRESS_FIELDS) {
    result[field] = source[field] ?? '';
  }
  return result;
}

export function personToFormValues(person: IndividualDto): PersonFormValues {
  const address = person.address ?? {};
  return {
    firstName: person.firstName ?? '',
    lastName: person.lastName ?? '',
    email: person.email ?? '',
    passport_number: person.passport_number ?? '',
    phone_number: person.phone_number ?? '',
    age: person.age ?? null,
    ...addressFieldsFrom(address),
  };
}

export function getAddressValues(values: AddressFields): AddressWriteDto {
  return toTrimmedAddress(values);
}
