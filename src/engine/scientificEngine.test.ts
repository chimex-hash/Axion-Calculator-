import test from 'node:test';
import assert from 'node:assert/strict';
import {
  evaluateExpression,
  evaluateLivePreview,
  applyReciprocalToExpression,
  backspaceExpression,
  formatNumberForDisplay,
  formatExpressionForDisplay,
  formatExpressionWithMapping,
  insertAtCursor,
  backspaceAtCursor,
  moveCursorLeft,
  moveCursorRight,
  resolveTransferableNumericResult,
  sanitizeNumericForTargetInput,
} from './scientificEngine';

test('prevents floating-point artifacts on 0.1 + 0.2', () => {
  const res = evaluateExpression('0.1+0.2', 'DEG', '0');
  assert.equal(res.ok, true);
  if (res.ok) {
    assert.equal(res.formatted, '0.3');
  }
});

test('supports implicit multiplication and auto-closing open parentheses', () => {
  const res1 = evaluateExpression('2(3+4)', 'DEG', '0');
  assert.equal(res1.ok, true);
  if (res1.ok) assert.equal(res1.formatted, '14');

  const res2 = evaluateExpression('3sin(30', 'DEG', '0');
  assert.equal(res2.ok, true);
  if (res2.ok) assert.equal(res2.formatted, '1.5');

  const res3 = evaluateExpression('2π', 'RAD', '0');
  assert.equal(res3.ok, true);
  if (res3.ok) assert.ok(res3.formatted.startsWith('6.283185307179'));
});

test('handles DEG vs RAD trigonometry and exact angles', () => {
  const sin30Deg = evaluateExpression('sin(30)', 'DEG', '0');
  assert.equal(sin30Deg.ok, true);
  if (sin30Deg.ok) assert.equal(sin30Deg.formatted, '0.5');

  const cos90Deg = evaluateExpression('cos(90)', 'DEG', '0');
  assert.equal(cos90Deg.ok, true);
  if (cos90Deg.ok) assert.equal(cos90Deg.formatted, '0');

  const tan90Deg = evaluateExpression('tan(90)', 'DEG', '0');
  assert.equal(tan90Deg.ok, false);

  const sinPiRad = evaluateExpression('sin(π)', 'RAD', '0');
  assert.equal(sinPiRad.ok, true);
  if (sinPiRad.ok) assert.equal(sinPiRad.formatted, '0');

  const asinHalf = evaluateExpression('asin(0.5)', 'DEG', '0');
  assert.equal(asinHalf.ok, true);
  if (asinHalf.ok) assert.equal(asinHalf.formatted, '30');
});

test('handles factorials, nPr, nCr, roots, logs, and ANS', () => {
  const fact = evaluateExpression('5!', 'DEG', '0');
  assert.equal(fact.ok, true);
  if (fact.ok) assert.equal(fact.formatted, '120');

  const npr = evaluateExpression('5nPr2', 'DEG', '0');
  assert.equal(npr.ok, true);
  if (npr.ok) assert.equal(npr.formatted, '20');

  const ncr = evaluateExpression('5nCr2', 'DEG', '0');
  assert.equal(ncr.ok, true);
  if (ncr.ok) assert.equal(ncr.formatted, '10');

  const nthRoot = evaluateExpression('3ⁿ√27', 'DEG', '0');
  assert.equal(nthRoot.ok, true);
  if (nthRoot.ok) assert.equal(nthRoot.formatted, '3');

  const logs = evaluateExpression('log(100)+ln(e^2)', 'DEG', '0');
  assert.equal(logs.ok, true);
  if (logs.ok) assert.equal(logs.formatted, '4');

  const ansTest = evaluateExpression('2ANS+5', 'DEG', '12.5');
  assert.equal(ansTest.ok, true);
  if (ansTest.ok) assert.equal(ansTest.formatted, '30');
});

test('returns clear domain and division-by-zero errors', () => {
  const divZero = evaluateExpression('5÷0', 'DEG', '0');
  assert.equal(divZero.ok, false);
  if (!divZero.ok) assert.match(divZero.error, /Division by zero/i);

  const logNeg = evaluateExpression('log(-5)', 'DEG', '0');
  assert.equal(logNeg.ok, false);
  if (!logNeg.ok) assert.match(logNeg.error, /Domain error/i);

  const sqrtNeg = evaluateExpression('√(-4)', 'DEG', '0');
  assert.equal(sqrtNeg.ok, false);
  if (!sqrtNeg.ok) assert.match(sqrtNeg.error, /Domain error/i);
});

