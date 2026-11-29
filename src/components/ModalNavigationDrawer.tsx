import React, { useState } from 'react';
import { Calculator, Check, Coins, GraduationCap, Ruler, Share2, Wallet, X } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import type { AngleMode } from '../engine/scientificEngine';
import type { AppMode } from '../types/app';
import { copyToClipboard } from '../utils/clipboard';
import { triggerHaptic } from '../utils/haptics';

interface ModalNavigationDrawerProps {
  isOpen: boolean;
  onClose: () => void;
  activeMode: AppMode;
  onSelectMode: (mode: AppMode) => void;
  isDarkTheme: boolean;
  onToggleDarkTheme: (dark: boolean) => void;
  defaultAngleMode: AngleMode;
  onToggleDefaultAngleMode: () => void;
  hapticsEnabled: boolean;
  onToggleHaptics: (enabled: boolean) => void;
}

const DRAWER_SPRING = {
  type: 'spring' as const,
  stiffness: 480,
  damping: 24,
  mass: 1,
};

export const ModalNavigationDrawer: React.FC<ModalNavigationDrawerProps> = ({
  isOpen,
  onClose,
  activeMode,
  onSelectMode,
  isDarkTheme,
  onToggleDarkTheme,
  defaultAngleMode,
  onToggleDefaultAngleMode,
  hapticsEnabled,
  onToggleHaptics,
}) => {
  const [sharedFeedback, setSharedFeedback] = useState(false);

  const handleShareAxion = async () => {
    triggerHaptic(hapticsEnabled);
    const shareData = {
      title: 'Axion Calculator',
      text: 'Check out Axion Calculator — a fast scientific calculator with Student Hub (CGPA & Step Solvers), Everyday Money tools, and offline-first Unit & Currency converters.',
    };
    if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
      try {
        await navigator.share(shareData);
        onClose();
        return;
      } catch {
        // Fallback cleanly to copying invite message
      }
    }
    await copyToClipboard(`${shareData.title}: ${shareData.text}`);
    setSharedFeedback(true);
    setTimeout(() => setSharedFeedback(false), 1800);
  };

  const navItems: { id: AppMode; label: string; icon: React.ReactNode }[] = [
    {
      id: 'calculator',
      label: 'Scientific Calculator',
      icon: <Calculator className="w-4 h-4" />,
    },
    {
      id: 'student',
      label: 'Student Hub',
      icon: <GraduationCap className="w-4 h-4" />,
    },
    {
      id: 'money',
      label: 'Everyday Money',
      icon: <Wallet className="w-4 h-4" />,
    },
    {
      id: 'unit',
      label: 'Unit Converter',
      icon: <Ruler className="w-4 h-4" />,
    },
    {
      id: 'currency',
      label: 'Currency Converter',
      icon: <Coins className="w-4 h-4" />,
    },
  ];

  return (
    <AnimatePresence>
      {isOpen && (
        <div
          className="fixed inset-0 z-50 flex"
          role="dialog"
          aria-modal="true"
          aria-label="Navigation menu"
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

          <motion.aside
            initial={{ x: '-100%' }}
            animate={{ x: 0 }}
            exit={{ x: '-100%' }}
            transition={{ type: 'spring', stiffness: 460, damping: 38 }}
            className="relative z-10 w-[300px] max-w-[85vw] h-full bg-[#F4F7FA] dark:bg-[#0D1119] border-r border-[#DCE3EC] dark:border-[#232D3F] flex flex-col justify-between p-5 overflow-y-auto precision-scroll shadow-2xl"
          >
            <div>
              <motion.div
                initial={{ x: -36, opacity: 0 }}
                animate={{ x: 0, opacity: 1 }}
                transition={{ ...DRAWER_SPRING, delay: 0 }}
                className="flex items-center justify-between mb-6"
              >
                <span className="text-base font-bold tracking-tight text-[#0F172A] dark:text-[#F1F5F9]">
                  Axion Precision
                </span>
                <button
                  type="button"
                  onClick={onClose}
                  aria-label="Close navigation menu"
                  className="flex items-center justify-center min-w-[40px] min-h-[40px] rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-200/70 dark:hover:bg-[#141923] transition-colors cursor-pointer"
                >
                  <X className="w-5 h-5" />
                </button>
              </motion.div>

              <div className="mb-6">
                <p className="text-xs font-medium text-slate-500 dark:text-slate-400 mb-2 px-1">
                  Modes
                </p>
                <nav className="space-y-1.5" aria-label="Primary modes">
                  {navItems.map((item, idx) => {
                    const active = activeMode === item.id;
                    return (
                      <motion.div
                        key={item.id}
                        initial={{ x: -36, opacity: 0 }}
                        animate={{ x: 0, opacity: 1 }}
                        transition={{ ...DRAWER_SPRING, delay: (idx + 1) * 0.035 }}
                      >
                        <button
                          type="button"
                          onClick={() => {
                            onSelectMode(item.id);
                            onClose();
                          }}
                          className={`relative w-full flex items-center gap-3 px-3.5 py-2.5 min-h-[44px] rounded-xl text-sm font-medium transition-colors duration-180 cursor-pointer whitespace-nowrap ${
                            active
                              ? 'text-[#007C91] dark:text-[#00E5FF]'
                              : 'text-[#334155] dark:text-[#CBD5E1] hover:bg-slate-200/60 dark:hover:bg-[#141923]'
                          }`}
                        >
                          {active && (
                            <motion.span
                              layoutId="drawer-active-pill"
                              transition={{ type: 'spring', stiffness: 520, damping: 36 }}
                              className="absolute inset-0 rounded-xl bg-[#E6F4F8] dark:bg-[#16222E] border border-[#007C91]/35 dark:border-[#00E5FF]/40"
                            />
                          )}
                          <span className="relative z-10 flex items-center gap-3">
                            {item.icon}
                            <span>{item.label}</span>
                          </span>
                        </button>
                      </motion.div>
                    );
                  })}
                </nav>
              </div>

              <motion.div
                initial={{ x: -36, opacity: 0 }}
                animate={{ x: 0, opacity: 1 }}
                transition={{ ...DRAWER_SPRING, delay: 6 * 0.035 }}
              >
                <div className="h-px bg-[#DCE3EC] dark:bg-[#232D3F] my-4" />

                <div className="space-y-4">
                  <p className="text-xs font-medium text-slate-500 dark:text-slate-400 px-1">
                    Appearance &amp; Calibration
                  </p>

                  {/* Dark / Light Mode Toggle */}
                  <div className="flex items-center justify-between px-1">
                    <label
                      htmlFor="theme-switch"
                      className="text-sm font-medium text-[#0F172A] dark:text-[#F1F5F9] cursor-pointer"
                    >
                      Dark Mode
                    </label>
                    <button
                      id="theme-switch"
                      type="button"
                      role="switch"
                      aria-checked={isDarkTheme}
                      aria-label="Toggle Dark Mode"
                      onClick={() => onToggleDarkTheme(!isDarkTheme)}
                      className={`relative inline-flex h-7 w-12 items-center rounded-full border transition-colors cursor-pointer ${
                        isDarkTheme
                          ? 'bg-[#00E5FF]/25 border-[#00E5FF]'
                          : 'bg-slate-300 border-slate-400'
                      }`}
                    >
                      <span
                        className={`inline-block h-5 w-5 rounded-full transition-transform ${
                          isDarkTheme
                            ? 'translate-x-6 bg-[#00E5FF]'
                            : 'translate-x-1 bg-white'
                        }`}
                      />
                    </button>
                  </div>

                  {/* Haptic Feedback Toggle */}
                  <div className="flex items-center justify-between px-1">
                    <label
                      htmlFor="haptic-switch"
                      className="text-sm font-medium text-[#0F172A] dark:text-[#F1F5F9] cursor-pointer"
                    >
                      Haptic Feedback
                    </label>
                    <button
                      id="haptic-switch"
                      type="button"
                      role="switch"
                      aria-checked={hapticsEnabled}
                      aria-label="Toggle Haptic Feedback"
                      onClick={() => onToggleHaptics(!hapticsEnabled)}
                      className={`relative inline-flex h-7 w-12 items-center rounded-full border transition-colors cursor-pointer ${
                        hapticsEnabled
                          ? 'bg-[#007C91]/25 dark:bg-[#00E5FF]/25 border-[#007C91] dark:border-[#00E5FF]'
                          : 'bg-slate-300 dark:bg-slate-700 border-slate-400 dark:border-slate-600'
                      }`}
                    >
                      <span
                        className={`inline-block h-5 w-5 rounded-full transition-transform ${
                          hapticsEnabled
                            ? 'translate-x-6 bg-[#007C91] dark:bg-[#00E5FF]'
                            : 'translate-x-1 bg-white dark:bg-slate-300'
                        }`}
                      />
                    </button>
                  </div>

                  {/* Default Angle Mode */}
                  <div className="flex items-center justify-between px-1">
                    <span className="text-sm font-medium text-[#0F172A] dark:text-[#F1F5F9]">
                      Default Angle
                    </span>
                    <button
                      type="button"
                      onClick={onToggleDefaultAngleMode}
                      aria-label="Toggle default angle mode"
                      className="px-3 py-1.5 min-h-[36px] rounded-xl border border-[#007C91]/35 dark:border-[#00E5FF]/35 bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] font-tnum text-xs font-semibold cursor-pointer"
                    >
                      {defaultAngleMode}
                    </button>
                  </div>
                </div>
              </motion.div>

              <motion.div
                initial={{ x: -36, opacity: 0 }}
                animate={{ x: 0, opacity: 1 }}
                transition={{ ...DRAWER_SPRING, delay: 7 * 0.035 }}
              >
                <div className="h-px bg-[#DCE3EC] dark:bg-[#232D3F] my-4" />
                <button
                  type="button"
                  onClick={() => void handleShareAxion()}
                  data-testid="share-axion-btn"
                  className="w-full flex items-center gap-3 px-3.5 py-2.5 min-h-[44px] rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] hover:border-[#007C91]/50 dark:hover:border-[#00E5FF]/50 text-sm font-medium text-[#0F172A] dark:text-[#F1F5F9] transition-colors cursor-pointer"
                >
                  {sharedFeedback ? (
                    <>
                      <Check className="w-4 h-4 text-emerald-500 shrink-0" />
                      <span className="text-[#007C91] dark:text-[#00E5FF]">Invite Copied</span>
                    </>
                  ) : (
                    <>
                      <Share2 className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF] shrink-0" />
                      <span>Share Axion</span>
                    </>
                  )}
                </button>
              </motion.div>
            </div>
          </motion.aside>
        </div>
      )}
    </AnimatePresence>
  );
};
