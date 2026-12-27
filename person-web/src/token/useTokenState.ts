import { useSyncExternalStore } from 'react';
import { getTokenStateSnapshot, subscribeTokenState } from './tokenManager';

export function useTokenState() {
  return useSyncExternalStore(
    subscribeTokenState,
    getTokenStateSnapshot,
    getTokenStateSnapshot,
  );
}
