import React, { useEffect, useRef, useState } from 'react';
import { Check, Copy } from 'lucide-react';
import { copyToClipboard } from '../utils/clipboard';

interface OverheadStackedDisplayProps {
  expression: string;
  livePreview: string | null;
  errorMessage: string | null;
  previousExpression: string | null;
  justEvaluated: boolean;
}

export const OverheadStackedDisplay: React.FC<OverheadStackedDisplayProps> = ({
  expression,
  livePreview,
  errorMessage,
  previousExpression,
  justEvaluated,
}) => {
  const scrollContainerRef = useRef<HTMLDivElement>(null);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    const el = scrollContainerRef.current;
    if (el) {
      el.scrollTop = el.scrollHeight;
    }
  }, [expression]);

  const copyableValue =
    livePreview !== null
      ? livePreview
      : justEvaluated && expression
        ? expression
        : null;

  const handleCopy = () => {
    if (!copyableValue) return;
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
    void copyToClipboard(copyableValue);
  };

  return (
    <div
      data-testid="overhead-display"
      className="flex flex-col justify-end h-full w-full rounded-[20px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] px-5 py-4 overflow-hidden"
    >
      {previousExpression && (
        <div
          data-testid="previous-expression"
          className="text-right font-tnum text-xs sm:text-sm text-slate-500 dark:text-slate-400 mb-1.5 break-all"
        >
          {previousExpression}
        </div>
      )}

      {/* Vertically scrollable, bottom-aligned expression container (never horizontal scroll or truncation) */}
      <div
        ref={scrollContainerRef}
        data-testid="expression-scroll-area"
        className="flex-1 min-h-0 w-full overflow-y-auto overflow-x-hidden precision-scroll flex flex-col"
      >
        <div className="mt-auto w-full text-right">
          <p
            data-testid="active-expression"
            onClick={justEvaluated && expression ? handleCopy : undefined}
            title={justEvaluated && expression ? 'Tap to copy result' : undefined}
            className={`font-tnum text-2xl sm:text-3xl lg:text-4xl font-medium leading-snug tracking-tight break-all whitespace-pre-wrap select-text ${
              justEvaluated && expression ? 'cursor-pointer' : ''
            } ${
              expression
                ? 'text-[#0F172A] dark:text-[#F1F5F9]'
                : 'text-slate-400 dark:text-slate-500'
            }`}
          >
            {expression || '0'}
          </p>
        </div>
      </div>

      <div className="my-2.5 h-px w-full bg-[#DCE3EC] dark:bg-[#232D3F]" />

      {/* Pinned live evaluated preview / copyable result or error message */}
      <div className="min-h-[32px] flex items-center justify-between gap-2">
        {errorMessage ? (
          <p
            role="alert"
            data-testid="calc-error"
            className="w-full text-right text-sm sm:text-base font-medium text-[#E11D48] dark:text-[#FB7185]"
          >
            {errorMessage}
          </p>
        ) : copyableValue !== null ? (
          <>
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
            <button
              type="button"
              onClick={handleCopy}
              aria-label={`Result ${copyableValue}, tap to copy`}
              data-testid="live-preview"
              className="font-tnum text-right text-xl sm:text-2xl font-semibold text-[#007C91] dark:text-[#00E5FF] truncate cursor-pointer"
            >
              = {copyableValue}
            </button>
          </>
        ) : (
          <span className="w-full text-right text-xs text-slate-400 dark:text-slate-600 font-tnum select-none">
            Ready
          </span>
        )}
      </div>
    </div>
  );
};
