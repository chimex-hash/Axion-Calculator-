import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Check, ChevronDown, Copy, Search, X } from 'lucide-react';
import {
  UNIT_CATEGORIES,
  convertAllUnits,
  type UnitCategoryId,
  type UnitDefinition,
} from '../engine/unitConverter';
import { formatNumberForDisplay } from '../engine/scientificEngine';
import { copyToClipboard } from '../utils/clipboard';
import { PrecisionKey } from './PrecisionKey';

interface UnitConverterViewProps {
  isSplitPane: boolean;
  hapticsEnabled: boolean;
  categoryId: UnitCategoryId;
  onCategoryChange: (next: UnitCategoryId) => void;
  inputValue: string;
  onInputValueChange: React.Dispatch<React.SetStateAction<string>>;
}

export const UnitConverterView: React.FC<UnitConverterViewProps> = ({
  isSplitPane,
  hapticsEnabled,
  categoryId,
  onCategoryChange,
  inputValue,
  onInputValueChange,
}) => {
  const [baseUnitId, setBaseUnitId] = useState<string>('km');
  const setInputValue = onInputValueChange;
  const [copiedUnitId, setCopiedUnitId] = useState<string | null>(null);
  const [showPicker, setShowPicker] = useState(false);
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

  const baseUnit =
    category.units.find((u) => u.id === baseUnitId) ?? category.units[0];

  const allConvertedRows = useMemo(
    () => convertAllUnits(inputValue, categoryId, baseUnit.id),
    [inputValue, categoryId, baseUnit.id]
  );

  const handleCategoryChange = (nextId: UnitCategoryId) => {
    const nextCat = UNIT_CATEGORIES.find((c) => c.id === nextId);
    if (!nextCat) return;
    onCategoryChange(nextId);
    // Sensible defaults for common quick checks (e.g., GB for storage, km for length)
    const preferred =
      nextId === 'storage'
        ? 'gb'
        : nextId === 'length'
          ? 'km'
          : nextId === 'mass'
            ? 'kg'
            : nextCat.units[0].id;
    setBaseUnitId(
      nextCat.units.some((u) => u.id === preferred) ? preferred : nextCat.units[0].id
    );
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

  const handleCopyRow = (unitId: string, formattedVal: string) => {
    setCopiedUnitId(unitId);
    setTimeout(() => {
      setCopiedUnitId((curr) => (curr === unitId ? null : curr));
    }, 1500);
    void copyToClipboard(formattedVal);
  };

  useEffect(() => {
    if (showPicker) return;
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
  }, [showPicker]);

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
      {/* Category Chips */}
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
              data-testid={`unit-cat-${cat.id}`}
              onClick={() => handleCategoryChange(cat.id)}
              className={`px-3.5 py-1.5 min-h-[36px] rounded-xl text-xs font-medium border cursor-pointer whitespace-nowrap shrink-0 ${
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

      {/* Base Unit + Value Card */}
      <div className="rounded-[18px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#007C91]/40 dark:border-[#00E5FF]/40 px-3.5 py-2.5 sm:p-3.5 flex flex-col gap-1 shrink-0">
        <button
          type="button"
          onClick={() => {
            setSearchQuery('');
            setShowPicker(true);
          }}
          data-testid="unit-base-picker-btn"
          aria-label={`Select base unit, currently ${baseUnit.name}`}
          className="flex items-center justify-between w-full text-left cursor-pointer group"
        >
          <div>
            <span className="block text-[10px] font-semibold tracking-wider text-slate-500 dark:text-slate-400 uppercase">
              Base Unit
            </span>
            <span className="text-sm font-semibold text-[#334155] dark:text-[#CBD5E1] group-hover:text-[#007C91] dark:group-hover:text-[#00E5FF]">
              {baseUnit.name} ({baseUnit.symbol})
            </span>
          </div>
          <ChevronDown className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF]" />
        </button>

        <div className="flex items-baseline justify-between gap-2">
          <p
            data-testid="unit-input-value"
            className="font-tnum text-2xl sm:text-3xl font-bold text-[#0F172A] dark:text-[#F1F5F9] break-all leading-tight"
          >
            {formatNumberForDisplay(inputValue)}
          </p>
          <span className="font-tnum text-sm font-bold text-[#007C91] dark:text-[#00E5FF] shrink-0">
            {baseUnit.symbol}
          </span>
        </div>
      </div>

      {/* All Converted Units Live List */}
      <div
        data-testid="unit-all-list"
        className="flex-1 min-h-0 overflow-y-auto precision-scroll flex flex-col gap-1.5 pr-0.5"
      >
        {allConvertedRows.map((row) => {
          const isCopied = copiedUnitId === row.unit.id;
          return (
            <div
              key={row.unit.id}
              data-testid={`unit-row-${row.unit.id}`}
              className={`rounded-2xl border px-3 py-2 flex items-center justify-between gap-2 ${
                row.isBaseUnit
                  ? 'bg-[#E6F4F8] dark:bg-[#16222E] border-[#007C91]/50 dark:border-[#00E5FF]/50'
                  : 'bg-[#EAF0F6] dark:bg-[#10151E] border-[#DCE3EC] dark:border-[#232D3F]'
              }`}
            >
              <button
                type="button"
                onClick={() => setBaseUnitId(row.unit.id)}
                className="flex-1 min-w-0 text-left cursor-pointer"
                title={`Use ${row.unit.name} as base unit`}
              >
                <div className="flex items-center gap-1.5">
                  <span className="text-xs font-medium text-slate-500 dark:text-slate-400 truncate">
                    {row.unit.name} ({row.unit.symbol})
                  </span>
                  {row.isBaseUnit && (
                    <span className="text-[10px] font-bold text-[#007C91] dark:text-[#00E5FF] shrink-0">
                      BASE
                    </span>
                  )}
                </div>
                <p
                  data-testid={`unit-value-${row.unit.id}`}
                  className={`font-tnum text-base sm:text-lg font-bold break-all ${
                    row.isBaseUnit
                      ? 'text-[#007C91] dark:text-[#00E5FF]'
                      : 'text-[#0F172A] dark:text-[#F1F5F9]'
                  }`}
                >
                  {row.formattedValue}
                </p>
              </button>

              <button
                type="button"
                onClick={() => handleCopyRow(row.unit.id, row.formattedValue)}
                aria-label={`Copy ${row.unit.name} value`}
                data-testid={`unit-copy-${row.unit.id}`}
                className="flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-xs font-medium text-slate-600 dark:text-slate-300 hover:border-[#007C91] dark:hover:border-[#00E5FF] cursor-pointer shrink-0"
              >
                {isCopied ? (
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
          );
        })}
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
          <div className="w-[48%] h-full min-h-0 flex flex-col">
            {converterPane}
          </div>
          <div className="flex-1 h-full min-h-0">{keypadPane}</div>
        </div>
      ) : (
        <div className="flex-1 min-h-0 flex flex-col gap-2.5 px-3 pb-3 pt-1">
          <div className="flex-1 min-h-0 flex flex-col">
            {converterPane}
          </div>
          <div className="shrink-0 h-[212px]">{keypadPane}</div>
        </div>
      )}

      {/* Searchable Base Unit Picker Modal */}
      {showPicker && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Select base unit"
        >
          <div
            className="fixed inset-0 bg-black/55 backdrop-blur-xs"
            onClick={() => setShowPicker(false)}
            aria-hidden="true"
          />
          <div className="relative z-10 w-full max-w-md rounded-3xl bg-[#F4F7FA] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] shadow-2xl overflow-hidden flex flex-col max-h-[75vh]">
            <div className="flex items-center justify-between px-5 py-3.5 border-b border-[#DCE3EC] dark:border-[#232D3F]">
              <h2 className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Select Base Unit
              </h2>
              <button
                type="button"
                onClick={() => setShowPicker(false)}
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
                    setBaseUnitId(unit.id);
                    setShowPicker(false);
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
