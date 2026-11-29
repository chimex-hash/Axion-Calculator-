import React, { Suspense, lazy, useCallback, useEffect, useRef, useState } from 'react';
import Decimal from 'decimal.js';
import {
  applyReciprocalToExpression,
  backspaceAtCursor,
  evaluateExpression,
  evaluateLivePreview,
  formatDecimalResult,
  insertAtCursor,
  moveCursorLeft,
  moveCursorRight,
  snapCursorToTokenBoundary,
  type AngleMode,
} from './engine/scientificEngine';
import { usePersistentState } from './hooks/usePersistentState';
import type { AppMode, HistoryEntry } from './types/app';
import { TopBar } from './components/TopBar';
import { ModalNavigationDrawer } from './components/ModalNavigationDrawer';
import { HistorySheet } from './components/HistorySheet';
import { CalculatorView } from './components/CalculatorView';

const StudentHubView = lazy(() =>
  import('./components/StudentHubView').then((m) => ({ default: m.StudentHubView }))
);
const EverydayMoneyView = lazy(() =>
  import('./components/EverydayMoneyView').then((m) => ({ default: m.EverydayMoneyView }))
);
const UnitConverterView = lazy(() =>
  import('./components/UnitConverterView').then((m) => ({ default: m.UnitConverterView }))
);
const CurrencyConverterView = lazy(() =>
  import('./components/CurrencyConverterView').then((m) => ({ default: m.CurrencyConverterView }))
);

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
  const [calcInput, setCalcInput] = useState({
    expression: '',
    cursorPosition: 0,
    justEvaluated: false,
  });
  const [previousExpression, setPreviousExpression] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [ansValue, setAnsValue] = useState('0');

  const { expression, cursorPosition, justEvaluated } = calcInput;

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
  const handleCursorChange = useCallback((position: number) => {
    setCalcInput((prev) => ({
      ...prev,
      cursorPosition: snapCursorToTokenBoundary(prev.expression, position),
      justEvaluated: false,
    }));
  }, []);

  const handleMoveCursorLeft = useCallback(() => {
    setCalcInput((prev) => ({
      ...prev,
      cursorPosition: moveCursorLeft(prev.expression, prev.cursorPosition),
      justEvaluated: false,
    }));
  }, []);

  const handleMoveCursorRight = useCallback(() => {
    setCalcInput((prev) => ({
      ...prev,
      cursorPosition: moveCursorRight(prev.expression, prev.cursorPosition),
      justEvaluated: false,
    }));
  }, []);

  const appendToken = useCallback((token: string) => {
    setErrorMessage(null);
    setCalcInput((prev) => {
      const res = insertAtCursor(
        prev.expression,
        prev.cursorPosition,
        token,
        prev.justEvaluated,
        OPERATOR_TOKENS.has(token)
      );
      return {
        expression: res.expression,
        cursorPosition: res.cursorPosition,
        justEvaluated: false,
      };
    });
  }, []);

  const handleReciprocal = useCallback(() => {
    setErrorMessage(null);
    setCalcInput((prev) => {
      const nextExpr = applyReciprocalToExpression(prev.expression);
      return {
        expression: nextExpr,
        cursorPosition: nextExpr.length,
        justEvaluated: false,
      };
    });
  }, []);

  const handleClearAll = useCallback(() => {
    setCalcInput({ expression: '', cursorPosition: 0, justEvaluated: false });
    setPreviousExpression(null);
    setErrorMessage(null);
  }, []);

  const handleBackspace = useCallback(() => {
    setErrorMessage(null);
    setCalcInput((prev) => {
      const res = backspaceAtCursor(prev.expression, prev.cursorPosition);
      return {
        expression: res.expression,
        cursorPosition: res.cursorPosition,
        justEvaluated: false,
      };
    });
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
      setCalcInput({
        expression: res.formatted,
        cursorPosition: res.formatted.length,
        justEvaluated: true,
      });
      setAnsValue(res.formatted);
      setErrorMessage(null);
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
      if (e.key === 'ArrowLeft') {
        e.preventDefault();
        handleMoveCursorLeft();
      } else if (e.key === 'ArrowRight') {
        e.preventDefault();
        handleMoveCursorRight();
      } else if (e.key >= '0' && e.key <= '9') appendToken(e.key);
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
    handleMoveCursorLeft,
    handleMoveCursorRight,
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
          hapticsEnabled={hapticsEnabled}
          onToggleAngleMode={() =>
            setAngleMode((m) => (m === 'DEG' ? 'RAD' : 'DEG'))
          }
          onOpenDrawer={() => setDrawerOpen(true)}
          onOpenHistory={() => setHistoryOpen(true)}
        />

        {mode === 'calculator' && (
          <CalculatorView
            expression={expression}
            cursorPosition={cursorPosition}
            previousExpression={previousExpression}
            livePreview={livePreview}
            errorMessage={errorMessage}
            justEvaluated={justEvaluated}
            angleMode={angleMode}
            isSecondShift={isSecondShift}
            hasMemory={hasMemory}
            hapticsEnabled={hapticsEnabled}
            isSplitPane={isSplitPane}
            onCursorChange={handleCursorChange}
            onMoveCursorLeft={handleMoveCursorLeft}
            onMoveCursorRight={handleMoveCursorRight}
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

        {mode === 'student' && (
          <Suspense
            fallback={
              <div className="flex-1 flex items-center justify-center text-sm text-slate-400">
                Loading Student Hub…
              </div>
            }
          >
            <StudentHubView isSplitPane={isSplitPane} />
          </Suspense>
        )}

        {mode === 'money' && (
          <Suspense
            fallback={
              <div className="flex-1 flex items-center justify-center text-sm text-slate-400">
                Loading Everyday Money…
              </div>
            }
          >
            <EverydayMoneyView isSplitPane={isSplitPane} />
          </Suspense>
        )}

        {mode === 'unit' && (
          <Suspense
            fallback={
              <div className="flex-1 flex items-center justify-center text-sm text-slate-400">
                Loading Unit Converter…
              </div>
            }
          >
            <UnitConverterView
              isSplitPane={isSplitPane}
              hapticsEnabled={hapticsEnabled}
            />
          </Suspense>
        )}

        {mode === 'currency' && (
          <Suspense
            fallback={
              <div className="flex-1 flex items-center justify-center text-sm text-slate-400">
                Loading Currency Converter…
              </div>
            }
          >
            <CurrencyConverterView
              isSplitPane={isSplitPane}
              hapticsEnabled={hapticsEnabled}
            />
          </Suspense>
        )}
      </main>

      <ModalNavigationDrawer
        isOpen={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        activeMode={mode}
        onSelectMode={(next) => {
          setMode(next);
          if (next !== 'calculator') setHistoryOpen(false);
        }}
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
        isOpen={historyOpen && mode === 'calculator'}
        onClose={() => setHistoryOpen(false)}
        history={history}
        onSelectEntry={(entry) => {
          setMode('calculator');
          setCalcInput({
            expression: entry.expression,
            cursorPosition: entry.expression.length,
            justEvaluated: false,
          });
          setAngleMode(entry.angleMode);
          setErrorMessage(null);
        }}
        onClearHistory={() => setHistory([])}
      />
    </div>
  );
}
