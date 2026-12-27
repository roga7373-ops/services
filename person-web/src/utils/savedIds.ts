export type SavedIdSource = 'registration' | 'update';

export interface SavedIdEntry {
  id: string;
  source: SavedIdSource;
}
