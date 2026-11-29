import React from 'react';
import { History, Menu } from 'lucide-react';
import type { AngleMode } from '../engine/scientificEngine';
import type { AppMode } from '../types/app';
import { triggerHaptic } from '../utils/haptics';

interface TopBarProps {
  mode: AppMode;
  angleMode: AngleMode;
  hapticsEnabled: boolean;
  onToggleAngleMode: () => void;
  onOpenDrawer: () => void;
  onOpenHistory: () => void;
}

const MODE_TITLES: Record<AppMode, string> = {
  calculator: 'Scientific Calculator',
  student: 'Student Hub',
  money: 'Everyday Money',
  unit: 'Unit Converter',
  currency: 'Currency Converter',
};

export const TopBar: React.FC<TopBarProps> = ({
  mode,
  angleMode,
  hapticsEnabled,
  onToggleAngleMode,
  onOpenDrawer,
  onOpenHistory,
}) => {
  return (
    <header className="flex items-center justify-between px-3 sm:px-5 py-2.5 shrink-0">
      <button
        type="button"
        onClick={() => {
          triggerHaptic(hapticsEnabled);
          onOpenDrawer();
        }}
        aria-label="Open navigation menu"
        className="flex items-center justify-center min-w-[44px] min-h-[44px] rounded-xl text-[#0F172A] dark:text-[#F1F5F9] hover:bg-slate-200/60 dark:hover:bg-[#141923] transition-colors cursor-pointer"
      >
        <Menu className="w-5 h-5" />
      </button>

      {mode === 'calculator' ? (
        <button
          type="button"
          onClick={() => {
            triggerHaptic(hapticsEnabled);
            onToggleAngleMode();
          }}
          aria-label={`Angle mode ${angleMode}, tap to switch`}
          data-testid="angle-mode-toggle"
          className="px-4 py-1.5 min-h-[36px] rounded-full border border-[#007C91]/35 dark:border-[#00E5FF]/35 bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] font-tnum text-xs font-semibold tracking-wider hover:opacity-90 active:scale-[0.96] transition-all cursor-pointer whitespace-nowrap"
        >
          {angleMode}
        </button>
      ) : (
        <h1 className="text-sm sm:text-base font-semibold text-[#0F172A] dark:text-[#F1F5F9] whitespace-nowrap">
          {MODE_TITLES[mode]}
        </h1>
      )}

      {mode === 'calculator' ? (
        <button
          type="button"
          onClick={() => {
            triggerHaptic(hapticsEnabled);
            onOpenHistory();
          }}
          aria-label="Open calculation history"
          data-testid="top-history-btn"
          className="flex items-center justify-center min-w-[44px] min-h-[44px] rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-200/60 dark:hover:bg-[#141923] transition-colors cursor-pointer"
        >
          <History className="w-5 h-5" />
        </button>
      ) : (
        <div className="min-w-[44px] min-h-[44px]" aria-hidden="true" />
      )}
    </header>
  );
};
