import React from 'react';
import { Trash2, X } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import {
  formatExpressionForDisplay,
  formatNumberForDisplay,
} from '../engine/scientificEngine';
import type { HistoryEntry } from '../types/app';
import { triggerHaptic } from '../utils/haptics';

interface HistorySheetProps {
  isOpen: boolean;
  onClose: () => void;
  history: HistoryEntry[];
  hapticsEnabled?: boolean;
  onSelectEntry: (entry: HistoryEntry) => void;
  onDeleteEntry: (id: string) => void;
  onClearHistory: () => void;
}

export const HistorySheet: React.FC<HistorySheetProps> = ({
  isOpen,
  onClose,
  history,
  hapticsEnabled = true,
  onSelectEntry,
  onDeleteEntry,
  onClearHistory,
}) => {
  return (
    <AnimatePresence>
      {isOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-center"
          role="dialog"
          aria-modal="true"
          aria-label="Calculation History"
          data-testid="history-sheet-dialog"
        >
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.18 }}
            className="fixed inset-0 bg-black/55 backdrop-blur-xs"
            onClick={onClose}
            aria-hidden="true"
          />

          <motion.div
            initial={{ opacity: 0, y: 56 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 56 }}
            transition={{ type: 'spring', stiffness: 500, damping: 34 }}
            className="relative z-10 w-full sm:max-w-lg max-h-[80vh] flex flex-col rounded-t-3xl sm:rounded-3xl bg-[#F4F7FA] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] shadow-2xl overflow-hidden"
          >
            <div className="flex items-center justify-between px-5 py-4 border-b border-[#DCE3EC] dark:border-[#232D3F]">
              <h2 className="text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Calculation History
              </h2>
              <div className="flex items-center gap-2">
                {history.length > 0 && (
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(hapticsEnabled);
                      onClearHistory();
                    }}
                    aria-label="Clear all history"
                    data-testid="clear-history-btn"
                    className="flex items-center gap-1.5 px-3 py-1.5 min-h-[38px] rounded-xl text-xs font-medium text-[#E11D48] dark:text-[#FB7185] hover:bg-rose-500/10 transition-colors cursor-pointer"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                    <span>Clear All</span>
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => {
                    triggerHaptic(hapticsEnabled);
                    onClose();
                  }}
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
                <AnimatePresence initial={false}>
                  {history.map((item, idx) => (
                    <motion.div
                      key={item.id}
                      layout
                      initial={{ opacity: 0, y: 14 }}
                      animate={{
                        opacity: 1,
                        y: 0,
                        transition: {
                          opacity: { duration: 0.18, delay: Math.min(idx, 12) * 0.03 },
                          y: {
                            type: 'spring',
                            stiffness: 500,
                            damping: 35,
                            delay: Math.min(idx, 12) * 0.03,
                          },
                        },
                      }}
                      exit={{
                        opacity: 0,
                        scale: 0.95,
                        y: -6,
                        transition: { duration: 0.14 },
                      }}
                      transition={{ layout: { duration: 0.16 } }}
                      data-testid="history-entry-card"
                      className="flex items-stretch gap-1.5 rounded-2xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] overflow-hidden"
                    >
                      <button
                        type="button"
                        onClick={() => {
                          triggerHaptic(hapticsEnabled);
                          onDeleteEntry(item.id);
                        }}
                        aria-label={`Delete history entry ${formatExpressionForDisplay(item.expression)}`}
                        data-testid={`delete-history-${item.id}`}
                        className="flex items-center justify-center px-3 text-slate-400 hover:text-[#E11D48] dark:hover:text-[#FB7185] hover:bg-rose-500/10 transition-colors cursor-pointer shrink-0"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>

                      <motion.button
                        type="button"
                        whileTap={{ scale: 0.97 }}
                        transition={{ type: 'spring', stiffness: 700, damping: 34 }}
                        onClick={() => {
                          triggerHaptic(hapticsEnabled);
                          onSelectEntry(item);
                          onClose();
                        }}
                        data-testid={`recall-history-${item.id}`}
                        className="flex-1 text-right p-3.5 pl-1 hover:bg-slate-50/70 dark:hover:bg-[#19202C] transition-colors cursor-pointer"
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
                      </motion.button>
                    </motion.div>
                  ))}
                </AnimatePresence>
              )}
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
};
