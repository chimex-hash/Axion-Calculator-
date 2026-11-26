import test from 'node:test';
import assert from 'node:assert/strict';
import { convertUnit } from './unitConverter';
import { convertCurrency, DEFAULT_USD_RATES } from './currencyConverter';

test('converts SI and binary digital storage accurately', () => {
  assert.equal(convertUnit('1024', 'storage', 'mib', 'gib'), '1');
  assert.equal(convertUnit('1', 'storage', 'gb', 'mb'), '1000');
  assert.equal(convertUnit('1', 'storage', 'b', 'bit'), '8');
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

test('converts currency via cross-rate and custom rate override', () => {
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
