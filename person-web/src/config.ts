const DEFAULT_TOKEN_CLIENT_ID = 'service-a';
const DEFAULT_TOKEN_SECRET = 'service-a-secret';

export const tokenConfig = {
  clientId: import.meta.env.VITE_TOKEN_CLIENT_ID?.trim() || DEFAULT_TOKEN_CLIENT_ID,
  secret: import.meta.env.VITE_TOKEN_SECRET?.trim() || DEFAULT_TOKEN_SECRET,
  tokenUrl: '/auth/v1/keycloak/tech/token',
};

export const personApiBaseUrl = '/api';
