import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowUpDown,
  Check,
  ChevronDown,
  Copy,
  RefreshCw,
  Search,
  X,
} from 'lucide-react';
import {
  CURRENCIES,
  DEFAULT_USD_RATES,
  convertCurrency,
  fetchLiveRates,
  type CurrencyInfo,
} from '../engine/currencyConverter';
import { formatNumberForDisplay } from '../engine/scientificEngine';
import { usePersistentState } from '../hooks/usePersistentState';
import { copyToClipboard } from '../utils/clipboard';
import { PrecisionKey } from './PrecisionKey';

interface CurrencyConverterViewProps {
  isSplitPane: boolean;
  hapticsEnabled: boolean;
  amountInput: string;
  onAmountInputChange: React.Dispatch<React.SetStateAction<string>>;
}

export const CurrencyConverterView: React.FC<CurrencyConverterViewProps> = ({
  isSplitPane,
  hapticsEnabled,
  amountInput,
  onAmountInputChange,
}) => {
  const [fromCode, setFromCode] = usePersistentState('axion_curr_from', 'USD');
  const [toCode, setToCode] = usePersistentState('axion_curr_to', 'NGN');
  const setAmountInput = onAmountInputChange;

  const [cachedRates, setCachedRates] = usePersistentState<Record<string, number>>(
    'axion_cached_rates',
    DEFAULT_USD_RATES
  );
  const [lastUpdated, setLastUpdated] = usePersistentState<string>(
    'axion_rates_updated',
    'Offline baseline'
  );
  const [rateSource, setRateSource] = usePersistentState<'live' | 'cached'>(
    'axion_rates_source',
    'cached'
  );

  const [customRateEnabled, setCustomRateEnabled] = useState(false);
  const [customRateInput, setCustomRateInput] = useState('1650');
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [refreshStatus, setRefreshStatus] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);

  const [pickerTarget, setPickerTarget] = useState<'from' | 'to' | null>(null);
  const [searchQuery, setSearchQuery] = useState('');

  const fromCurrency =
    CURRENCIES.find((c) => c.code === fromCode) ?? CURRENCIES[0];
  const toCurrency =
    CURRENCIES.find((c) => c.code === toCode) ?? CURRENCIES[1];

  const { formattedResult, effectiveRate } = useMemo(
    () =>
      convertCurrency(amountInput, fromCode, toCode, cachedRates, {
        enabled: customRateEnabled,
        rateStr: customRateInput,
      }),
    [amountInput, fromCode, toCode, cachedRates, customRateEnabled, customRateInput]
  );

  const handleRefresh = async () => {
    setIsRefreshing(true);
    setRefreshStatus(null);
    try {
      const payload = await fetchLiveRates();
      setCachedRates(payload.rates);
      setRateSource('live');
      const formattedTime = new Date(payload.updatedAt).toLocaleString([], {
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
      });
      setLastUpdated(formattedTime);
    } catch {
      setRateSource('cached');
      setRefreshStatus('Offline mode: using cached rates');
    } finally {
      setIsRefreshing(false);
    }
  };

  useEffect(() => {
    if (rateSource === 'cached' && lastUpdated === 'Offline baseline') {
      void handleRefresh();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const appendDigit = (token: string) => {
    setAmountInput((curr) => {
      if (token === '.' && curr.includes('.')) return curr;
      if (curr === '0' && token !== '.') return token;
      return curr + token;
    });
  };

  const handleBackspace = () => {
    setAmountInput((curr) => {
      const next = curr.slice(0, -1);
      return next === '' ? '0' : next;
    });
  };

  const handleSwap = () => {
    setFromCode(toCode);
    setToCode(fromCode);
  };

  const handleCopy = () => {
    setCopied(true);
    setTimeout(() => setCopied(false), 1600);
    void copyToClipboard(formattedResult);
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
      if (e.key >= '0' && e.key <= '9') appendDigit(e.key);
      else if (e.key === '.') appendDigit('.');
      else if (e.key === 'Backspace') {
        e.preventDefault();
        handleBackspace();
      } else if (e.key === 'Delete') setAmountInput('0');
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [pickerTarget]);

  const filteredCurrencies = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return CURRENCIES;
    return CURRENCIES.filter(
      (c) =>
        c.code.toLowerCase().includes(q) ||
        c.name.toLowerCase().includes(q) ||
        c.symbol.toLowerCase().includes(q)
    );
  }, [searchQuery]);

  const converterPane = (
    <div className="flex flex-col gap-2 sm:gap-2.5 h-full min-h-0">
      <div className="flex items-center justify-between gap-2 px-0.5">
        <div className="text-xs text-slate-500 dark:text-slate-400">
          <span>Last updated: {lastUpdated}</span>
          <span className="mx-1.5" aria-hidden="true">·</span>
          <span>{rateSource === 'live' ? 'Live' : 'Offline Cache'}</span>
        </div>
        <button
          type="button"
          onClick={handleRefresh}
          disabled={isRefreshing}
          data-testid="refresh-rates-btn"
          aria-label="Refresh exchange rates"
          className="flex items-center gap-1.5 px-3 py-1.5 min-h-[34px] rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-xs font-semibold text-[#007C91] dark:text-[#00E5FF] hover:border-[#007C91] dark:hover:border-[#00E5FF] disabled:opacity-50 transition-colors cursor-pointer shrink-0"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${isRefreshing ? 'animate-spin' : ''}`} />
          <span>Refresh Rates</span>
        </button>
      </div>

      {refreshStatus && (
        <p className="text-xs text-amber-600 dark:text-amber-400 px-0.5">
          {refreshStatus}
        </p>
      )}

      {/* From Currency Card */}
      <div className="rounded-[18px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-3 sm:p-4 flex flex-col gap-1.5">
        <button
          type="button"
          onClick={() => {
            setSearchQuery('');
            setPickerTarget('from');
          }}
          aria-label={`Select source currency, currently ${fromCurrency.code}`}
          className="flex items-center justify-between w-full text-left py-0.5 min-h-[34px] cursor-pointer group"
        >
          <span className="text-sm font-medium text-[#334155] dark:text-[#CBD5E1] group-hover:text-[#007C91] dark:group-hover:text-[#00E5FF]">
            {fromCurrency.code} — {fromCurrency.name}
          </span>
          <ChevronDown className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF]" />
        </button>
        <p
          data-testid="currency-input-value"
          className="font-tnum text-2xl sm:text-3xl font-semibold text-[#0F172A] dark:text-[#F1F5F9] break-all leading-tight"
        >
          {fromCurrency.symbol} {formatNumberForDisplay(amountInput)}
        </p>
      </div>

      {/* Rate Line + Swap */}
      <div className="flex items-center justify-between gap-2 px-0.5">
        <p className="font-tnum text-xs text-slate-500 dark:text-slate-400">
          1 {fromCode} = {formatNumberForDisplay(effectiveRate)} {toCode}
        </p>
        <button
          type="button"
          onClick={handleSwap}
          aria-label="Swap currencies"
          className="flex items-center gap-1.5 px-3.5 py-1 min-h-[34px] rounded-xl bg-[#E6F4F8] dark:bg-[#16222E] border border-[#007C91]/30 dark:border-[#00E5FF]/30 text-[#007C91] dark:text-[#00E5FF] text-xs font-semibold hover:opacity-90 active:scale-[0.96] transition-all cursor-pointer"
        >
          <ArrowUpDown className="w-3.5 h-3.5" />
          <span>Swap</span>
        </button>
      </div>

      {/* To Currency Card + Copy Button */}
      <div className="rounded-[18px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-3 sm:p-4 flex flex-col gap-1.5">
        <button
          type="button"
          onClick={() => {
            setSearchQuery('');
            setPickerTarget('to');
          }}
          aria-label={`Select target currency, currently ${toCurrency.code}`}
          className="flex items-center justify-between w-full text-left py-0.5 min-h-[34px] cursor-pointer group"
        >
          <span className="text-sm font-medium text-[#334155] dark:text-[#CBD5E1] group-hover:text-[#007C91] dark:group-hover:text-[#00E5FF]">
            {toCurrency.code} — {toCurrency.name}
          </span>
          <ChevronDown className="w-4 h-4 text-[#007C91] dark:text-[#00E5FF]" />
        </button>

        <div className="flex items-center justify-between gap-2">
          <p
            data-testid="currency-output-value"
            className="font-tnum text-2xl sm:text-3xl font-semibold text-[#007C91] dark:text-[#00E5FF] break-all leading-tight"
          >
            {toCurrency.symbol} {formatNumberForDisplay(formattedResult)}
          </p>
          <button
            type="button"
            onClick={handleCopy}
            aria-label="Copy converted currency"
            data-testid="currency-copy-btn"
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

      {/* Custom Rate Override */}
      <div className="rounded-2xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] px-3.5 py-2.5 flex flex-col gap-2">
        <div className="flex items-center justify-between">
          <label
            htmlFor="custom-rate-toggle"
            className="text-sm font-medium text-[#0F172A] dark:text-[#F1F5F9] cursor-pointer"
          >
            Custom Rate
          </label>
          <button
            id="custom-rate-toggle"
            type="button"
            role="switch"
            aria-checked={customRateEnabled}
            aria-label="Toggle Custom Rate override"
            onClick={() => setCustomRateEnabled((v) => !v)}
            className={`relative inline-flex h-6 w-11 items-center rounded-full border transition-colors cursor-pointer ${
              customRateEnabled
                ? 'bg-[#007C91]/25 dark:bg-[#00E5FF]/25 border-[#007C91] dark:border-[#00E5FF]'
                : 'bg-slate-300 dark:bg-slate-700 border-slate-400 dark:border-slate-600'
            }`}
          >
            <span
              className={`inline-block h-4.5 w-4.5 rounded-full transition-transform ${
                customRateEnabled
                  ? 'translate-x-5.5 bg-[#007C91] dark:bg-[#00E5FF]'
                  : 'translate-x-0.5 bg-white dark:bg-slate-300'
              }`}
            />
          </button>
        </div>

        {customRateEnabled && (
          <div className="flex items-center gap-2">
            <span className="font-tnum text-xs text-slate-500 dark:text-slate-400 whitespace-nowrap">
              1 {fromCode} =
            </span>
            <input
              type="text"
              inputMode="decimal"
              value={customRateInput}
              onChange={(e) => setCustomRateInput(e.target.value)}
              aria-label="Custom exchange rate value"
              data-testid="custom-rate-input"
              className="flex-1 px-3 py-1.5 rounded-xl bg-[#F4F7FA] dark:bg-[#0A0D12] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
            />
            <span className="font-tnum text-xs text-slate-500 dark:text-slate-400">
              {toCode}
            </span>
          </div>
        )}
      </div>
    </div>
  );

  // Full-width, edge-to-edge 4x4 numeric keypad matching CalculatorView
  const keypadPane = (
    <div
      data-testid="currency-keypad"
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
        <PrecisionKey label="AC" ariaLabel="Clear amount" onPress={() => setAmountInput('0')} variant="utility" className="text-[18px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
      </div>

      <div className="grid grid-cols-4 gap-2 flex-1">
        <PrecisionKey label="1" onPress={() => appendDigit('1')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="2" onPress={() => appendDigit('2')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="3" onPress={() => appendDigit('3')} variant="digit" className="text-[19px] sm:text-[20px]" hapticsEnabled={hapticsEnabled} />
        <PrecisionKey label="00" onPress={() => appendDigit('00')} variant="digit" className="text-[18px] sm:text-[19px]" hapticsEnabled={hapticsEnabled} />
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
          data-testid="currency-split-layout"
          className="flex-1 min-h-0 flex items-stretch px-4 pb-4 pt-1 gap-3.5"
        >
          <div className="w-[46%] h-full overflow-y-auto precision-scroll pr-1">
            {converterPane}
          </div>
          <div className="flex-1 h-full min-h-0">{keypadPane}</div>
        </div>
      ) : (
        <div className="flex-1 min-h-0 flex flex-col gap-2.5 px-3 pb-3 pt-1">
          <div className="shrink-0 max-h-[56%] overflow-y-auto precision-scroll">
            {converterPane}
          </div>
          <div className="flex-1 min-h-[212px]">{keypadPane}</div>
        </div>
      )}

      {/* Searchable Currency Picker Modal */}
      {pickerTarget && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Select currency"
        >
          <div
            className="fixed inset-0 bg-black/55 backdrop-blur-xs"
            onClick={() => setPickerTarget(null)}
            aria-hidden="true"
          />
          <div className="relative z-10 w-full max-w-md rounded-3xl bg-[#F4F7FA] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] shadow-2xl overflow-hidden flex flex-col max-h-[75vh]">
            <div className="flex items-center justify-between px-5 py-3.5 border-b border-[#DCE3EC] dark:border-[#232D3F]">
              <h2 className="text-sm font-bold text-[#0F172A] dark:text-[#F1F5F9]">
                Select {pickerTarget === 'from' ? 'Source' : 'Target'} Currency
              </h2>
              <button
                type="button"
                onClick={() => setPickerTarget(null)}
                aria-label="Close currency picker"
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
                  placeholder="Search code, name, or symbol…"
                  aria-label="Search currencies"
                  autoFocus
                  className="w-full pl-9 pr-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
                />
              </div>
            </div>
            <div className="flex-1 overflow-y-auto precision-scroll p-2 space-y-1">
              {filteredCurrencies.map((item: CurrencyInfo) => (
                <button
                  key={item.code}
                  type="button"
                  onClick={() => {
                    if (pickerTarget === 'from') setFromCode(item.code);
                    else setToCode(item.code);
                    setPickerTarget(null);
                  }}
                  className="w-full flex items-center justify-between px-3.5 py-2.5 min-h-[44px] rounded-xl text-left text-sm hover:bg-white dark:hover:bg-[#141923] text-[#0F172A] dark:text-[#F1F5F9] cursor-pointer"
                >
                  <span>
                    <strong className="font-tnum mr-2">{item.code}</strong>
                    <span className="text-slate-600 dark:text-slate-300">
                      {item.name}
                    </span>
                  </span>
                  <span className="font-tnum text-xs font-semibold text-[#007C91] dark:text-[#00E5FF]">
                    {item.symbol}
                  </span>
                </button>
              ))}
              {filteredCurrencies.length === 0 && (
                <p className="text-center text-xs text-slate-500 py-8">
                  No matching currencies found.
                </p>
              )}
            </div>
          </div>
        </div>
      )}
    </>
  );
};
