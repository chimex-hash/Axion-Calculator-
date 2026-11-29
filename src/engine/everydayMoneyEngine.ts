export interface BillBreakdown {
  originalPrice: number;
  discountSaved: number;
  taxAdded: number;
  finalTotal: number;
  perPersonShare: number;
  splitCount: number;
  formattedOriginalPrice: string;
  formattedDiscountSaved: string;
  formattedTaxAdded: string;
  formattedFinalTotal: string;
  formattedPerPersonShare: string;
}

export interface ExpenseItem {
  id: string;
  label: string;
  amount: string;
}

export interface ExpenseSummary {
  itemCount: number;
  grandTotal: number;
  formattedGrandTotal: string;
}

export const DISCOUNT_PRESETS = ['10', '15', '25', '50'] as const;
export const TAX_PRESETS = ['0', '7.5', '10', '15'] as const;

export function defaultStarterExpenses(): ExpenseItem[] {
  return [
    { id: 'exp-1', label: 'Transport', amount: '1500' },
    { id: 'exp-2', label: 'Books', amount: '4500' },
  ];
}

export function parseMoneyNumber(raw: string): number {
  const cleaned = raw.replace(/,/g, '').trim();
  if (!cleaned) return 0;
  const parsed = Number(cleaned);
  return Number.isFinite(parsed) ? parsed : 0;
}

export function formatFixedCurrency(value: number): string {
  const clean = Math.abs(value) < 0.00001 ? 0 : value;
  return new Intl.NumberFormat('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(clean);
}

export function formatFlexibleCurrency(value: number): string {
  const clean = Math.abs(value) < 0.00001 ? 0 : value;
  const rounded = Math.round(clean);
  if (Math.abs(clean - rounded) < 1e-9) {
    return new Intl.NumberFormat('en-US', {
      maximumFractionDigits: 0,
    }).format(rounded);
  }
  return formatFixedCurrency(clean);
}

export function calculateBill(
  baseAmountStr: string,
  discountPctStr: string,
  taxPctStr: string,
  splitBetweenStr: string
): BillBreakdown {
  const base = Math.max(0, parseMoneyNumber(baseAmountStr));
  const discountPct = Math.min(100, Math.max(0, parseMoneyNumber(discountPctStr)));
  const taxPct = Math.max(0, parseMoneyNumber(taxPctStr));
  const parsedSplit = Number.parseInt(splitBetweenStr.trim(), 10);
  const splitCount = Number.isFinite(parsedSplit) && parsedSplit >= 1 ? parsedSplit : 1;

  const discountSaved = base * (discountPct / 100);
  const discountedSubtotal = Math.max(0, base - discountSaved);
  const taxAdded = discountedSubtotal * (taxPct / 100);
  const finalTotal = discountedSubtotal + taxAdded;
  const perPersonShare = finalTotal / splitCount;

  return {
    originalPrice: base,
    discountSaved,
    taxAdded,
    finalTotal,
    perPersonShare,
    splitCount,
    formattedOriginalPrice: formatFixedCurrency(base),
    formattedDiscountSaved: formatFixedCurrency(discountSaved),
    formattedTaxAdded: formatFixedCurrency(taxAdded),
    formattedFinalTotal: formatFixedCurrency(finalTotal),
    formattedPerPersonShare: formatFixedCurrency(perPersonShare),
  };
}

export function summarizeExpenses(items: ExpenseItem[]): ExpenseSummary {
  let grandTotal = 0;
  for (const item of items) {
    const val = parseMoneyNumber(item.amount);
    if (val > 0) grandTotal += val;
  }
  return {
    itemCount: items.length,
    grandTotal,
    formattedGrandTotal: formatFlexibleCurrency(grandTotal),
  };
}

export function formatExpenseSummary(items: ExpenseItem[]): string {
  const summary = summarizeExpenses(items);
  const lines = ['Axion Expense Summary'];
  if (items.length === 0) {
    lines.push('(No expense items)');
  } else {
    for (const item of items) {
      const label = item.label.trim() || 'Item';
      const val = Math.max(0, parseMoneyNumber(item.amount));
      lines.push(`- ${label}: ${formatFlexibleCurrency(val)}`);
    }
  }
  const noun = summary.itemCount === 1 ? 'item' : 'items';
  lines.push(`Grand Total (${summary.itemCount} ${noun}): ${summary.formattedGrandTotal}`);
  return lines.join('\n');
}
