export interface FieldErrorResponseDto {
  field?: string | null;
  message?: string | null;
}

export interface ErrorResponseDto {
  timestamp?: string;
  status?: number;
  error?: string;
  message?: string;
  path?: string;
  fieldErrors?: FieldErrorResponseDto[];
}

export interface AddressWriteDto {
  address: string;
  zip_code: string;
  city: string;
  country_code: string;
}

export interface AddressDto {
  address?: string;
  zip_code?: string;
  city?: string;
  country_code?: string;
}

export interface IndividualWriteDto {
  firstName: string;
  lastName: string;
  email: string;
  passport_number: string;
  phone_number: string;
  address: AddressWriteDto;
  age?: number;
}

export interface IndividualUpdateDto {
  firstName: string;
  lastName: string;
  email: string;
  passport_number: string;
  phone_number: string;
  address?: AddressWriteDto;
  age?: number;
}

export interface IndividualWriteResponseDto {
  id: string;
}

export interface IndividualDto {
  firstName: string;
  lastName: string;
  email: string;
  passport_number: string;
  phone_number: string;
  address?: AddressDto;
  age?: number;
}

export interface IndividualPageDto {
  items?: IndividualDto[];
}
