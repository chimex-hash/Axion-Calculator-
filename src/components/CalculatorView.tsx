import React, { useState } from 'react';
import { ChevronDown, ChevronUp, Check, Copy, ArrowUpRight, Wallet, Receipt, Coins, Ruler } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import type { AngleMode } from '../engine/scientificEngine';
import { resolveTransferableNumericResult } from '../engine/scientificEngine';
import { copyToClipboard } from '../utils/clipboard';
import { triggerHaptic } from '../utils/haptics';
import { OverheadStackedDisplay } from './OverheadStackedDisplay';
import { PrecisionKey } from './PrecisionKey';

interface CalculatorViewProps {
  expression: string;
  cursorPosition: number;
  previousExpression: string | null;
  livePreview: string | null;
  errorMessage: string | null;
  justEvaluated: boolean;
  angleMode: AngleMode;
  isSecondShift: boolean;
  hasMemory: boolean;
  hapticsEnabled: boolean;
  isSplitPane: boolean;
  onCursorChange: (position: number) => void;
  onMoveCursorLeft: () => void;
  onMoveCursorRight: () => void;
  onToggleAngleMode: () => void;
  onToggleSecondShift: () => void;
  onAppendToken: (token: string) => void;
  onReciprocal: () => void;
  onClearAll: () => void;
  onBackspace: () => void;
  onEvaluate: () => void;
  onMemoryClear: () => void;
  onMemoryRecall: () => void;
  onMemoryAdd: (subtract?: boolean) => void;
  onUseInBillTax?: (value: string) => void;
  onUseInExpenseScratchpad?: (value: string) => void;
  onUseInCurrency?: (value: string) => void;
  onUseInUnit?: (value: string) => void;
}

