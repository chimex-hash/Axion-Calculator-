import Decimal from 'decimal.js';

export interface CurrencyInfo {
  code: string;
  name: string;
  symbol: string;
}

export const CURRENCIES: CurrencyInfo[] = [
  { code: 'NGN', name: 'Nigerian Naira', symbol: '₦' },
  { code: 'USD', name: 'US Dollar', symbol: '$' },
  { code: 'GBP', name: 'British Pound', symbol: '£' },
  { code: 'EUR', name: 'Euro', symbol: '€' },
  { code: 'CAD', name: 'Canadian Dollar', symbol: 'C$' },
  { code: 'GHS', name: 'Ghanaian Cedi', symbol: '₵' },
  { code: 'KES', name: 'Kenyan Shilling', symbol: 'KSh' },
  { code: 'ZAR', name: 'South African Rand', symbol: 'R' },
  { code: 'JPY', name: 'Japanese Yen', symbol: '¥' },
  { code: 'CNY', name: 'Chinese Yuan', symbol: '¥' },
  { code: 'AED', name: 'UAE Dirham', symbol: 'د.إ' },
  { code: 'INR', name: 'Indian Rupee', symbol: '₹' },
  { code: 'CHF', name: 'Swiss Franc', symbol: 'CHF' },
  { code: 'AUD', name: 'Australian Dollar', symbol: 'A$' },
  { code: 'BRL', name: 'Brazilian Real', symbol: 'R$' },
  { code: 'MXN', name: 'Mexican Peso', symbol: 'MX$' },
  { code: 'SGD', name: 'Singapore Dollar', symbol: 'S$' },
  { code: 'HKD', name: 'Hong Kong Dollar', symbol: 'HK$' },
  { code: 'KRW', name: 'South Korean Won', symbol: '₩' },
  { code: 'SAR', name: 'Saudi Riyal', symbol: '﷼' },
  { code: 'EGP', name: 'Egyptian Pound', symbol: 'E£' },
  { code: 'MAD', name: 'Moroccan Dirham', symbol: 'MAD' },
  { code: 'XOF', name: 'West African CFA Franc', symbol: 'CFA' },
  { code: 'SEK', name: 'Swedish Krona', symbol: 'kr' },
];

/**
 * Deterministic fallback rates relative to 1 USD so the app works immediately offline
 * on first launch before live network refresh succeeds.
 */
export const DEFAULT_USD_RATES: Record<string, number> = {
  USD: 1,
  NGN: 1620.5,
  EUR: 0.9412,
  GBP: 0.7934,
  CAD: 1.402,
  GHS: 15.85,
  KES: 129.4,
  ZAR: 18.12,
  JPY: 154.25,
  CNY: 7.24,
  AED: 3.6725,
  INR: 84.42,
  CHF: 0.884,
  AUD: 1.538,
  BRL: 5.79,
  MXN: 20.34,
  SGD: 1.342,
  HKD: 7.78,
  KRW: 1396.5,
  SAR: 3.75,
  EGP: 49.55,
  MAD: 9.95,
  XOF: 617.3,
  SEK: 10.94,
};

export interface CachedRatesPayload {
  base: 'USD';
  rates: Record<string, number>;
  updatedAt: string;
  source: 'live' | 'cached';
}

export function convertCurrency(
  amountStr: string,
  fromCode: string,
  toCode: string,
  ratesVsUsd: Record<string, number>,
  customRateOverride?: { enabled: boolean; rateStr: string }
): { formattedResult: string; effectiveRate: string } {
  const cleaned = amountStr.replace(/,/g, '').trim();
  let amount: Decimal;
  try {
    amount = !cleaned || cleaned === '.' || cleaned === '-' ? new Decimal(0) : new Decimal(cleaned);
  } catch {
    amount = new Decimal(0);
  }

  if (customRateOverride?.enabled) {
    let customRate: Decimal;
    try {
      const r = customRateOverride.rateStr.replace(/,/g, '').trim();
      customRate = !r || r === '.' ? new Decimal(0) : new Decimal(r);
    } catch {
      customRate = new Decimal(0);
    }
    const result = amount.times(customRate);
    return {
      formattedResult: formatCurrencyValue(result),
      effectiveRate: formatRateValue(customRate),
    };
  }

  const fromRate = ratesVsUsd[fromCode] ?? DEFAULT_USD_RATES[fromCode] ?? 1;
  const toRate = ratesVsUsd[toCode] ?? DEFAULT_USD_RATES[toCode] ?? 1;

  const pairRate = new Decimal(toRate).div(new Decimal(fromRate));
  const result = amount.times(pairRate);

  return {
    formattedResult: formatCurrencyValue(result),
    effectiveRate: formatRateValue(pairRate),
  };
}

export function formatCurrencyValue(val: Decimal): string {
  if (!val.isFinite() || val.isZero()) return '0';
  const rounded = val.toDecimalPlaces(4, Decimal.ROUND_HALF_UP);
  const fixed = rounded.toFixed();
  return fixed.includes('.') ? fixed.replace(/\.?0+$/, '') : fixed;
}

export function formatRateValue(val: Decimal): string {
  if (!val.isFinite() || val.isZero()) return '0';
  const rounded = val.toSignificantDigits(6, Decimal.ROUND_HALF_UP);
  const fixed = rounded.toFixed();
  return fixed.includes('.') ? fixed.replace(/\.?0+$/, '') : fixed;
}

export async function fetchLiveRates(): Promise<CachedRatesPayload> {
  if (typeof navigator !== 'undefined' && navigator.onLine === false) {
    throw new Error('Offline: using cached exchange rates');
  }

  // Primary: open.er-api.com (no API key required, supports NGN, GHS, KES, ZAR, etc.)
  try {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 7000);
    const res = await fetch('https://open.er-api.com/v6/latest/USD', {
      signal: controller.signal,
      cache: 'no-store',
    });
    clearTimeout(timer);
    if (res.ok) {
      const data = (await res.json()) as {
        result?: string;
        rates?: Record<string, number>;
        time_last_update_utc?: string;
      };
      if (data.result === 'success' && data.rates) {
        return {
          base: 'USD',
          rates: { ...DEFAULT_USD_RATES, ...data.rates },
          updatedAt: new Date().toISOString(),
          source: 'live',
        };
      }
    }
  } catch {
    // Fall through to secondary endpoint
  }

  // Secondary: Frankfurter API (no API key required)
  const controller2 = new AbortController();
  const timer2 = setTimeout(() => controller2.abort(), 7000);
  const res2 = await fetch('https://api.frankfurter.app/latest?from=USD', {
    signal: controller2.signal,
    cache: 'no-store',
  });
  clearTimeout(timer2);
  if (!res2.ok) {
    throw new Error('Unable to reach live exchange rate service');
  }
  const data2 = (await res2.json()) as { rates?: Record<string, number> };
  if (!data2.rates) {
    throw new Error('Malformed exchange rate response');
  }
  return {
    base: 'USD',
    rates: { ...DEFAULT_USD_RATES, ...data2.rates, USD: 1 },
    updatedAt: new Date().toISOString(),
    source: 'live',
  };
}
