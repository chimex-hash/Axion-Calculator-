import type { AngleMode } from '../engine/scientificEngine';

export type AppMode = 'calculator' | 'unit' | 'currency';

export interface HistoryEntry {
  id: string;
  expression: string;
  result: string;
  angleMode: AngleMode;
  timestamp: number;
}
