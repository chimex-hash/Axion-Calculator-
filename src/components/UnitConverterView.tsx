import React, { useEffect, useMemo, useRef, useState } from 'react';
import { ArrowUpDown, Check, ChevronDown, Copy, Search, X } from 'lucide-react';
import {
  UNIT_CATEGORIES,
  convertUnit,
  type UnitCategoryId,
  type UnitDefinition,
} from '../engine/unitConverter';
import { formatNumberForDisplay } from '../engine/scientificEngine';
import { copyToClipboard } from '../utils/clipboard';
import { PrecisionKey } from './PrecisionKey';

interface UnitConverterViewProps {
  isSplitPane: boolean;
  hapticsEnabled: boolean;
}

export const UnitConverterView: React.FC<UnitConverterViewProps> = ({
  isSplitPane,
  hapticsEnabled,
}) => {
  const [categoryId, setCategoryId] = useState<UnitCategoryId>('length');
  const [fromUnitId, setFromUnitId] = useState<string>('km');
  const [toUnitId, setToUnitId] = useState<string>('mi');
  const [inputValue, setInputValue] = useState<string>('1');
  const [copied, setCopied] = useState(false);
  const [pickerTarget, setPickerTarget] = useState<'from' | 'to' | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const categoryScrollRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (categoryScrollRef.current) {
      categoryScrollRef.current.scrollLeft = 0;
    }
  }, []);

  const category = useMemo(
    () => UNIT_CATEGORIES.find((c) => c.id === categoryId) ?? UNIT_CATEGORIES[0],
    [categoryId]
  );

  const fromUnit =
    category.units.find((u) => u.id === fromUnitId) ?? category.units[0];
  const toUnit =
    category.units.find((u) => u.id === toUnitId) ??
    category.units[1] ??
    category.units[0];

  const convertedOutput = useMemo(
    () => convertUnit(inputValue, categoryId, fromUnit.id, toUnit.id),
    [inputValue, categoryId, fromUnit.id, toUnit.id]
  );

  const handleCategoryChange = (nextId: UnitCategoryId) => {
    const nextCat = UNIT_CATEGORIES.find((c) => c.id === nextId);
    if (!nextCat) return;
    setCategoryId(nextId);
    setFromUnitId(nextCat.units[0].id);
    setToUnitId((nextCat.units[1] ?? nextCat.units[0]).id);
  };

  const handleSwap = () => {
    setFromUnitId(toUnit.id);
    setToUnitId(fromUnit.id);
  };

  const appendDigit = (token: string) => {
    setInputValue((curr) => {
      if (token === '.' && curr.includes('.')) return curr;
      if (curr === '0' && token !== '.') return token;
      return curr + token;
    });
  };

  const handleBackspace = () => {
    setInputValue((curr) => {
      const next = curr.slice(0, -1);
      return next === '' || next === '-' ? '0' : next;
    });
  };

  const handleNegate = () => {
    setInputValue((curr) => (curr.startsWith('-') ? curr.slice(1) : '-' + curr));
  };

  const handleCopy = () => {
    setCopied(true);
    setTimeout(() => setCopied(false), 1600);
    void copyToClipboard(convertedOutput);
  };

  useEffect(() => {
    if (pickerTarget !== null) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (
        e.target instanceof HTMLInputElement ||
        e.target instanceof HTMLTextAreaElement
      ) {
        return;
      }
      if (e.key >= '0' && e.key <= '9') {
        appendDigit(e.key);
      } else if (e.key === '.') {
        appendDigit('.');
      } else if (e.key === 'Backspace') {
        e.preventDefault();
        handleBackspace();
      } else if (e.key === 'Delete') {
        setInputValue('0');
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [pickerTarget]);

  const filteredUnits = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return category.units;
    return category.units.filter(
      (u) =>
        u.name.toLowerCase().includes(q) || u.symbol.toLowerCase().includes(q)
    );
  }, [category.units, searchQuery]);

  const converterPane = (
    <div className="flex flex-col gap-2 sm:gap-2.5 h-full min-h-0">
      {/* Category Chips with 16px start and end padding starting at Length */}
      <div
        ref={categoryScrollRef}
        role="tablist"
        aria-label="Unit categories"
        data-testid="unit-category-row"
        className={`flex items-center gap-2 overflow-x-auto precision-scroll px-4 pb-0.5 shrink-0 ${
          isSplitPane ? '' : '-mx-3'
        }`}
      >
        {UNIT_CATEGORIES.map((cat) => {
          const active = cat.id === categoryId;
          return (
            <button
              key={cat.id}
              type="button"
              role="tab"
              aria-selected={active}
              onClick={() => handleCategoryChange(cat.id)}
              className={`px-3.5 py-1.5 min-h-[36px] rounded-xl text-xs font-medium border transition-colors cursor-pointer whitespace-nowrap shrink-0 ${
                active
                  ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91]/40 dark:border-[#00E5FF]/40'
                  : 'bg-white dark:bg-[#141923] text-slate-600 dark:text-slate-300 border-[#DCE3EC] dark:border-[#232D3F] hover:bg-slate-50 dark:hover:bg-[#1B2230]'
              }`}
            >
              {cat.label}
            </button>
          );
        })}
      </div>

      <div className="flex flex-col gap-2">
        {/* From Card */}
        <div className="rounded-[18px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-3 sm:p-4 flex flex-col gap-1.5">
          <button
            type="button"
            onClick={() => {
              setSearchQuery('');
              setPickerTarget('from');
            }}
            aria-label={`Select source unit, currently ${fromUnit.name}`}
            className="flex items-center justify-between w-full text-left py-0.5 min-h-[34px] cursor-pointer group"
          >
            <span className="text-sm font-medium text-[#334155] dark:text-[#CBD5E1] group-hover:text-[#007C91] dark:group-hover:text-[#00E5FF] transition-colors">
              {fromUnit.name} ({fromUnit.symbol})
            </span>
            <ChevronDown className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF]" />
          </button>

          <div className="flex items-baseline justify-between gap-2">
            <p
              data-testid="unit-input-value"
              className="font-tnum text-2xl sm:text-3xl font-semibold text-[#0F172A] dark:text-[#F1F5F9] break-all leading-tight"
            >
              {formatNumberForDisplay(inputValue)}
            </p>
            <span className="font-tnum text-xs text-slate-500 dark:text-slate-400 shrink-0">
              {fromUnit.symbol}
            </span>
          </div>
        </div>

        {/* Swap Button */}
        <div className="flex justify-center">
          <button
            type="button"
            onClick={handleSwap}
            aria-label="Swap units"
            className="flex items-center gap-1.5 px-3.5 py-1.5 min-h-[34px] rounded-xl bg-[#E6F4F8] dark:bg-[#16222E] border border-[#007C91]/30 dark:border-[#00E5FF]/30 text-[#007C91] dark:text-[#00E5FF] text-xs font-semibold hover:opacity-90 active:scale-[0.96] transition-all cursor-pointer"
          >
            <ArrowUpDown className="w-3.5 h-3.5" />
            <span>Swap</span>
          </button>
        </div>

        {/* To Card */}
        <div className="rounded-[18px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-3 sm:p-4 flex flex-col gap-1.5">
          <button
            type="button"
            onClick={() => {
              setSearchQuery('');
              setPickerTarget('to');
            }}
            aria-label={`Select target unit, currently ${toUnit.name}`}
            className="flex items-center justify-between w-full text-left py-0.5 min-h-[34px] cursor-pointer group"
          >
            <span className="text-sm font-medium text-[#334155] dark:text-[#CBD5E1] group-hover:text-[#007C91] dark:group-hover:text-[#00E5FF] transition-colors">
              {toUnit.name} ({toUnit.symbol})
            </span>
            <ChevronDown className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF]" />
          </button>

          <div className="flex items-center justify-between gap-2">
            <p
              data-testid="unit-output-value"
              className="font-tnum text-2xl sm:text-3xl font-semibold text-[#007C91] dark:text-[#00E5FF] break-all leading-tight"
            >
              {formatNumberForDisplay(convertedOutput)}
            </p>
            <button
              type="button"
              onClick={handleCopy}
              aria-label="Copy converted result"
              data-testid="unit-copy-btn"
              className="flex items-center gap-1.5 px-3 py-1.5 min-h-[36px] rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-xs font-medium text-slate-600 dark:text-slate-300 hover:border-[#007C91] dark:hover:border-[#00E5FF] transition-colors cursor-pointer shrink-0"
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
        </div>
      </div>
    </div>
  );

  // Full-width, edge-to-edge 4x4 numeric keypad matching CalculatorView
  const keypadPane = (
    <div
      data-testid="unit-keypad"
      className="flex flex-col gap-2 h-full w-full"
    >
      <div className="grid grid-cols-4 gap-2 flex-1">
        <PrecisionKey label="7" onPress={() => appendDigit('7')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="8" onPress={() => appendDigit('8')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="9" onPress={() => appendDigit('9')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="⌫" ariaLabel="Backspace" onPress={handleBackspace} variant="operator" size="op" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-2 flex-1">
        <PrecisionKey label="4" onPress={() => appendDigit('4')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="5" onPress={() => appendDigit('5')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="6" onPress={() => appendDigit('6')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="AC" ariaLabel="Clear input" onPress={() => setInputValue('0')} variant="utility" className="text-[18px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-2 flex-1">
        <PrecisionKey label="1" onPress={() => appendDigit('1')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="2" onPress={() => appendDigit('2')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="3" onPress={() => appendDigit('3')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        {categoryId === 'temperature' ? (
          <PrecisionKey label="±" ariaLabel="Toggle negative sign" onPress={handleNegate} variant="scientific" size="op" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        ) : (
          <PrecisionKey label="00" onPress={() => appendDigit('00')} variant="digit" className="text-[18px] sm:text-[19px]" hapticsEnabled={hapticsEnabled} />
        )}
      </div>

      <div className="grid grid-cols-4 gap-2 flex-1">
        <div className="col-span-2 h-full">
          <PrecisionKey label="0" onPress={() => appendDigit('0')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        </div>
        <div className="col-span-2 h-full">
          <PrecisionKey label="." ariaLabel="Decimal point" onPress={() => appendDigit('.')} variant="digit" className="text-[20px]" hapticsEnabled={hapticsEnabled} />
        </div>
      </div>
    </div>
  );

  return (
    <>
      {isSplitPane ? (
        <div
          data-testid="unit-split-layout"
          className="flex-1 min-h-0 flex items-stretch px-4 pb-4 pt-1 gap-3.5"
        >
          <div className="w-[46%] h-full overflow-y-auto precision-scroll pr-1">
            {converterPane}
          </div>
          <div className="flex-1 h-full min-h-0">{keypadPane}</div>
        </div>
      ) : (
        <div className="flex-1 min-h-0 flex flex-col gap-2.5 px-3 pb-3 pt-1">
          <div className="shrink-0 max-h-[54%] overflow-y-auto precision-scroll">
            {converterPane}
          </div>
          <div className="flex-1 min-h-[216px]">{keypadPane}</div>
        </div>
      )}

      {/* Searchable Unit Picker Modal */}
      {pickerTarget && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Select unit"
        >
          <div
            className="fixed inset-0 bg-black/55 backdrop-blur-xs"
            onClick={() => setPickerTarget(null)}
            aria-hidden="true"
          />
          <div className="relative z-10 w-full max-w-md rounded-3xl bg-[#F4F7FA] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] shadow-2xl overflow-hidden flex flex-col max-h-[75vh]">
            <div className="flex items-center justify-between px-5 py-3.5 border-b border-[#DCE3EC] dark:border-[#232D3F]">
              <h2 className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Select {pickerTarget === 'from' ? 'Source' : 'Target'} Unit
              </h2>
              <button
                type="button"
                onClick={() => setPickerTarget(null)}
                aria-label="Close unit picker"
                className="flex items-center justify-center min-w-[36px] min-h-[36px] rounded-xl text-slate-500 hover:bg-slate-200/60 dark:hover:bg-[#141923] cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="p-3 border-b border-[#DCE3EC] dark:border-[#232D3F]">
              <div className="relative">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search unit name or symbol…"
                  aria-label="Search units"
                  autoFocus
                  className="w-full pl-9 pr-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
                />
              </div>
            </div>
            <div className="flex-1 overflow-y-auto precision-scroll p-2 space-y-1">
              {filteredUnits.map((unit: UnitDefinition) => (
                <button
                  key={unit.id}
                  type="button"
                  onClick={() => {
                    if (pickerTarget === 'from') setFromUnitId(unit.id);
                    else setToUnitId(unit.id);
                    setPickerTarget(null);
                  }}
                  className="w-full flex items-center justify-between px-3.5 py-2.5 min-h-[44px] rounded-xl text-left text-sm hover:bg-white dark:hover:bg-[#141923] text-[#0F172A] dark:text-[#F1F5F9] cursor-pointer"
                >
                  <span>{unit.name}</span>
                  <span className="font-tnum text-xs font-semibold text-[#007C91] dark:text-[#00E5FF]">
                    {unit.symbol}
                  </span>
                </button>
              ))}
              {filteredUnits.length === 0 && (
                <p className="text-center text-xs text-slate-500 py-8">
                  No matching units found.
                </p>
              )}
            </div>
          </div>
        </div>
      )}
    </>
  );
};
