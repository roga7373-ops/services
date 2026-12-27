export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
export const UUID_PATTERN =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function parseEmails(input: string): string[] {
  const unique = new Set<string>();
  for (const part of input.split(/[\s,]+/)) {
    const email = part.trim();
    if (email) {
      unique.add(email);
    }
  }
  return Array.from(unique);
}

export function findInvalidEmails(emails: string[]): string[] {
  return emails.filter((email) => !EMAIL_PATTERN.test(email));
}

export function isValidUuid(value: string): boolean {
  return UUID_PATTERN.test(value);
}