export const CalculatorView: React.FC<CalculatorViewProps> = ({
  expression,
  cursorPosition,
  previousExpression,
  livePreview,
  errorMessage,
  justEvaluated,
  angleMode,
  isSecondShift,
  hasMemory,
  hapticsEnabled,
  isSplitPane,
  onCursorChange,
  onMoveCursorLeft,
  onMoveCursorRight,
  onToggleAngleMode,
  onToggleSecondShift,
  onAppendToken,
  onReciprocal,
  onClearAll,
  onBackspace,
  onEvaluate,
  onMemoryClear,
  onMemoryRecall,
  onMemoryAdd,
  onUseInBillTax,
  onUseInExpenseScratchpad,
  onUseInCurrency,
  onUseInUnit,
}) => {
  const [isSciExpanded, setIsSciExpanded] = useState(false);
  const [copied, setCopied] = useState(false);
  const [useInOpen, setUseInOpen] = useState(false);

  const copyableValue = livePreview !== null ? livePreview : justEvaluated && expression ? expression : null;
  const transferableResult = resolveTransferableNumericResult(expression, livePreview, errorMessage, justEvaluated);
  const hasTransferTargets = Boolean(onUseInBillTax && onUseInExpenseScratchpad && onUseInCurrency && onUseInUnit);

  const scientificSidePanel = (
    <div
      data-testid="scientific-panel"
      className="flex flex-col gap-1.5 sm:gap-2 h-full w-full"
    >
      <div className="grid grid-cols-4 gap-1.5 sm:gap-2 flex-1">
        <PrecisionKey label="MC" ariaLabel="Memory Clear" onPress={onMemoryClear} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="MR" ariaLabel="Memory Recall" onPress={onMemoryRecall} variant={hasMemory ? 'operator' : 'scientific'} hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="M+" ariaLabel="Memory Add" onPress={() => onMemoryAdd(false)} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="M-" ariaLabel="Memory Subtract" onPress={() => onMemoryAdd(true)} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-1.5 sm:gap-2 flex-1">
        <PrecisionKey label="2nd" ariaLabel="Toggle second functions" onPress={onToggleSecondShift} variant={isSecondShift ? 'active' : 'scientific'} hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'asin' : 'sin'} onPress={() => onAppendToken(isSecondShift ? 'asin(' : 'sin(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'acos' : 'cos'} onPress={() => onAppendToken(isSecondShift ? 'acos(' : 'cos(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'atan' : 'tan'} onPress={() => onAppendToken(isSecondShift ? 'atan(' : 'tan(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-1.5 sm:gap-2 flex-1">
        <PrecisionKey label={isSecondShift ? 'x³' : 'x²'} ariaLabel={isSecondShift ? 'Cube' : 'Square'} onPress={() => onAppendToken(isSecondShift ? '^3' : '^2')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'ⁿ√x' : '√'} ariaLabel={isSecondShift ? 'Nth root' : 'Square root'} onPress={() => onAppendToken(isSecondShift ? 'ⁿ√' : '√(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? '10ˣ' : 'log'} ariaLabel={isSecondShift ? 'Ten to the power x' : 'Log base 10'} onPress={() => onAppendToken(isSecondShift ? '10^' : 'log(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'eˣ' : 'ln'} ariaLabel={isSecondShift ? 'e to the power x' : 'Natural logarithm'} onPress={() => onAppendToken(isSecondShift ? 'e^' : 'ln(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-1.5 sm:gap-2 flex-1">
        <PrecisionKey label="xʸ" ariaLabel="Power" onPress={() => onAppendToken('^')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="n!" ariaLabel="Factorial" onPress={() => onAppendToken('!')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="nPr" ariaLabel="Permutation nPr" onPress={() => onAppendToken('nPr')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="nCr" ariaLabel="Combination nCr" onPress={() => onAppendToken('nCr')} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-1.5 sm:gap-2 flex-1">
        <PrecisionKey label={isSecondShift ? '|x|' : '1/x'} ariaLabel={isSecondShift ? 'Absolute value' : 'Reciprocal'} onPress={() => (isSecondShift ? onAppendToken('abs(') : onReciprocal())} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="π" ariaLabel="Pi" onPress={() => onAppendToken('π')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="e" ariaLabel="Euler's number" onPress={() => onAppendToken('e')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="ANS" ariaLabel="Previous Answer" onPress={() => onAppendToken('ANS')} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-1.5 sm:gap-2 flex-1">
        <PrecisionKey label="(" ariaLabel="Open parenthesis" onPress={() => onAppendToken('(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label=")" ariaLabel="Close parenthesis" onPress={() => onAppendToken(')')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={angleMode} ariaLabel={`Toggle DEG or RAD, currently ${angleMode}`} onPress={onToggleAngleMode} variant="operator" size="sci" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="|x|" ariaLabel="Absolute value" onPress={() => onAppendToken('abs(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>
    </div>
  );

  const scientificDrawerPanel = (
    <div
      data-testid="scientific-panel"
      className="flex flex-col gap-1.5 w-full pt-2"
    >
      <div className="grid grid-cols-5 gap-1.5">
        <PrecisionKey label="MC" ariaLabel="Memory Clear" onPress={onMemoryClear} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="MR" ariaLabel="Memory Recall" onPress={onMemoryRecall} variant={hasMemory ? 'operator' : 'scientific'} hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="M+" ariaLabel="Memory Add" onPress={() => onMemoryAdd(false)} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="M-" ariaLabel="Memory Subtract" onPress={() => onMemoryAdd(true)} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="ANS" ariaLabel="Previous Answer" onPress={() => onAppendToken('ANS')} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-5 gap-1.5">
        <PrecisionKey label="2nd" ariaLabel="Toggle second functions" onPress={onToggleSecondShift} variant={isSecondShift ? 'active' : 'scientific'} hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'asin' : 'sin'} onPress={() => onAppendToken(isSecondShift ? 'asin(' : 'sin(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'acos' : 'cos'} onPress={() => onAppendToken(isSecondShift ? 'acos(' : 'cos(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'atan' : 'tan'} onPress={() => onAppendToken(isSecondShift ? 'atan(' : 'tan(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'nPr' : 'n!'} ariaLabel={isSecondShift ? 'Permutation nPr' : 'Factorial'} onPress={() => onAppendToken(isSecondShift ? 'nPr' : '!')} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-5 gap-1.5">
        <PrecisionKey label={isSecondShift ? 'x³' : 'x²'} ariaLabel={isSecondShift ? 'Cube' : 'Square'} onPress={() => onAppendToken(isSecondShift ? '^3' : '^2')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'ⁿ√x' : '√'} ariaLabel={isSecondShift ? 'Nth root' : 'Square root'} onPress={() => onAppendToken(isSecondShift ? 'ⁿ√' : '√(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? '10ˣ' : 'log'} ariaLabel={isSecondShift ? 'Ten to the power x' : 'Log base 10'} onPress={() => onAppendToken(isSecondShift ? '10^' : 'log(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'eˣ' : 'ln'} ariaLabel={isSecondShift ? 'e to the power x' : 'Natural logarithm'} onPress={() => onAppendToken(isSecondShift ? 'e^' : 'ln(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label={isSecondShift ? 'nCr' : 'xʸ'} ariaLabel={isSecondShift ? 'Combination nCr' : 'Power'} onPress={() => onAppendToken(isSecondShift ? 'nCr' : '^')} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-5 gap-1.5">
        <PrecisionKey label={isSecondShift ? '|x|' : '1/x'} ariaLabel={isSecondShift ? 'Absolute value' : 'Reciprocal'} onPress={() => (isSecondShift ? onAppendToken('abs(') : onReciprocal())} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="π" ariaLabel="Pi" onPress={() => onAppendToken('π')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="e" ariaLabel="Euler's number" onPress={() => onAppendToken('e')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="(" ariaLabel="Open parenthesis" onPress={() => onAppendToken('(')} variant="scientific" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label=")" ariaLabel="Close parenthesis" onPress={() => onAppendToken(')')} variant="scientific" hapticsEnabled={hapticsEnabled} />
      </div>
    </div>
  );

  const standardKeypad = (
    <div
      data-testid="standard-keypad"
      className="flex flex-col gap-2 h-full w-full"
    >
      <div className="grid grid-cols-4 gap-2 flex-1">
        <PrecisionKey label="AC" ariaLabel="All Clear" onPress={onClearAll} variant="utility" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="⌫" ariaLabel="Backspace" onPress={onBackspace} variant="scientific" size="op" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="%" ariaLabel="Percent" onPress={() => onAppendToken('%')} variant="operator" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="÷" ariaLabel="Divide" onPress={() => onAppendToken('÷')} variant="operator" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-2 flex-1">
        <PrecisionKey label="7" onPress={() => onAppendToken('7')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="8" onPress={() => onAppendToken('8')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="9" onPress={() => onAppendToken('9')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="×" ariaLabel="Multiply" onPress={() => onAppendToken('×')} variant="operator" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-2 flex-1">
        <PrecisionKey label="4" onPress={() => onAppendToken('4')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="5" onPress={() => onAppendToken('5')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="6" onPress={() => onAppendToken('6')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="−" ariaLabel="Subtract" onPress={() => onAppendToken('-')} variant="operator" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-2 flex-1">
        <PrecisionKey label="1" onPress={() => onAppendToken('1')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="2" onPress={() => onAppendToken('2')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="3" onPress={() => onAppendToken('3')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="+" ariaLabel="Add" onPress={() => onAppendToken('+')} variant="operator" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-2 flex-1">
        <PrecisionKey label="00" onPress={() => onAppendToken('00')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="0" onPress={() => onAppendToken('0')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="." ariaLabel="Decimal point" onPress={() => onAppendToken('.')} variant="digit" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="=" ariaLabel="Evaluate" onPress={onEvaluate} variant="equals" hapticsEnabled={hapticsEnabled} />
      </div>
    </div>
  );

  if (isSplitPane) {
    // Landscape & Widescreen / Unfolded:
    // Left pane: Overhead Display | Right pane: Scientific Panel + Standard Keypad side-by-side
    return (
      <div
        data-testid="calculator-split-layout"
        className="flex-1 min-h-0 flex items-stretch gap-3.5 px-4 pb-4 pt-1"
      >
        <div className="w-[36%] h-full min-h-0">
          <OverheadStackedDisplay
            expression={expression}
            cursorPosition={cursorPosition}
            onCursorChange={onCursorChange}
            onMoveCursorLeft={onMoveCursorLeft}
            onMoveCursorRight={onMoveCursorRight}
            livePreview={livePreview}
            errorMessage={errorMessage}
            previousExpression={previousExpression}
            justEvaluated={justEvaluated}
            hapticsEnabled={hapticsEnabled}
            onUseInBillTax={onUseInBillTax}
            onUseInExpenseScratchpad={onUseInExpenseScratchpad}
            onUseInCurrency={onUseInCurrency}
            onUseInUnit={onUseInUnit}
          />
        </div>

        <div className="flex-1 h-full min-h-0 flex items-stretch gap-2.5">
          <div className="w-[48%] h-full min-h-0">{scientificSidePanel}</div>
          <div className="flex-1 h-full min-h-0">{standardKeypad}</div>
        </div>
      </div>
    );
  }

  // Compact Portrait:
  // Overhead Display on top + SCI / ƒ(x) toggle + Slide-out Scientific Panel + Standard Keypad
  return (
    <div
      data-testid="calculator-portrait-layout"
      className="flex-1 min-h-0 flex flex-col gap-2 px-3 pb-3 pt-1"
    >
      <div className={`relative z-30 ${isSciExpanded ? 'flex-[0.26] min-h-[116px]' : 'flex-[0.38] min-h-[160px]'} transition-all duration-200`}>
        <OverheadStackedDisplay
          expression={expression}
          cursorPosition={cursorPosition}
          onCursorChange={onCursorChange}
          onMoveCursorLeft={onMoveCursorLeft}
          onMoveCursorRight={onMoveCursorRight}
          livePreview={livePreview}
          errorMessage={errorMessage}
          previousExpression={previousExpression}
          justEvaluated={justEvaluated}
          hapticsEnabled={hapticsEnabled}
          onUseInBillTax={onUseInBillTax}
          onUseInExpenseScratchpad={onUseInExpenseScratchpad}
          onUseInCurrency={onUseInCurrency}
          onUseInUnit={onUseInUnit}
        />
      </div>

      {/* Slide-out Scientific Toggle Pill & Result Action Chips */}
      <div className="flex items-center justify-between shrink-0 px-0.5">
        <button
          type="button"
          onClick={() => {
            triggerHaptic(hapticsEnabled);
            setIsSciExpanded((v) => !v);
          }}
          aria-expanded={isSciExpanded}
          aria-label="Toggle scientific keypad"
          data-testid="sci-toggle-btn"
          className={`flex items-center gap-1.5 px-3.5 py-1.5 min-h-[34px] rounded-xl border text-xs font-semibold transition-colors cursor-pointer ${
            isSciExpanded
              ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91]/40 dark:border-[#00E5FF]/40'
              : 'bg-white dark:bg-[#111722] text-slate-600 dark:text-slate-300 border-[#DCE3EC] dark:border-[#232D3F] hover:border-[#007C91]/40 dark:hover:border-[#00E5FF]/40'
          }`}
        >
          <span>ƒ(x) · SCI</span>
          {isSciExpanded ? (
            <ChevronUp className="w-3.5 h-3.5" />
          ) : (
            <ChevronDown className="w-3.5 h-3.5" />
          )}
        </button>

        {isSciExpanded && (
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => {
                triggerHaptic(hapticsEnabled);
                onAppendToken('nPr');
              }}
              className="px-2.5 py-1 rounded-lg bg-white dark:bg-[#111722] border border-[#DCE3EC] dark:border-[#232D3F] text-xs font-medium text-slate-600 dark:text-slate-300 cursor-pointer"
            >
              nPr
            </button>
            <button
              type="button"
              onClick={() => {
                triggerHaptic(hapticsEnabled);
                onAppendToken('nCr');
              }}
              className="px-2.5 py-1 rounded-lg bg-white dark:bg-[#111722] border border-[#DCE3EC] dark:border-[#232D3F] text-xs font-medium text-slate-600 dark:text-slate-300 cursor-pointer"
            >
              nCr
            </button>
          </div>
        )}

        {(copyableValue !== null || transferableResult !== null) && (
          <div className="flex items-center gap-1.5 relative">
            {copyableValue !== null && (
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(hapticsEnabled);
                  setCopied(true);
                  setTimeout(() => setCopied(false), 1500);
                  void copyToClipboard(copyableValue);
                }}
                className="flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-white dark:bg-[#111722] border border-[#DCE3EC] dark:border-[#232D3F] text-xs font-medium text-slate-600 dark:text-slate-300 hover:border-[#007C91] transition-colors cursor-pointer"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-emerald-500" /> : <Copy className="w-3.5 h-3.5 text-[#007C91] dark:text-[#00E5FF]" />}
                <span>{copied ? 'Copied' : 'Copy'}</span>
              </button>
            )}

            {transferableResult !== null && hasTransferTargets && (
              <div className="relative" ref={useInMenuRef => {
                if (!useInMenuRef) return;
                const handleClickOutside = (e: MouseEvent) => {
                  if (useInMenuRef && !useInMenuRef.contains(e.target as Node)) {
                    setUseInOpen(false);
                  }
                };
                document.addEventListener('mousedown', handleClickOutside);
                return () => document.removeEventListener('mousedown', handleClickOutside);
              }}>
                <button
                  type="button"
                  onClick={() => {
                    triggerHaptic(hapticsEnabled);
                    setUseInOpen((v) => !v);
                  }}
                  className="flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-[#E6F4F8] dark:bg-[#16222E] border border-[#007C91]/45 dark:border-[#00E5FF]/45 text-xs font-semibold text-[#007C91] dark:text-[#00E5FF] hover:opacity-95 transition-all cursor-pointer"
                >
                  <ArrowUpRight className="w-3.5 h-3.5" />
                  <span>Use in…</span>
                </button>

                {useInOpen && (
                  <div className="absolute right-0 top-full mt-2 z-50 w-52 rounded-2xl bg-white dark:bg-[#161C28] border border-[#DCE3EC] dark:border-[#2A364B] shadow-xl p-1.5 flex flex-col gap-0.5">
                    <button
                      type="button"
                      onClick={() => {
                        setUseInOpen(false);
                        triggerHaptic(hapticsEnabled);
                        onUseInBillTax?.(transferableResult);
                      }}
                      className="w-full flex items-center gap-2 px-3 py-2 rounded-xl text-left text-xs font-medium text-[#0F172A] dark:text-[#F1F5F9] hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
                    >
                      <Wallet className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF]" />
                      <span>Bill, Discount &amp; Tax</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setUseInOpen(false);
                        triggerHaptic(hapticsEnabled);
                        onUseInExpenseScratchpad?.(transferableResult);
                      }}
                      className="w-full flex items-center gap-2 px-3 py-2 rounded-xl text-left text-xs font-medium text-[#0F172A] dark:text-[#F1F5F9] hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
                    >
                      <Receipt className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF]" />
                      <span>Expense Scratchpad</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setUseInOpen(false);
                        triggerHaptic(hapticsEnabled);
                        onUseInCurrency?.(transferableResult);
                      }}
                      className="w-full flex items-center gap-2 px-3 py-2 rounded-xl text-left text-xs font-medium text-[#0F172A] dark:text-[#F1F5F9] hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
                    >
                      <Coins className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF]" />
                      <span>Currency Converter</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setUseInOpen(false);
                        triggerHaptic(hapticsEnabled);
                        onUseInUnit?.(transferableResult);
                      }}
                      className="w-full flex items-center gap-2 px-3 py-2 rounded-xl text-left text-xs font-medium text-[#0F172A] dark:text-[#F1F5F9] hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
                    >
                      <Ruler className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF]" />
                      <span>Unit Converter</span>
                    </button>
                  </div>
                )}
              </div>
            )}
          </div>
        )}
      </div>

      <AnimatePresence initial={false}>
        {isSciExpanded && (
          <motion.div
            key="sci-drawer"
            initial={{ opacity: 0, height: 0, y: -6 }}
            animate={{ opacity: 1, height: 'auto', y: 0 }}
            exit={{ opacity: 0, height: 0, y: -6 }}
            transition={{ type: 'spring', stiffness: 500, damping: 36 }}
            className="shrink-0 overflow-hidden"
          >
            {scientificDrawerPanel}
          </motion.div>
        )}
      </AnimatePresence>

      <div className="flex-1 min-h-0">{standardKeypad}</div>
    </div>
  );
};
