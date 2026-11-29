import test from 'node:test';
import assert from 'node:assert/strict';
import {
  calculateGpa,
  solveQuadratic,
  solveStatistics,
  type CourseEntry,
} from './studentHubEngine';

test('calculates 5.0 and 4.0 CGPA to 2 decimal places accurately', () => {
  const courses: CourseEntry[] = [
    { id: '1', code: 'MTH 101', units: '3', grade: 'A' },
    { id: '2', code: 'PHY 101', units: '3', grade: 'B' },
    { id: '3', code: 'CHM 101', units: '2', grade: 'E' },
  ];
  const five = calculateGpa(courses, '5.0');
  assert.equal(five.formattedUnits, '8');
  assert.equal(five.formattedQualityPoints, '29');
  assert.equal(five.formattedGpa, '3.63');

  const four = calculateGpa(courses, '4.0');
  assert.equal(four.formattedUnits, '8');
  assert.equal(four.formattedQualityPoints, '21');
  assert.equal(four.formattedGpa, '2.63');
});

test('solves quadratic equations for distinct real, repeated, complex, and linear cases', () => {
  const real = solveQuadratic('1', '-5', '6');
  assert.equal(real.isValid, true);
  assert.equal(real.discriminantLabel, 'Δ = 1');
  assert.equal(real.rootsHeadline, 'x₁ = 3,  x₂ = 2');
  assert.ok(real.steps.length >= 4);

  const repeated = solveQuadratic('1', '-4', '4');
  assert.equal(repeated.isValid, true);
  assert.equal(repeated.discriminantLabel, 'Δ = 0');
  assert.equal(repeated.rootsHeadline, 'x = 2');

  const complex = solveQuadratic('1', '2', '5');
  assert.equal(complex.isValid, true);
  assert.equal(complex.discriminantLabel, 'Δ = -16');
  assert.equal(complex.rootsHeadline, 'x₁ = -1 + 2i,  x₂ = -1 - 2i');

  const linear = solveQuadratic('0', '2', '-10');
  assert.equal(linear.isValid, true);
  assert.equal(linear.rootsHeadline, 'x = 5');
});

test('computes statistics count, sum, mean, median, and standard deviation with steps', () => {
  const res = solveStatistics('10, 12, 23, 23, 16, 23, 21, 16');
  assert.equal(res.isValid, true);
  assert.equal(res.count, 8);
  assert.equal(res.sum, '144');
  assert.equal(res.mean, '18');
  assert.equal(res.median, '18.5');
  assert.equal(res.populationStdDev, '4.898979');
  assert.ok(res.steps.length >= 6);

  const bad = solveStatistics('10, abc, 20');
  assert.equal(bad.isValid, false);
});
