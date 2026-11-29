import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowUpRight,
  Check,
  ChevronLeft,
  ChevronRight,
  Coins,
  Copy,
  Receipt,
  Ruler,
  Wallet,
} from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import {
  formatExpressionForDisplay,
  formatExpressionWithMapping,
  formatNumberForDisplay,
  resolveTransferableNumericResult,
} from '../engine/scientificEngine';
import { copyToClipboard } from '../utils/clipboard';
import { triggerHaptic } from '../utils/haptics';

interface OverheadStackedDisplayProps {
  expression: string;
  cursorPosition: number;
  onCursorChange: (position: number) => void;
  onMoveCursorLeft: () => void;
  onMoveCursorRight: () => void;
  livePreview: string | null;
  errorMessage: string | null;
  previousExpression: string | null;
  justEvaluated: boolean;
  hapticsEnabled?: boolean;
  onUseInBillTax?: (value: string) => void;
  onUseInExpenseScratchpad?: (value: string) => void;
  onUseInCurrency?: (value: string) => void;
  onUseInUnit?: (value: string) => void;
}

export const OverheadStackedDisplay: React.FC<OverheadStackedDisplayProps> = ({
  expression,
  cursorPosition,
  onCursorChange,
  onMoveCursorLeft,
  onMoveCursorRight,
  livePreview,
  errorMessage,
  previousExpression,
  justEvaluated,
  hapticsEnabled = true,
  onUseInBillTax,
  onUseInExpenseScratchpad,
  onUseInCurrency,
  onUseInUnit,
}) => {
  const scrollContainerRef = useRef<HTMLDivElement>(null);
  const activeExprRef = useRef<HTMLParagraphElement>(null);
  const cursorRef = useRef<HTMLSpanElement>(null);
  const useInMenuRef = useRef<HTMLDivElement>(null);
  const [copied, setCopied] = useState(false);
  const [useInOpen, setUseInOpen] = useState(false);
  const hadNonEmptyRef = useRef(false);
  const [clearPulse, setClearPulse] = useState(0);

  useEffect(() => {
    if (!expression && !previousExpression && hadNonEmptyRef.current) {
      setClearPulse((c) => c + 1);
    }
    hadNonEmptyRef.current = Boolean(expression);
  }, [expression, previousExpression]);

  useEffect(() => {
    if (!useInOpen) return;
    const onPointerDown = (e: MouseEvent) => {
      if (useInMenuRef.current && !useInMenuRef.current.contains(e.target as Node)) {
        setUseInOpen(false);
      }
    };
    document.addEventListener('mousedown', onPointerDown);
    return () => document.removeEventListener('mousedown', onPointerDown);
  }, [useInOpen]);

  const mapping = useMemo(
    () => formatExpressionWithMapping(expression),
    [expression]
  );

  const clampedRawCursor = Math.max(0, Math.min(expression.length, cursorPosition));
  const displayCursorOffset = expression
    ? Math.max(
        0,
        Math.min(
          mapping.formatted.length,
          mapping.rawToDisplay[clampedRawCursor] ?? mapping.formatted.length
        )
      )
    : 0;

  useEffect(() => {
    const el = scrollContainerRef.current;
    if (!el) return;
    if (clampedRawCursor >= expression.length) {
      el.scrollTop = el.scrollHeight;
    } else {
      cursorRef.current?.scrollIntoView({ block: 'nearest' });
    }
  }, [expression, clampedRawCursor, displayCursorOffset]);

  const copyableValue =
    livePreview !== null ? livePreview : expression ? expression : null;

  const transferableResult = useMemo(
    () =>
      resolveTransferableNumericResult(
        expression,
        livePreview,
        errorMessage,
        justEvaluated
      ),
    [expression, livePreview, errorMessage, justEvaluated]
  );

  const hasTransferTargets = Boolean(
    onUseInBillTax && onUseInExpenseScratchpad && onUseInCurrency && onUseInUnit
  );

  useEffect(() => {
    if (!transferableResult) setUseInOpen(false);
  }, [transferableResult]);

  const formattedPrevious = useMemo(() => {
    if (!previousExpression) return null;
    if (previousExpression.endsWith(' =')) {
      return `${formatExpressionForDisplay(previousExpression.slice(0, -2))} =`;
    }
    return formatExpressionForDisplay(previousExpression);
  }, [previousExpression]);

  const formattedCopyable = useMemo(
    () => (copyableValue !== null ? formatNumberForDisplay(copyableValue) : null),
    [copyableValue]
  );

  const handleCopy = () => {
    if (!copyableValue) return;
    triggerHaptic(hapticsEnabled);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
    void copyToClipboard(copyableValue);
  };

  const mapDisplayIndexToRaw = (displayIdx: number) => {
    const safe = Math.max(0, Math.min(mapping.formatted.length, displayIdx));
    return mapping.displayToRaw[safe] ?? expression.length;
  };

  const handleCharClick = (
    e: React.MouseEvent<HTMLSpanElement>,
    displayIdx: number
  ) => {
    e.stopPropagation();
    const rect = e.currentTarget.getBoundingClientRect();
    const targetDisplayIdx =
      e.clientX < rect.left + rect.width / 2 ? displayIdx : displayIdx + 1;
    onCursorChange(mapDisplayIndexToRaw(targetDisplayIdx));
  };

  const handleSurfaceClick = (e: React.MouseEvent<HTMLDivElement>) => {
    if (!expression) {
      onCursorChange(0);
      return;
    }
    const exprEl = activeExprRef.current;
    if (!exprEl) {
      onCursorChange(expression.length);
      return;
    }
    const charSpans = Array.from(
      exprEl.querySelectorAll<HTMLSpanElement>('[data-display-idx]')
    );
    if (charSpans.length === 0) {
      onCursorChange(expression.length);
      return;
    }

    const clickY = e.clientY;
    const clickX = e.clientX;
    let bestDisplayIdx = mapping.formatted.length;
    let bestScore = Number.POSITIVE_INFINITY;

    for (let i = 0; i < charSpans.length; i++) {
      const span = charSpans[i];
      const rect = span.getBoundingClientRect();
      const idx = Number(span.dataset.displayIdx ?? i);
      const dy =
        clickY < rect.top
          ? rect.top - clickY
          : clickY > rect.bottom
            ? clickY - rect.bottom
            : 0;
      const dxLeft = Math.abs(clickX - rect.left);
      const dxRight = Math.abs(clickX - rect.right);

      const leftScore = dy * 1000 + dxLeft;
      if (leftScore < bestScore) {
        bestScore = leftScore;
        bestDisplayIdx = idx;
      }
      const rightScore = dy * 1000 + dxRight;
      if (rightScore < bestScore) {
        bestScore = rightScore;
        bestDisplayIdx = idx + 1;
      }
    }

    onCursorChange(mapDisplayIndexToRaw(bestDisplayIdx));
  };

  const cursorElement = (
    <span
      key="axion-cursor"
      ref={cursorRef}
      aria-hidden="true"
      data-testid="expression-cursor"
      className="axion-cursor mx-[0.5px] bg-[#007C91] dark:bg-[#00E5FF] shadow-[0_0_8px_rgba(0,229,255,0.65)]"
    />
  );

  const renderExpressionNodes = () => {
    if (!expression) {
      return (
        <>
          <span>0</span>
          {cursorElement}
        </>
      );
    }

    const nodes: React.ReactNode[] = [];
    const text = mapping.formatted;
    for (let idx = 0; idx <= text.length; idx++) {
      if (idx === displayCursorOffset) {
        nodes.push(cursorElement);
      }
      if (idx < text.length) {
        nodes.push(
          <span
            key={idx}
            data-display-idx={idx}
            onClick={(e) => handleCharClick(e, idx)}
            className="cursor-text"
          >
            {text[idx]}
          </span>
        );
      }
    }
    return nodes;
  };

  const cursorNudgeButtons = (
    <div className="flex items-center gap-1 shrink-0">
      <motion.button
        type="button"
        onClick={() => {
          triggerHaptic(hapticsEnabled);
          onMoveCursorLeft();
        }}
        disabled={clampedRawCursor <= 0}
        whileTap={clampedRawCursor > 0 ? { scale: 0.94 } : undefined}
        transition={{ type: 'spring', stiffness: 700, damping: 34 }}
        aria-label="Move cursor left"
        data-testid="cursor-left-btn"
        className="flex items-center justify-center w-6 h-[28px] rounded-lg bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-[#007C91] dark:text-[#00E5FF] disabled:opacity-40 disabled:text-slate-400 hover:border-[#007C91] dark:hover:border-[#00E5FF] active:border-[#007C91] dark:active:border-[#00E5FF] active:shadow-[0_0_10px_rgba(0,229,255,0.2)] transition-colors cursor-pointer disabled:cursor-default"
      >
        <ChevronLeft className="w-3.5 h-3.5" />
      </motion.button>
      <motion.button
        type="button"
        onClick={() => {
          triggerHaptic(hapticsEnabled);
          onMoveCursorRight();
        }}
        disabled={clampedRawCursor >= expression.length}
        whileTap={clampedRawCursor < expression.length ? { scale: 0.94 } : undefined}
        transition={{ type: 'spring', stiffness: 700, damping: 34 }}
        aria-label="Move cursor right"
        data-testid="cursor-right-btn"
        className="flex items-center justify-center w-6 h-[28px] rounded-lg bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-[#007C91] dark:text-[#00E5FF] disabled:opacity-40 disabled:text-slate-400 hover:border-[#007C91] dark:hover:border-[#00E5FF] active:border-[#007C91] dark:active:border-[#00E5FF] active:shadow-[0_0_10px_rgba(0,229,255,0.2)] transition-colors cursor-pointer disabled:cursor-default"
      >
        <ChevronRight className="w-3.5 h-3.5" />
      </motion.button>
    </div>
  );

  return (
    <div
      data-testid="overhead-display"
      className="relative flex flex-col justify-end h-full w-full rounded-[20px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] px-5 py-4 overflow-visible"
    >
      <AnimatePresence mode="popLayout" initial={false}>
        {formattedPrevious && (
          <motion.div
            key={formattedPrevious}
            data-testid="previous-expression"
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -8 }}
            transition={{ duration: 0.18, ease: 'easeOut' }}
            className="text-right font-tnum text-xs sm:text-sm text-slate-500 dark:text-slate-400 mb-1.5 break-all"
          >
            {formattedPrevious}
          </motion.div>
        )}
      </AnimatePresence>

      {/* Read-only, non-IME expression area: tapping positions cursor without opening system keyboard */}
      <div
        ref={scrollContainerRef}
        data-testid="expression-scroll-area"
        onClick={handleSurfaceClick}
        className="flex-1 min-h-0 w-full overflow-y-auto overflow-x-hidden precision-scroll flex flex-col cursor-text"
      >
        <div className="mt-auto w-full text-right">
          <motion.p
            key={clearPulse}
            ref={activeExprRef}
            initial={clearPulse > 0 && !expression ? { opacity: 0.25 } : false}
            animate={{ opacity: 1 }}
            transition={{ duration: 0.14, ease: 'easeOut' }}
            data-testid="active-expression"
            data-raw-cursor={clampedRawCursor}
            data-display-cursor={displayCursorOffset}
            className={`font-tnum text-2xl sm:text-3xl lg:text-4xl font-medium leading-snug tracking-tight break-all whitespace-pre-wrap select-none pr-0.5 ${
              expression
                ? 'text-[#0F172A] dark:text-[#F1F5F9]'
                : 'text-slate-400 dark:text-slate-500'
            }`}
          >
            {renderExpressionNodes()}
          </motion.p>
        </div>
      </div>

      <div className="my-2.5 h-px w-full bg-[#DCE3EC] dark:bg-[#232D3F]" />

      {/* Pinned footer: cursor nudge + copyable preview or error message */}
      <div className="min-h-[32px] flex items-center justify-between gap-2">
        {errorMessage ? (
          <>
            {cursorNudgeButtons}
            <p
              role="alert"
              data-testid="calc-error"
              className="flex-1 text-right text-sm sm:text-base font-medium text-[#E11D48] dark:text-[#FB7185] truncate"
            >
              {errorMessage}
            </p>
          </>
        ) : formattedCopyable !== null || (transferableResult !== null && hasTransferTargets) ? (
          <>
            <div className="flex items-center gap-1 shrink-0">
              {cursorNudgeButtons}
              {formattedCopyable !== null && (
                <button
                  type="button"
                  onClick={handleCopy}
                  aria-label="Copy calculator result"
                  data-testid="calc-copy-btn"
                  className="flex items-center gap-1 px-2 py-1 min-h-[28px] rounded-lg bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-[11px] font-medium text-slate-600 dark:text-slate-300 hover:border-[#007C91] dark:hover:border-[#00E5FF] transition-colors cursor-pointer shrink-0"
                >
                  {copied ? (
                    <>
                      <Check className="w-3 h-3 text-emerald-500" />
                      <span>Copied</span>
                    </>
                  ) : (
                    <>
                      <Copy className="w-3 h-3 text-[#007C91] dark:text-[#00E5FF]" />
                      <span>Copy</span>
                    </>
                  )}
                </button>
              )}

              {transferableResult !== null && hasTransferTargets && (
                <div ref={useInMenuRef} className="relative z-40">
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(hapticsEnabled);
                      setUseInOpen((v) => !v);
                    }}
                    aria-haspopup="menu"
                    aria-expanded={useInOpen}
                    aria-label="Use result in another mode"
                    data-testid="use-in-btn"
                    className="flex items-center gap-1 px-2 py-1 min-h-[28px] rounded-lg bg-[#E6F4F8] dark:bg-[#16222E] border border-[#007C91]/45 dark:border-[#00E5FF]/45 text-[11px] font-semibold text-[#007C91] dark:text-[#00E5FF] hover:opacity-90 active:scale-[0.96] transition-all cursor-pointer shrink-0 whitespace-nowrap"
                  >
                    <ArrowUpRight className="w-3 h-3" />
                    <span>Use in…</span>
                  </button>

                  <AnimatePresence>
                    {useInOpen && (
                      <motion.div
                        role="menu"
                        aria-label="Use result in"
                        data-testid="use-in-menu"
                        initial={{ opacity: 0, y: 6, scale: 0.96 }}
                        animate={{ opacity: 1, y: 0, scale: 1 }}
                        exit={{ opacity: 0, y: 4, scale: 0.96 }}
                        transition={{ type: 'spring', stiffness: 520, damping: 32 }}
                        className="absolute left-0 top-full mt-2 z-50 w-56 rounded-2xl bg-[#FFFFFF] dark:bg-[#161C28] border border-[#DCE3EC] dark:border-[#2A364B] shadow-[0_18px_40px_rgba(0,0,0,0.65)] p-1.5 flex flex-col gap-0.5"
                      >
                        <button
                          type="button"
                          role="menuitem"
                          data-testid="use-in-bill-tax"
                          onClick={() => {
                            triggerHaptic(hapticsEnabled);
                            setUseInOpen(false);
                            onUseInBillTax?.(transferableResult);
                          }}
                          className="w-full flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-medium text-[#0F172A] dark:text-[#F1F5F9] hover:bg-[#EAF0F6] dark:hover:bg-[#1F293B] cursor-pointer"
                        >
                          <Wallet className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF] shrink-0" />
                          <span>Bill, Discount &amp; Tax</span>
                        </button>
                        <button
                          type="button"
                          role="menuitem"
                          data-testid="use-in-scratchpad"
                          onClick={() => {
                            triggerHaptic(hapticsEnabled);
                            setUseInOpen(false);
                            onUseInExpenseScratchpad?.(transferableResult);
                          }}
                          className="w-full flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-medium text-[#0F172A] dark:text-[#F1F5F9] hover:bg-[#EAF0F6] dark:hover:bg-[#1F293B] cursor-pointer"
                        >
                          <Receipt className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF] shrink-0" />
                          <span>Expense Scratchpad</span>
                        </button>
                        <button
                          type="button"
                          role="menuitem"
                          data-testid="use-in-currency"
                          onClick={() => {
                            triggerHaptic(hapticsEnabled);
                            setUseInOpen(false);
                            onUseInCurrency?.(transferableResult);
                          }}
                          className="w-full flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-medium text-[#0F172A] dark:text-[#F1F5F9] hover:bg-[#EAF0F6] dark:hover:bg-[#1F293B] cursor-pointer"
                        >
                          <Coins className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF] shrink-0" />
                          <span>Currency Converter</span>
                        </button>
                        <button
                          type="button"
                          role="menuitem"
                          data-testid="use-in-unit"
                          onClick={() => {
                            triggerHaptic(hapticsEnabled);
                            setUseInOpen(false);
                            onUseInUnit?.(transferableResult);
                          }}
                          className="w-full flex items-center gap-2.5 px-3 py-2 rounded-xl text-left text-xs font-medium text-[#0F172A] dark:text-[#F1F5F9] hover:bg-[#EAF0F6] dark:hover:bg-[#1F293B] cursor-pointer"
                        >
                          <Ruler className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF] shrink-0" />
                          <span>Unit Converter</span>
                        </button>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </div>
              )}
            </div>

            {formattedCopyable !== null && (
              <button
                type="button"
                onClick={handleCopy}
                aria-label={`Result ${formattedCopyable}, tap to copy`}
                data-testid="live-preview"
                className="font-tnum text-right text-lg sm:text-2xl font-semibold text-[#007C91] dark:text-[#00E5FF] truncate cursor-pointer min-w-0"
              >
                = {formattedCopyable}
              </button>
            )}
          </>
        ) : (
          <>
            {cursorNudgeButtons}
            <span className="text-right text-xs text-slate-400 dark:text-slate-600 font-tnum select-none">
              Ready
            </span>
          </>
        )}
      </div>
    </div>
  );
};
