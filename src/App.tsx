import React, { useCallback, useEffect, useRef, useState } from 'react';
import Decimal from 'decimal.js';
import {
  applyReciprocalToExpression,
  backspaceExpression,
  evaluateExpression,
  evaluateLivePreview,
  formatDecimalResult,
  type AngleMode,
} from './engine/scientificEngine';
import { usePersistentState } from './hooks/usePersistentState';
import type { AppMode, HistoryEntry } from './types/app';
import { TopBar } from './components/TopBar';
import { ModalNavigationDrawer } from './components/ModalNavigationDrawer';
import { HistorySheet } from './components/HistorySheet';
import { CalculatorView } from './components/CalculatorView';
import { UnitConverterView } from './components/UnitConverterView';
import { CurrencyConverterView } from './components/CurrencyConverterView';

const OPERATOR_TOKENS = new Set(['+', '-', '×', '÷', '^', 'ⁿ√', 'nPr', 'nCr', '!', '%']);

export default function App() {
  // Persisted Preferences (Dark Mode default = true)
  const [isDarkTheme, setIsDarkTheme] = usePersistentState<boolean>('axion_dark_theme', true);
  const [defaultAngleMode, setDefaultAngleMode] = usePersistentState<AngleMode>('axion_default_angle', 'DEG');
  const [hapticsEnabled, setHapticsEnabled] = usePersistentState<boolean>('axion_haptics', true);
  const [memoryValue, setMemoryValue] = usePersistentState<string>('axion_memory', '0');
  const [hasMemory, setHasMemory] = usePersistentState<boolean>('axion_has_memory', false);
  const [history, setHistory] = usePersistentState<HistoryEntry[]>('axion_history', []);

  // Navigation & Overlays
  const [mode, setMode] = useState<AppMode>('calculator');
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [historyOpen, setHistoryOpen] = useState(false);

  // Calculator Session State
  const [angleMode, setAngleMode] = useState<AngleMode>(defaultAngleMode);
  const [isSecondShift, setIsSecondShift] = useState(false);
  const [expression, setExpression] = useState('');
  const [previousExpression, setPreviousExpression] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [ansValue, setAnsValue] = useState('0');
  const [justEvaluated, setJustEvaluated] = useState(false);

  // Viewport detection for adaptive portrait vs landscape / widescreen split
  const [viewport, setViewport] = useState(() => ({
    w: typeof window !== 'undefined' ? window.innerWidth : 1280,
    h: typeof window !== 'undefined' ? window.innerHeight : 800,
  }));

  useEffect(() => {
    const onResize = () => {
      setViewport({ w: window.innerWidth, h: window.innerHeight });
    };
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  // Sync Tailwind .dark class on <html>
  useEffect(() => {
    const root = document.documentElement;
    if (isDarkTheme) {
      root.classList.add('dark');
      document.body.className = 'bg-[#0A0D12] text-slate-100 antialiased selection:bg-cyan-500/30';
    } else {
      root.classList.remove('dark');
      document.body.className = 'bg-[#F4F7FA] text-slate-900 antialiased selection:bg-cyan-600/20';
    }
  }, [isDarkTheme]);

  // Predictive / BackHandler equivalent: Escape closes HistorySheet or Drawer first
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (historyOpen) {
          e.preventDefault();
          setHistoryOpen(false);
        } else if (drawerOpen) {
          e.preventDefault();
          setDrawerOpen(false);
        }
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [historyOpen, drawerOpen]);

  // Swipe-from-left-edge gesture support for ModalNavigationDrawer
  const swipeStartRef = useRef<{ x: number; y: number } | null>(null);
  const handleTouchStart = (e: React.TouchEvent) => {
    const touch = e.touches[0];
    if (touch && touch.clientX <= 32) {
      swipeStartRef.current = { x: touch.clientX, y: touch.clientY };
    } else {
      swipeStartRef.current = null;
    }
  };
  const handleTouchEnd = (e: React.TouchEvent) => {
    if (!swipeStartRef.current) return;
    const touch = e.changedTouches[0];
    if (touch) {
      const dx = touch.clientX - swipeStartRef.current.x;
      const dy = Math.abs(touch.clientY - swipeStartRef.current.y);
      if (dx > 50 && dy < 60) {
        setDrawerOpen(true);
      }
    }
    swipeStartRef.current = null;
  };

  // Calculator Actions
  const appendToken = useCallback(
    (token: string) => {
      setErrorMessage(null);
      setExpression((prev) => {
        const base = justEvaluated && !OPERATOR_TOKENS.has(token) ? '' : prev;
        return base + token;
      });
      setJustEvaluated(false);
    },
    [justEvaluated]
  );

  const handleReciprocal = useCallback(() => {
    setErrorMessage(null);
    setExpression((prev) => applyReciprocalToExpression(prev));
    setJustEvaluated(false);
  }, []);

  const handleClearAll = useCallback(() => {
    setExpression('');
    setPreviousExpression(null);
    setErrorMessage(null);
    setJustEvaluated(false);
  }, []);

  const handleBackspace = useCallback(() => {
    setErrorMessage(null);
    setExpression((prev) => backspaceExpression(prev));
    setJustEvaluated(false);
  }, []);

  const handleEvaluate = useCallback(() => {
    if (!expression.trim()) return;
    const res = evaluateExpression(expression, angleMode, ansValue);
    if (res.ok) {
      const entry: HistoryEntry = {
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
        expression,
        result: res.formatted,
        angleMode,
        timestamp: Date.now(),
      };
      setPreviousExpression(`${expression} =`);
      setExpression(res.formatted);
      setAnsValue(res.formatted);
      setErrorMessage(null);
      setJustEvaluated(true);
      setHistory((prev) => [entry, ...prev].slice(0, 100));
    } else {
      setErrorMessage(res.error);
    }
  }, [expression, angleMode, ansValue, setHistory]);

  const handleMemoryClear = () => {
    setMemoryValue('0');
    setHasMemory(false);
  };

  const handleMemoryRecall = () => {
    if (!hasMemory) return;
    appendToken(memoryValue);
  };

  const handleMemoryAdd = (subtract = false) => {
    const targetExpr = expression.trim() || ansValue;
    const res = evaluateExpression(targetExpr, angleMode, ansValue);
    if (!res.ok) return;
    const currMem = new Decimal(memoryValue || '0');
    const updated = subtract ? currMem.minus(res.value) : currMem.plus(res.value);
    setMemoryValue(formatDecimalResult(updated));
    setHasMemory(true);
  };

  // Physical keyboard support in Calculator mode
  useEffect(() => {
    if (mode !== 'calculator' || drawerOpen || historyOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (
        e.target instanceof HTMLInputElement ||
        e.target instanceof HTMLTextAreaElement
      ) {
        return;
      }
      if (e.key >= '0' && e.key <= '9') appendToken(e.key);
      else if (/^[a-zA-Z]$/.test(e.key) && !e.ctrlKey && !e.metaKey && !e.altKey) {
        appendToken(e.key);
      } else if (e.key === '.') appendToken('.');
      else if (e.key === '+') appendToken('+');
      else if (e.key === '-') appendToken('-');
      else if (e.key === '*') appendToken('×');
      else if (e.key === '/') {
        e.preventDefault();
        appendToken('÷');
      } else if (e.key === '(') appendToken('(');
      else if (e.key === ')') appendToken(')');
      else if (e.key === '^') appendToken('^');
      else if (e.key === '%') appendToken('%');
      else if (e.key === '!') appendToken('!');
      else if (e.key === 'Enter' || e.key === '=') {
        e.preventDefault();
        handleEvaluate();
      } else if (e.key === 'Backspace') {
        e.preventDefault();
        handleBackspace();
      } else if (e.key === 'Delete') {
        handleClearAll();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [
    mode,
    drawerOpen,
    historyOpen,
    appendToken,
    handleEvaluate,
    handleBackspace,
    handleClearAll,
  ]);

  const livePreview = evaluateLivePreview(expression, angleMode, ansValue);

  // Side-by-side split on wide/unfolded screens (WindowWidthSizeClass.Medium/Expanded >= 600px) or landscape
  const isSplitPane = viewport.w >= 680 || (viewport.w > viewport.h && viewport.w >= 560);

  return (
    <div
      onTouchStart={handleTouchStart}
      onTouchEnd={handleTouchEnd}
      className="h-dvh w-full bg-[#F4F7FA] dark:bg-[#0A0D12] flex flex-col overflow-hidden"
    >
      <main className="flex flex-col w-full h-full overflow-hidden">
        <TopBar
          mode={mode}
          angleMode={angleMode}
          onToggleAngleMode={() =>
            setAngleMode((m) => (m === 'DEG' ? 'RAD' : 'DEG'))
          }
          onOpenDrawer={() => setDrawerOpen(true)}
          onOpenHistory={() => setHistoryOpen(true)}
        />

        {mode === 'calculator' && (
          <CalculatorView
            expression={expression}
            previousExpression={previousExpression}
            livePreview={livePreview}
            errorMessage={errorMessage}
            justEvaluated={justEvaluated}
            angleMode={angleMode}
            isSecondShift={isSecondShift}
            hasMemory={hasMemory}
            hapticsEnabled={hapticsEnabled}
            isSplitPane={isSplitPane}
            onToggleAngleMode={() =>
              setAngleMode((m) => (m === 'DEG' ? 'RAD' : 'DEG'))
            }
            onToggleSecondShift={() => setIsSecondShift((s) => !s)}
            onAppendToken={appendToken}
            onReciprocal={handleReciprocal}
            onClearAll={handleClearAll}
            onBackspace={handleBackspace}
            onEvaluate={handleEvaluate}
            onMemoryClear={handleMemoryClear}
            onMemoryRecall={handleMemoryRecall}
            onMemoryAdd={handleMemoryAdd}
          />
        )}

        {mode === 'unit' && (
          <UnitConverterView
            isSplitPane={isSplitPane}
            hapticsEnabled={hapticsEnabled}
          />
        )}

        {mode === 'currency' && (
          <CurrencyConverterView
            isSplitPane={isSplitPane}
            hapticsEnabled={hapticsEnabled}
          />
        )}
      </main>

      <ModalNavigationDrawer
        isOpen={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        activeMode={mode}
        onSelectMode={(next) => setMode(next)}
        onOpenHistory={() => setHistoryOpen(true)}
        isDarkTheme={isDarkTheme}
        onToggleDarkTheme={(dark) => setIsDarkTheme(dark)}
        defaultAngleMode={defaultAngleMode}
        onToggleDefaultAngleMode={() => {
          const next = defaultAngleMode === 'DEG' ? 'RAD' : 'DEG';
          setDefaultAngleMode(next);
          setAngleMode(next);
        }}
        hapticsEnabled={hapticsEnabled}
        onToggleHaptics={(v) => setHapticsEnabled(v)}
      />

      <HistorySheet
        isOpen={historyOpen}
        onClose={() => setHistoryOpen(false)}
        history={history}
        onSelectEntry={(entry) => {
          setMode('calculator');
          setExpression(entry.expression);
          setAngleMode(entry.angleMode);
          setErrorMessage(null);
          setJustEvaluated(false);
        }}
        onClearHistory={() => setHistory([])}
      />
    </div>
  );
}
