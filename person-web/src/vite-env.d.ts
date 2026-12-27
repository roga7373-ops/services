/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_TOKEN_CLIENT_ID?: string;
  readonly VITE_TOKEN_SECRET?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