test('live preview, reciprocal helper, and smart backspace behave cleanly', () => {
  assert.equal(evaluateLivePreview('42', 'DEG', '0'), null);
  assert.equal(evaluateLivePreview('42+8', 'DEG', '0'), '50');
  assert.equal(applyReciprocalToExpression('4'), '1÷(4)');
  assert.equal(backspaceExpression('2sin('), '2');
  assert.equal(backspaceExpression('2ANS'), '2');
});

test('formats thousand separators on integer parts without touching decimals or scientific exponents', () => {
  assert.equal(formatNumberForDisplay('1250000.75'), '1,250,000.75');
  assert.equal(formatNumberForDisplay('1250000.123456'), '1,250,000.123456');
  assert.equal(formatNumberForDisplay('1.25E12'), '1.25E12');
  assert.equal(formatNumberForDisplay('12500e-1000'), '12,500e-1000');
  assert.equal(formatNumberForDisplay('12500.'), '12,500.');
  assert.equal(formatExpressionForDisplay('15000+2500'), '15,000 + 2,500');
  assert.equal(
    formatExpressionForDisplay('-1250000+3sin(15000)'),
    '-1,250,000 + 3sin(15,000)'
  );
  assert.equal(formatExpressionForDisplay('1.25E12+5000'), '1.25E12 + 5,000');
});

test('cursor mapping, mid-expression insertion, backspace, and atomic token navigation stay accurate with commas', () => {
  const mapped = formatExpressionWithMapping('15000+2500');
  assert.equal(mapped.formatted, '15,000 + 2,500');
  assert.equal(mapped.rawToDisplay[2], 2); // 15|,000
  assert.equal(mapped.rawToDisplay[6], 9); // 15,000 + |2,500
  assert.equal(mapped.displayToRaw[2], 2);
  assert.equal(mapped.displayToRaw[3], 2);
  assert.equal(mapped.displayToRaw[8], 6);

  const inserted = insertAtCursor('15000+2500', 2, '9', false, false);
  assert.equal(inserted.expression, '159000+2500');
  assert.equal(inserted.cursorPosition, 3);
  assert.equal(formatExpressionForDisplay(inserted.expression), '159,000 + 2,500');

  const deleted = backspaceAtCursor('15000+2500', 2);
  assert.equal(deleted.expression, '1000+2500');
  assert.equal(deleted.cursorPosition, 1);

  assert.equal(moveCursorLeft('2sin(30)', 5), 1);
  assert.equal(moveCursorRight('2sin(30)', 1), 5);
  const fnDeleted = backspaceAtCursor('2sin(30)', 5);
  assert.equal(fnDeleted.expression, '230)');
  assert.equal(fnDeleted.cursorPosition, 1);
});

test('replaces consecutive operators cleanly instead of stacking them', () => {
  assert.deepEqual(insertAtCursor('5×', 2, '×', false, true), {
    expression: '5×',
    cursorPosition: 2,
  });
  assert.deepEqual(insertAtCursor('5×', 2, '+', false, true), {
    expression: '5+',
    cursorPosition: 2,
  });
  assert.deepEqual(insertAtCursor('5+', 2, '÷', false, true), {
    expression: '5÷',
    cursorPosition: 2,
  });
  assert.deepEqual(insertAtCursor('5÷', 2, '-', false, true), {
    expression: '5-',
    cursorPosition: 2,
  });
  assert.deepEqual(insertAtCursor('5+3', 1, '×', false, true), {
    expression: '5×3',
    cursorPosition: 2,
  });
  assert.deepEqual(insertAtCursor('', 0, '×', false, true), {
    expression: '',
    cursorPosition: 0,
  });
  assert.deepEqual(insertAtCursor('', 0, '-', false, true), {
    expression: '-',
    cursorPosition: 1,
  });
  assert.deepEqual(insertAtCursor('-', 1, '×', false, true), {
    expression: '-',
    cursorPosition: 1,
  });
});

test('resolves valid transferable numeric results and sanitizes for target inputs', () => {
  assert.equal(resolveTransferableNumericResult('1500+250', '1750', null, false), '1750');
  assert.equal(resolveTransferableNumericResult('1750', null, null, true), '1750');
  assert.equal(resolveTransferableNumericResult('2500', null, null, false), '2500');
  assert.equal(resolveTransferableNumericResult('15+', null, null, false), null);
  assert.equal(resolveTransferableNumericResult('5÷0', null, 'Division by zero', false), null);
  assert.equal(sanitizeNumericForTargetInput('-1250.50', false), '1250.5');
  assert.equal(sanitizeNumericForTargetInput('-40', true), '-40');
  assert.equal(sanitizeNumericForTargetInput('1.5E6', false), '1500000');
});
