import React from 'react';
import { Trash2, X } from 'lucide-react';
import {
  formatExpressionForDisplay,
  formatNumberForDisplay,
} from '../engine/scientificEngine';
import type { HistoryEntry } from '../types/app';

interface HistorySheetProps {
  isOpen: boolean;
  onClose: () => void;
  history: HistoryEntry[];
  onSelectEntry: (entry: HistoryEntry) => void;
  onClearHistory: () => void;
}

export const HistorySheet: React.FC<HistorySheetProps> = ({
  isOpen,
  onClose,
  history,
  onSelectEntry,
  onClearHistory,
}) => {
  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center"
      role="dialog"
      aria-modal="true"
      aria-label="Calculation History"
    >
      <div
        className="fixed inset-0 bg-black/55 backdrop-blur-xs"
        onClick={onClose}
        aria-hidden="true"
      />

      <div className="relative z-10 w-full sm:max-w-lg max-h-[80vh] flex flex-col rounded-t-3xl sm:rounded-3xl bg-[#F4F7FA] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] shadow-2xl overflow-hidden">
        <div className="flex items-center justify-between px-5 py-4 border-b border-[#DCE3EC] dark:border-[#232D3F]">
          <h2 className="text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
            Calculation History
          </h2>
          <div className="flex items-center gap-2">
            {history.length > 0 && (
              <button
                type="button"
                onClick={onClearHistory}
                aria-label="Clear all history"
                className="flex items-center gap-1.5 px-3 py-1.5 min-h-[38px] rounded-xl text-xs font-medium text-[#E11D48] dark:text-[#FB7185] hover:bg-rose-500/10 transition-colors cursor-pointer"
              >
                <Trash2 className="w-3.5 h-3.5" />
                <span>Clear</span>
              </button>
            )}
            <button
              type="button"
              onClick={onClose}
              aria-label="Close history"
              className="flex items-center justify-center min-w-[40px] min-h-[40px] rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-200/60 dark:hover:bg-[#141923] transition-colors cursor-pointer"
            >
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        <div className="flex-1 overflow-y-auto precision-scroll p-4 space-y-2">
          {history.length === 0 ? (
            <div className="py-12 text-center text-sm text-slate-500 dark:text-slate-400">
              No calculations saved yet.
            </div>
          ) : (
            history.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => {
                  onSelectEntry(item);
                  onClose();
                }}
                className="w-full text-right p-3.5 rounded-2xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] hover:border-[#007C91] dark:hover:border-[#00E5FF] transition-colors cursor-pointer"
              >
                <div className="flex items-center justify-between text-xs text-slate-400 dark:text-slate-500 mb-1">
                  <span>{item.angleMode}</span>
                  <span>
                    {new Date(item.timestamp).toLocaleTimeString([], {
                      hour: '2-digit',
                      minute: '2-digit',
                    })}
                  </span>
                </div>
                <p className="font-tnum text-sm text-slate-600 dark:text-slate-300 break-all">
                  {formatExpressionForDisplay(item.expression)}
                </p>
                <p className="font-tnum text-lg font-semibold text-[#007C91] dark:text-[#00E5FF] mt-0.5 break-all">
                  = {formatNumberForDisplay(item.result)}
                </p>
              </button>
            ))
          )}
        </div>
      </div>
    </div>
  );
};
