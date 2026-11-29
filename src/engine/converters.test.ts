import test from 'node:test';
import assert from 'node:assert/strict';
import { convertAllUnits, convertUnit } from './unitConverter';
import { CURRENCIES, convertCurrency, DEFAULT_USD_RATES } from './currencyConverter';

test('converts SI and binary digital storage accurately', () => {
  assert.equal(convertUnit('1024', 'storage', 'mib', 'gib'), '1');
  assert.equal(convertUnit('1', 'storage', 'gb', 'mb'), '1000');
  assert.equal(convertUnit('1', 'storage', 'b', 'bit'), '8');
});

test('converts all units in a category simultaneously with comma formatting', () => {
  const rows = convertAllUnits('1', 'storage', 'gb');
  const byId = Object.fromEntries(rows.map((r) => [r.unit.id, r]));
  assert.equal(byId.mb?.formattedValue, '1,000');
  assert.equal(byId.kb?.formattedValue, '1,000,000');
  assert.equal(byId.b?.formattedValue, '1,000,000,000');
  assert.equal(byId.bit?.formattedValue, '8,000,000,000');
  assert.ok(byId.mib?.formattedValue.startsWith('953.67'));
  assert.equal(byId.gb?.isBaseUnit, true);
});

test('converts temperature scales accurately', () => {
  assert.equal(convertUnit('100', 'temperature', 'c', 'f'), '212');
  assert.equal(convertUnit('32', 'temperature', 'f', 'c'), '0');
  assert.equal(convertUnit('0', 'temperature', 'c', 'k'), '273.15');
});

test('converts length, mass, speed, and energy', () => {
  assert.equal(convertUnit('1', 'length', 'km', 'm'), '1000');
  assert.equal(convertUnit('1', 'length', 'in', 'cm'), '2.54');
  assert.equal(convertUnit('1', 'mass', 'kg', 'g'), '1000');
  assert.equal(convertUnit('36', 'speed', 'kmh', 'ms'), '10');
  assert.equal(convertUnit('1', 'energy', 'kwh', 'kj'), '3600');
});

test('includes required currencies and converts currency via cross-rate and custom rate override', () => {
  const codes = new Set(CURRENCIES.map((c) => c.code));
  for (const req of ['NGN', 'USD', 'GBP', 'EUR', 'CAD', 'GHS', 'KES', 'ZAR', 'JPY', 'CNY']) {
    assert.ok(codes.has(req), `Missing required currency ${req}`);
  }

  const res = convertCurrency('10', 'USD', 'NGN', DEFAULT_USD_RATES);
  assert.equal(res.formattedResult, '16205');
  assert.equal(res.effectiveRate, '1620.5');

  const custom = convertCurrency('10', 'USD', 'NGN', DEFAULT_USD_RATES, {
    enabled: true,
    rateStr: '1750',
  });
  assert.equal(custom.formattedResult, '17500');
  assert.equal(custom.effectiveRate, '1750');
});
