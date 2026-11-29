import React, { useMemo, useState } from 'react';
import { Check, Copy, Plus, Receipt, Tag, Trash2 } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import {
  DISCOUNT_PRESETS,
  TAX_PRESETS,
  calculateBill,
  formatExpenseSummary,
  summarizeExpenses,
  type ExpenseItem,
} from '../engine/everydayMoneyEngine';
import { copyToClipboard } from '../utils/clipboard';

export type MoneyTab = 'bill' | 'scratchpad';

interface EverydayMoneyViewProps {
  isSplitPane: boolean;
  activeTab: MoneyTab;
  onTabChange: (tab: MoneyTab) => void;
  baseInput: string;
  onBaseInputChange: (val: string) => void;
  expenses: ExpenseItem[];
  onExpensesChange: React.Dispatch<React.SetStateAction<ExpenseItem[]>>;
}

export const EverydayMoneyView: React.FC<EverydayMoneyViewProps> = ({
  isSplitPane,
  activeTab,
  onTabChange,
  baseInput,
  onBaseInputChange,
  expenses,
  onExpensesChange,
}) => {
  const setExpenses = onExpensesChange;

  // Bill, Discount & Tax state
  const [discountInput, setDiscountInput] = useState('15');
  const [taxInput, setTaxInput] = useState('7.5');
  const [splitInput, setSplitInput] = useState('1');
  const [copiedSummary, setCopiedSummary] = useState(false);

  const breakdown = useMemo(
    () => calculateBill(baseInput, discountInput, taxInput, splitInput),
    [baseInput, discountInput, taxInput, splitInput]
  );

  const expenseSummary = useMemo(() => summarizeExpenses(expenses), [expenses]);

  const handleAddExpense = () => {
    setExpenses((prev) => [
      ...prev,
      {
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        label: `Item ${prev.length + 1}`,
        amount: '0',
      },
    ]);
  };

  const handleUpdateExpense = (
    id: string,
    patch: Partial<Pick<ExpenseItem, 'label' | 'amount'>>
  ) => {
    setExpenses((prev) =>
      prev.map((item) => {
        if (item.id !== id) return item;
        const nextAmount =
          patch.amount !== undefined
            ? patch.amount.replace(/[^0-9.,]/g, '')
            : item.amount;
        return {
          ...item,
          label: patch.label ?? item.label,
          amount: nextAmount,
        };
      })
    );
  };

  const handleDeleteExpense = (id: string) => {
    setExpenses((prev) => prev.filter((item) => item.id !== id));
  };

  const handleCopySummary = () => {
    const text = formatExpenseSummary(expenses);
    setCopiedSummary(true);
    setTimeout(() => setCopiedSummary(false), 1800);
    void copyToClipboard(text);
  };

  const billInputPanel = (
    <div className="rounded-[20px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-4 flex flex-col gap-3">
      <label className="flex flex-col gap-1">
        <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
          Base Amount
        </span>
        <input
          type="text"
          inputMode="decimal"
          value={baseInput}
          onChange={(e) => onBaseInputChange(e.target.value.replace(/[^0-9.,]/g, ''))}
          data-testid="bill-base-input"
          aria-label="Base Amount"
          className="w-full px-3 py-2.5 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-base font-semibold text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
        />
      </label>

      <div className="grid grid-cols-2 gap-2.5">
        <label className="flex flex-col gap-1">
          <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
            Discount %
          </span>
          <input
            type="text"
            inputMode="decimal"
            value={discountInput}
            onChange={(e) => setDiscountInput(e.target.value.replace(/[^0-9.]/g, ''))}
            data-testid="bill-discount-input"
            aria-label="Discount percentage"
            className="w-full px-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
          />
        </label>

        <label className="flex flex-col gap-1">
          <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
            Tax / VAT %
          </span>
          <input
            type="text"
            inputMode="decimal"
            value={taxInput}
            onChange={(e) => setTaxInput(e.target.value.replace(/[^0-9.]/g, ''))}
            data-testid="bill-tax-input"
            aria-label="Tax or VAT percentage"
            className="w-full px-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
          />
        </label>
      </div>

      <div className="flex flex-col gap-1.5">
        <span className="text-[11px] font-semibold tracking-wider text-slate-500 dark:text-slate-400 uppercase">
          Discount Presets
        </span>
        <div className="grid grid-cols-4 gap-1.5">
          {DISCOUNT_PRESETS.map((preset) => {
            const active = discountInput.trim() === preset;
            return (
              <button
                key={preset}
                type="button"
                data-testid={`discount-preset-${preset}`}
                onClick={() => setDiscountInput(preset)}
                className={`py-2 rounded-xl border font-tnum text-xs font-bold transition-colors cursor-pointer ${
                  active
                    ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
                    : 'bg-white dark:bg-[#141923] text-slate-600 dark:text-slate-300 border-[#DCE3EC] dark:border-[#232D3F]'
                }`}
              >
                {preset}%
              </button>
            );
          })}
        </div>
      </div>

      <div className="flex flex-col gap-1.5">
        <span className="text-[11px] font-semibold tracking-wider text-slate-500 dark:text-slate-400 uppercase">
          Tax / VAT Presets
        </span>
        <div className="grid grid-cols-4 gap-1.5">
          {TAX_PRESETS.map((preset) => {
            const active = taxInput.trim() === preset;
            return (
              <button
                key={preset}
                type="button"
                data-testid={`tax-preset-${preset}`}
                onClick={() => setTaxInput(preset)}
                className={`py-2 rounded-xl border font-tnum text-xs font-bold transition-colors cursor-pointer ${
                  active
                    ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
                    : 'bg-white dark:bg-[#141923] text-slate-600 dark:text-slate-300 border-[#DCE3EC] dark:border-[#232D3F]'
                }`}
              >
                {preset}%
              </button>
            );
          })}
        </div>
      </div>

      <label className="flex flex-col gap-1">
        <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
          Split Between (People)
        </span>
        <input
          type="text"
          inputMode="numeric"
          value={splitInput}
          onChange={(e) => setSplitInput(e.target.value.replace(/[^0-9]/g, ''))}
          data-testid="bill-split-input"
          aria-label="Split between number of people"
          className="w-full px-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
        />
      </label>
    </div>
  );

  const billBreakdownPanel = (
    <div
      data-testid="bill-breakdown-card"
      className="rounded-[20px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-4 sm:p-5 flex flex-col gap-3"
    >
      <div>
        <p className="text-[11px] font-semibold tracking-wider text-slate-500 dark:text-slate-400 uppercase">
          Final Total
        </p>
        <p
          data-testid="bill-final-total"
          className="font-tnum text-3xl sm:text-4xl font-bold text-[#007C91] dark:text-[#00E5FF] mt-0.5"
        >
          {breakdown.formattedFinalTotal}
        </p>
      </div>

      <div className="h-px bg-[#DCE3EC] dark:bg-[#232D3F]" />

      <div className="flex flex-col gap-2.5">
        <div className="flex items-center justify-between text-sm">
          <span className="text-slate-600 dark:text-slate-300">Original Price</span>
          <span
            data-testid="bill-original-price"
            className="font-tnum font-semibold text-[#0F172A] dark:text-[#F1F5F9]"
          >
            {breakdown.formattedOriginalPrice}
          </span>
        </div>

        <div className="flex items-center justify-between text-sm">
          <span className="text-slate-600 dark:text-slate-300">Discount Saved</span>
          <span
            data-testid="bill-discount-saved"
            className="font-tnum font-semibold text-[#007C91] dark:text-[#00E5FF]"
          >
            -{breakdown.formattedDiscountSaved}
          </span>
        </div>

        <div className="flex items-center justify-between text-sm">
          <span className="text-slate-600 dark:text-slate-300">Tax Added</span>
          <span
            data-testid="bill-tax-added"
            className="font-tnum font-semibold text-slate-700 dark:text-slate-200"
          >
            +{breakdown.formattedTaxAdded}
          </span>
        </div>
      </div>

      <div className="rounded-2xl bg-white dark:bg-[#141923] border border-[#007C91]/40 dark:border-[#00E5FF]/40 px-3.5 py-3 flex items-center justify-between">
        <div>
          <p className="text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
            Per-Person Share
          </p>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            {breakdown.splitCount === 1 ? '1 person' : `${breakdown.splitCount} people`}
          </p>
        </div>
        <p
          data-testid="bill-per-person"
          className="font-tnum text-xl font-bold text-[#007C91] dark:text-[#00E5FF]"
        >
          {breakdown.formattedPerPersonShare}
        </p>
      </div>
    </div>
  );

  const scratchpadSummaryPanel = (
    <div className="flex flex-col gap-2.5">
      <div
        data-testid="scratchpad-summary-card"
        className="rounded-[20px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-4 flex flex-col gap-3"
      >
        <div className="flex items-center justify-between">
          <p className="text-[11px] font-semibold tracking-wider text-slate-500 dark:text-slate-400 uppercase">
            Grand Total
          </p>
          <span
            data-testid="scratchpad-item-count"
            className="px-2.5 py-1 rounded-lg bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-xs font-semibold text-slate-600 dark:text-slate-300"
          >
            {expenseSummary.itemCount === 1
              ? '1 item'
              : `${expenseSummary.itemCount} items`}
          </span>
        </div>

        <p
          data-testid="scratchpad-grand-total"
          className="font-tnum text-3xl sm:text-4xl font-bold text-[#007C91] dark:text-[#00E5FF]"
        >
          {expenseSummary.formattedGrandTotal}
        </p>

        <button
          type="button"
          onClick={handleCopySummary}
          data-testid="copy-expense-summary-btn"
          className="w-full flex items-center justify-center gap-1.5 py-2.5 px-3 rounded-xl bg-white dark:bg-[#141923] border border-[#007C91]/60 dark:border-[#00E5FF]/60 text-[#007C91] dark:text-[#00E5FF] text-xs sm:text-sm font-semibold hover:opacity-90 transition-opacity cursor-pointer"
        >
          {copiedSummary ? (
            <>
              <Check className="w-4 h-4" />
              <span>Copied Summary</span>
            </>
          ) : (
            <>
              <Copy className="w-4 h-4" />
              <span>Copy Summary</span>
            </>
          )}
        </button>
      </div>

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={handleAddExpense}
          data-testid="add-expense-btn"
          className="flex-1 flex items-center justify-center gap-1.5 py-2.5 px-4 rounded-xl bg-[#E6F4F8] dark:bg-[#16222E] border border-[#007C91] dark:border-[#00E5FF] text-[#007C91] dark:text-[#00E5FF] text-sm font-semibold hover:opacity-90 transition-opacity cursor-pointer"
        >
          <Plus className="w-4 h-4" />
          <span>Add Item</span>
        </button>

        {expenses.length > 0 && (
          <button
            type="button"
            onClick={() => setExpenses([])}
            data-testid="clear-expenses-btn"
            className="py-2.5 px-4 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-[#E11D48] dark:text-[#FB7185] text-sm font-medium cursor-pointer"
          >
            Clear
          </button>
        )}
      </div>
    </div>
  );

  const scratchpadListPanel = (
    <div className="flex flex-col gap-2.5 overflow-y-auto precision-scroll pr-0.5 pb-2">
      <AnimatePresence initial={false}>
        {expenses.length === 0 ? (
          <motion.div
            key="empty-expenses"
            initial={{ opacity: 0, y: 6 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -6 }}
            transition={{ duration: 0.18 }}
            className="rounded-2xl bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-6 text-center text-sm text-slate-500 dark:text-slate-400"
          >
            No expense items yet. Tap &ldquo;Add Item&rdquo; to start tracking.
          </motion.div>
        ) : (
          expenses.map((item) => (
            <motion.div
              key={item.id}
              layout
              initial={{ opacity: 0, y: -8, scale: 0.98 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: -8, scale: 0.96 }}
              transition={{ duration: 0.18, ease: 'easeOut' }}
              data-testid="expense-row"
              className="rounded-2xl bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-3 flex items-center gap-2"
            >
              <input
                type="text"
                value={item.label}
                onChange={(e) =>
                  handleUpdateExpense(item.id, { label: e.target.value })
                }
                placeholder="Item label"
                aria-label="Expense item label"
                className="flex-1 min-w-0 px-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
              />
              <input
                type="text"
                inputMode="decimal"
                value={item.amount}
                onChange={(e) =>
                  handleUpdateExpense(item.id, { amount: e.target.value })
                }
                placeholder="Amount"
                aria-label="Expense item amount"
                className="w-28 sm:w-32 px-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
              />
              <button
                type="button"
                onClick={() => handleDeleteExpense(item.id)}
                aria-label={`Delete ${item.label || 'expense item'}`}
                className="p-2 rounded-xl text-[#E11D48] dark:text-[#FB7185] hover:bg-rose-500/10 transition-colors cursor-pointer"
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </motion.div>
          ))
        )}
      </AnimatePresence>
    </div>
  );

  return (
    <div
      data-testid="everyday-money-view"
      className="flex-1 min-h-0 flex flex-col gap-2.5 px-3 sm:px-4 pb-3 pt-1 overflow-hidden"
    >
      {/* Top Tab Switcher */}
      <div className="rounded-2xl bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-1 grid grid-cols-2 gap-1.5 shrink-0">
        <button
          type="button"
          data-testid="money-tab-bill"
          onClick={() => onTabChange('bill')}
          className={`flex items-center justify-center gap-1.5 py-2.5 px-2 sm:px-3 rounded-xl text-xs sm:text-sm font-semibold border cursor-pointer ${
            activeTab === 'bill'
              ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
              : 'border-transparent text-slate-600 dark:text-slate-300'
          }`}
        >
          <Tag className="w-4 h-4 shrink-0" />
          <span className="truncate">Bill, Discount &amp; Tax</span>
        </button>
        <button
          type="button"
          data-testid="money-tab-scratchpad"
          onClick={() => onTabChange('scratchpad')}
          className={`flex items-center justify-center gap-1.5 py-2.5 px-2 sm:px-3 rounded-xl text-xs sm:text-sm font-semibold border cursor-pointer ${
            activeTab === 'scratchpad'
              ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
              : 'border-transparent text-slate-600 dark:text-slate-300'
          }`}
        >
          <Receipt className="w-4 h-4 shrink-0" />
          <span className="truncate">Expense Scratchpad</span>
        </button>
      </div>

      <AnimatePresence mode="wait" initial={false}>
        <motion.div
          key={activeTab}
          initial={{ opacity: 0, x: 8 }}
          animate={{ opacity: 1, x: 0 }}
          exit={{ opacity: 0, x: -8 }}
          transition={{ duration: 0.18, ease: 'easeOut' }}
          className="flex-1 min-h-0 flex flex-col overflow-hidden"
        >
          {isSplitPane ? (
            <div className="flex-1 min-h-0 grid grid-cols-[44%_1fr] gap-3.5 overflow-hidden">
              <div className="min-h-0 overflow-y-auto precision-scroll">
                {activeTab === 'bill' ? billInputPanel : scratchpadSummaryPanel}
              </div>
              <div className="min-h-0 flex flex-col overflow-hidden">
                {activeTab === 'bill' ? (
                  <div className="overflow-y-auto precision-scroll">{billBreakdownPanel}</div>
                ) : (
                  scratchpadListPanel
                )}
              </div>
            </div>
          ) : activeTab === 'bill' ? (
            <div className="flex-1 min-h-0 flex flex-col gap-2.5 overflow-y-auto precision-scroll pb-2">
              {billInputPanel}
              {billBreakdownPanel}
            </div>
          ) : (
            <div className="flex-1 min-h-0 flex flex-col gap-2.5 overflow-hidden">
              <div className="shrink-0">{scratchpadSummaryPanel}</div>
              <div className="flex-1 min-h-0 flex flex-col overflow-hidden">
                {scratchpadListPanel}
              </div>
            </div>
          )}
        </motion.div>
      </AnimatePresence>
    </div>
  );
};
