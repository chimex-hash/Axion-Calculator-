import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Check, ChevronLeft, ChevronRight, Copy } from 'lucide-react';
import {
  formatExpressionForDisplay,
  formatExpressionWithMapping,
  formatNumberForDisplay,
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
  hapticsEnabled = true,
}) => {
  const scrollContainerRef = useRef<HTMLDivElement>(null);
  const activeExprRef = useRef<HTMLParagraphElement>(null);
  const cursorRef = useRef<HTMLSpanElement>(null);
  const [copied, setCopied] = useState(false);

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
      <button
        type="button"
        onClick={() => {
          triggerHaptic(hapticsEnabled);
          onMoveCursorLeft();
        }}
        disabled={clampedRawCursor <= 0}
        aria-label="Move cursor left"
        data-testid="cursor-left-btn"
        className="flex items-center justify-center w-7 h-[30px] rounded-lg bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-[#007C91] dark:text-[#00E5FF] disabled:opacity-40 disabled:text-slate-400 hover:border-[#007C91] dark:hover:border-[#00E5FF] transition-colors cursor-pointer disabled:cursor-default"
      >
        <ChevronLeft className="w-4 h-4" />
      </button>
      <button
        type="button"
        onClick={() => {
          triggerHaptic(hapticsEnabled);
          onMoveCursorRight();
        }}
        disabled={clampedRawCursor >= expression.length}
        aria-label="Move cursor right"
        data-testid="cursor-right-btn"
        className="flex items-center justify-center w-7 h-[30px] rounded-lg bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-[#007C91] dark:text-[#00E5FF] disabled:opacity-40 disabled:text-slate-400 hover:border-[#007C91] dark:hover:border-[#00E5FF] transition-colors cursor-pointer disabled:cursor-default"
      >
        <ChevronRight className="w-4 h-4" />
      </button>
    </div>
  );

  return (
    <div
      data-testid="overhead-display"
      className="flex flex-col justify-end h-full w-full rounded-[20px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] px-5 py-4 overflow-hidden"
    >
      {formattedPrevious && (
        <div
          data-testid="previous-expression"
          className="text-right font-tnum text-xs sm:text-sm text-slate-500 dark:text-slate-400 mb-1.5 break-all"
        >
          {formattedPrevious}
        </div>
      )}

      {/* Read-only, non-IME expression area: tapping positions cursor without opening system keyboard */}
      <div
        ref={scrollContainerRef}
        data-testid="expression-scroll-area"
        onClick={handleSurfaceClick}
        className="flex-1 min-h-0 w-full overflow-y-auto overflow-x-hidden precision-scroll flex flex-col cursor-text"
      >
        <div className="mt-auto w-full text-right">
          <p
            ref={activeExprRef}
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
          </p>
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
        ) : formattedCopyable !== null ? (
          <>
            <div className="flex items-center gap-1.5 shrink-0">
              {cursorNudgeButtons}
              <button
                type="button"
                onClick={handleCopy}
                aria-label="Copy calculator result"
                data-testid="calc-copy-btn"
                className="flex items-center gap-1.5 px-2.5 py-1 min-h-[30px] rounded-lg bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-xs font-medium text-slate-600 dark:text-slate-300 hover:border-[#007C91] dark:hover:border-[#00E5FF] transition-colors cursor-pointer shrink-0"
              >
                {copied ? (
                  <>
                    <Check className="w-3.5 h-3.5 text-emerald-500" />
                    <span>Copied</span>
                  </>
                ) : (
                  <>
                    <Copy className="w-3.5 h-3.5 text-[#007C91] dark:text-[#00E5FF]" />
                    <span>Copy</span>
                  </>
                )}
              </button>
            </div>
            <button
              type="button"
              onClick={handleCopy}
              aria-label={`Result ${formattedCopyable}, tap to copy`}
              data-testid="live-preview"
              className="font-tnum text-right text-xl sm:text-2xl font-semibold text-[#007C91] dark:text-[#00E5FF] truncate cursor-pointer"
            >
              = {formattedCopyable}
            </button>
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
