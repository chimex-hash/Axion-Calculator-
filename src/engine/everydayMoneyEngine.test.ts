import test from 'node:test';
import assert from 'node:assert/strict';
import {
  calculateBill,
  formatExpenseSummary,
  summarizeExpenses,
  type ExpenseItem,
} from './everydayMoneyEngine';

test('calculates bill discount, tax, and split with comma formatting', () => {
  const res = calculateBill('10,000', '15', '7.5', '4');
  assert.equal(res.formattedOriginalPrice, '10,000.00');
  assert.equal(res.formattedDiscountSaved, '1,500.00');
  assert.equal(res.formattedTaxAdded, '637.50');
  assert.equal(res.formattedFinalTotal, '9,137.50');
  assert.equal(res.formattedPerPersonShare, '2,284.38');
  assert.equal(res.splitCount, 4);
});

test('summarizes expense scratchpad and formats clipboard text', () => {
  const items: ExpenseItem[] = [
    { id: '1', label: 'Transport', amount: '1500' },
    { id: '2', label: 'Books', amount: '4500' },
    { id: '3', label: 'Snacks', amount: '250.5' },
  ];
  const summary = summarizeExpenses(items);
  assert.equal(summary.itemCount, 3);
  assert.equal(summary.formattedGrandTotal, '6,250.50');

  const clipboard = formatExpenseSummary(items);
  assert.ok(clipboard.includes('- Transport: 1,500'));
  assert.ok(clipboard.includes('- Books: 4,500'));
  assert.ok(clipboard.includes('- Snacks: 250.50'));
  assert.ok(clipboard.includes('Grand Total (3 items): 6,250.50'));
});
