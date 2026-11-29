import Decimal from 'decimal.js';

Decimal.set({
  precision: 40,
  rounding: Decimal.ROUND_HALF_UP,
  toExpNeg: -12,
  toExpPos: 15,
});

export type AngleMode = 'DEG' | 'RAD';

export interface EvalSuccess {
  ok: true;
  value: Decimal;
  formatted: string;
}

export interface EvalError {
  ok: false;
  error: string;
}

export type EvalResult = EvalSuccess | EvalError;

const PI_DEC = new Decimal(
  '3.14159265358979323846264338327950288419716939937510'
);
const E_DEC = new Decimal(
  '2.71828182845904523536028747135266249775724709369996'
);

type TokenType =
  | 'NUMBER'
  | 'CONST'
  | 'FUNC'
  | 'OP'
  | 'POSTFIX'
  | 'LPAREN'
  | 'RPAREN'
  | 'COMMA';

interface Token {
  type: TokenType;
  value: string;
}

const FUNCTIONS = new Set([
  'sin',
  'cos',
  'tan',
  'asin',
  'acos',
  'atan',
  'log',
  'ln',
  'sqrt',
  'abs',
  'root',
]);

const BINARY_OPS = new Set(['+', '-', '×', '÷', '^', 'ⁿ√', 'nPr', 'nCr']);

function isValueEndingToken(token: Token | undefined): boolean {
  if (!token) return false;
  return (
    token.type === 'NUMBER' ||
    token.type === 'CONST' ||
    token.type === 'RPAREN' ||
    token.type === 'POSTFIX'
  );
}

function isValueStartingToken(token: Token): boolean {
  return (
    token.type === 'NUMBER' ||
    token.type === 'CONST' ||
    token.type === 'FUNC' ||
    token.type === 'LPAREN'
  );
}

export function tokenize(rawInput: string): Token[] {
  const input = rawInput.replace(/\s+/g, '');
  if (!input) return [];

  const rawTokens: Token[] = [];
  let i = 0;

  while (i < input.length) {
    const ch = input[i];

    // Number (integer, decimal, or scientific notation e.g. 1.2e-5 or 1E+4)
    if (
      (ch >= '0' && ch <= '9') ||
      (ch === '.' && i + 1 < input.length && input[i + 1] >= '0' && input[i + 1] <= '9')
    ) {
      let numStr = '';
      let hasDot = false;
      while (i < input.length) {
        const c = input[i];
        if (c >= '0' && c <= '9') {
          numStr += c;
          i++;
        } else if (c === '.' && !hasDot) {
          hasDot = true;
          numStr += c;
          i++;
        } else if (
          (c === 'e' || c === 'E') &&
          i + 1 < input.length &&
          (input[i + 1] === '+' ||
            input[i + 1] === '-' ||
            (input[i + 1] >= '0' && input[i + 1] <= '9'))
        ) {
          numStr += 'e';
          i++;
          if (input[i] === '+' || input[i] === '-') {
            numStr += input[i];
            i++;
          }
          if (i >= input.length || input[i] < '0' || input[i] > '9') {
            throw new Error('Syntax error: invalid exponent');
          }
          while (i < input.length && input[i] >= '0' && input[i] <= '9') {
            numStr += input[i];
            i++;
          }
          break;
        } else {
          break;
        }
      }
      rawTokens.push({ type: 'NUMBER', value: numStr });
      continue;
    }

    // Unicode symbols and aliases
    if (ch === 'π') {
      rawTokens.push({ type: 'CONST', value: 'π' });
      i++;
      continue;
    }

    if (ch === '√') {
      rawTokens.push({ type: 'FUNC', value: 'sqrt' });
      i++;
      continue;
    }

    if (input.startsWith('ⁿ√', i)) {
      rawTokens.push({ type: 'OP', value: 'ⁿ√' });
      i += 2;
      continue;
    }

    if (ch === '×' || ch === '*') {
      rawTokens.push({ type: 'OP', value: '×' });
      i++;
      continue;
    }

    if (ch === '÷' || ch === '/') {
      rawTokens.push({ type: 'OP', value: '÷' });
      i++;
      continue;
    }

    if (ch === '+' || ch === '^') {
      rawTokens.push({ type: 'OP', value: ch });
      i++;
      continue;
    }

    if (ch === '-' || ch === '−') {
      rawTokens.push({ type: 'OP', value: '-' });
      i++;
      continue;
    }

    if (ch === '!' || ch === '%') {
      rawTokens.push({ type: 'POSTFIX', value: ch });
      i++;
      continue;
    }

    if (ch === '(') {
      rawTokens.push({ type: 'LPAREN', value: '(' });
      i++;
      continue;
    }

    if (ch === ')') {
      rawTokens.push({ type: 'RPAREN', value: ')' });
      i++;
      continue;
    }

    if (ch === ',') {
      rawTokens.push({ type: 'COMMA', value: ',' });
      i++;
      continue;
    }

    // Alphabetic identifiers (functions, ANS, nPr, nCr, pi, e)
    if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')) {
      let ident = '';
      while (
        i < input.length &&
        ((input[i] >= 'a' && input[i] <= 'z') ||
          (input[i] >= 'A' && input[i] <= 'Z'))
      ) {
        ident += input[i];
        i++;
      }

      if (ident === 'ANS' || ident === 'ans') {
        rawTokens.push({ type: 'CONST', value: 'ANS' });
      } else if (ident === 'pi') {
        rawTokens.push({ type: 'CONST', value: 'π' });
      } else if (ident === 'e') {
        rawTokens.push({ type: 'CONST', value: 'e' });
      } else if (ident === 'nPr' || ident === 'P') {
        rawTokens.push({ type: 'OP', value: 'nPr' });
      } else if (ident === 'nCr' || ident === 'C') {
        rawTokens.push({ type: 'OP', value: 'nCr' });
      } else if (ident === 'yroot') {
        rawTokens.push({ type: 'OP', value: 'ⁿ√' });
      } else if (FUNCTIONS.has(ident)) {
        rawTokens.push({ type: 'FUNC', value: ident });
      } else {
        throw new Error(`Syntax error: unknown symbol "${ident}"`);
      }
      continue;
    }

    throw new Error(`Syntax error: unexpected character "${ch}"`);
  }

  // Insert implicit multiplication tokens
  const tokens: Token[] = [];
  for (let idx = 0; idx < rawTokens.length; idx++) {
    const curr = rawTokens[idx];
    const prev = tokens[tokens.length - 1];
    if (isValueEndingToken(prev) && isValueStartingToken(curr)) {
      tokens.push({ type: 'OP', value: '×' });
    }
    tokens.push(curr);
  }

  return tokens;
}

export function autoCloseParentheses(tokens: Token[]): Token[] {
  let balance = 0;
  for (const t of tokens) {
    if (t.type === 'LPAREN') balance++;
    else if (t.type === 'RPAREN') {
      balance--;
      if (balance < 0) {
        throw new Error('Syntax error: unmatched ")"');
      }
    }
  }
  if (balance === 0) return tokens;
  const closed = [...tokens];
  for (let i = 0; i < balance; i++) {
    closed.push({ type: 'RPAREN', value: ')' });
  }
  return closed;
}

function factorialDecimal(n: Decimal): Decimal {
  if (!n.isFinite() || n.isNegative() || !n.isInteger()) {
    throw new Error('Domain error: factorial requires a non-negative integer');
  }
  const intVal = n.toNumber();
  if (intVal > 170) {
    throw new Error('Overflow error: factorial exceeds limit (170!)');
  }
  let res = new Decimal(1);
  for (let k = 2; k <= intVal; k++) {
    res = res.times(k);
  }
  return res;
}

function permutationDecimal(n: Decimal, r: Decimal): Decimal {
  if (!n.isInteger() || !r.isInteger() || n.isNegative() || r.isNegative()) {
    throw new Error('Domain error: nPr requires non-negative integers');
  }
  if (r.gt(n)) {
    throw new Error('Domain error: r cannot exceed n in nPr');
  }
  const nNum = n.toNumber();
  const rNum = r.toNumber();
  if (nNum > 170) {
    throw new Error('Overflow error: nPr input too large');
  }
  let res = new Decimal(1);
  for (let k = nNum; k > nNum - rNum; k--) {
    res = res.times(k);
  }
  return res;
}

function combinationDecimal(n: Decimal, r: Decimal): Decimal {
  if (!n.isInteger() || !r.isInteger() || n.isNegative() || r.isNegative()) {
    throw new Error('Domain error: nCr requires non-negative integers');
  }
  if (r.gt(n)) {
    throw new Error('Domain error: r cannot exceed n in nCr');
  }
  const nNum = n.toNumber();
  const rNum = Math.min(r.toNumber(), nNum - r.toNumber());
  if (nNum > 500) {
    throw new Error('Overflow error: nCr input too large');
  }
  let res = new Decimal(1);
  for (let k = 1; k <= rNum; k++) {
    res = res.times(nNum - rNum + k).div(k);
  }
  return res;
}

function computeTrig(
  fn: 'sin' | 'cos' | 'tan',
  x: Decimal,
  angleMode: AngleMode
): Decimal {
  if (angleMode === 'DEG') {
    const mod360 = x.mod(360);
    const deg = mod360.isNegative() ? mod360.plus(360) : mod360;

    if (fn === 'sin') {
      if (deg.eq(0) || deg.eq(180)) return new Decimal(0);
      if (deg.eq(30) || deg.eq(150)) return new Decimal('0.5');
      if (deg.eq(210) || deg.eq(330)) return new Decimal('-0.5');
      if (deg.eq(90)) return new Decimal(1);
      if (deg.eq(270)) return new Decimal(-1);
    } else if (fn === 'cos') {
      if (deg.eq(90) || deg.eq(270)) return new Decimal(0);
      if (deg.eq(60) || deg.eq(300)) return new Decimal('0.5');
      if (deg.eq(120) || deg.eq(240)) return new Decimal('-0.5');
      if (deg.eq(0)) return new Decimal(1);
      if (deg.eq(180)) return new Decimal(-1);
    } else if (fn === 'tan') {
      if (deg.eq(90) || deg.eq(270)) {
        throw new Error('Domain error: tan is undefined at 90° / 270°');
      }
      if (deg.eq(0) || deg.eq(180)) return new Decimal(0);
      if (deg.eq(45) || deg.eq(225)) return new Decimal(1);
      if (deg.eq(135) || deg.eq(315)) return new Decimal(-1);
    }

    const rad = deg.times(PI_DEC).div(180);
    return Decimal[fn](rad);
  }

  // RAD mode
  if (fn === 'tan') {
    const cosVal = Decimal.cos(x);
    if (cosVal.abs().lt('1e-30')) {
      throw new Error('Domain error: tan is undefined at π/2 + kπ');
    }
  }
  return Decimal[fn](x);
}

function computeInverseTrig(
  fn: 'asin' | 'acos' | 'atan',
  x: Decimal,
  angleMode: AngleMode
): Decimal {
  if ((fn === 'asin' || fn === 'acos') && (x.lt(-1) || x.gt(1))) {
    throw new Error(`Domain error: ${fn} requires input between -1 and 1`);
  }
  const rad = Decimal[fn](x);
  if (angleMode === 'DEG') {
    return rad.times(180).div(PI_DEC);
  }
  return rad;
}

class Parser {
  private pos = 0;
  private readonly tokens: Token[];
  private readonly angleMode: AngleMode;
  private readonly ans: Decimal;

  constructor(tokens: Token[], angleMode: AngleMode, ans: Decimal) {
    this.tokens = tokens;
    this.angleMode = angleMode;
    this.ans = ans;
  }

  private peek(): Token | undefined {
    return this.tokens[this.pos];
  }

  private consume(): Token {
    const tok = this.tokens[this.pos];
    this.pos++;
    return tok;
  }

  parse(): Decimal {
    if (this.tokens.length === 0) {
      throw new Error('Empty expression');
    }
    const result = this.parseAddSub();
    if (this.pos < this.tokens.length) {
      throw new Error(`Syntax error near "${this.tokens[this.pos].value}"`);
    }
    return result;
  }

  // + and -
  private parseAddSub(): Decimal {
    let left = this.parseMulDiv();
    while (
      this.peek()?.type === 'OP' &&
      (this.peek()!.value === '+' || this.peek()!.value === '-')
    ) {
      const op = this.consume().value;
      const right = this.parseMulDiv();
      left = op === '+' ? left.plus(right) : left.minus(right);
    }
    return left;
  }

  // ×, ÷, nPr, nCr
  private parseMulDiv(): Decimal {
    let left = this.parseUnary();
    while (
      this.peek()?.type === 'OP' &&
      (this.peek()!.value === '×' ||
        this.peek()!.value === '÷' ||
        this.peek()!.value === 'nPr' ||
        this.peek()!.value === 'nCr')
    ) {
      const op = this.consume().value;
      const right = this.parseUnary();
      if (op === '×') {
        left = left.times(right);
      } else if (op === '÷') {
        if (right.isZero()) {
          throw new Error('Division by zero');
        }
        left = left.div(right);
      } else if (op === 'nPr') {
        left = permutationDecimal(left, right);
      } else if (op === 'nCr') {
        left = combinationDecimal(left, right);
      }
    }
    return left;
  }

  // Unary + / -
  private parseUnary(): Decimal {
    if (
      this.peek()?.type === 'OP' &&
      (this.peek()!.value === '+' || this.peek()!.value === '-')
    ) {
      const op = this.consume().value;
      const val = this.parseUnary();
      return op === '-' ? val.neg() : val;
    }
    return this.parsePower();
  }

  // ^ and ⁿ√ (right-associative)
  private parsePower(): Decimal {
    let base = this.parsePostfix();
    if (
      this.peek()?.type === 'OP' &&
      (this.peek()!.value === '^' || this.peek()!.value === 'ⁿ√')
    ) {
      const op = this.consume().value;
      const exp = this.parseUnary();
      if (op === '^') {
        if (base.isZero() && exp.isNegative()) {
          throw new Error('Division by zero in negative exponent');
        }
        if (base.isNegative() && !exp.isInteger()) {
          throw new Error('Domain error: fractional power of negative number');
        }
        const res = base.pow(exp);
        if (!res.isFinite()) {
          throw new Error('Overflow error');
        }
        return res;
      } else {
        // n ⁿ√ x -> x^(1/n)
        if (base.isZero()) {
          throw new Error('Domain error: root degree cannot be zero');
        }
        if (exp.isNegative()) {
          if (base.isInteger() && base.mod(2).abs().eq(1)) {
            return exp.neg().pow(new Decimal(1).div(base)).neg();
          }
          throw new Error('Domain error: even root of negative number');
        }
        return exp.pow(new Decimal(1).div(base));
      }
    }
    return base;
  }

  // Postfix ! and %
  private parsePostfix(): Decimal {
    let val = this.parsePrimary();
    while (this.peek()?.type === 'POSTFIX') {
      const op = this.consume().value;
      if (op === '!') {
        val = factorialDecimal(val);
      } else if (op === '%') {
        val = val.div(100);
      }
    }
    return val;
  }

  // Primary: NUMBER, CONST, FUNC(...), (...)
  private parsePrimary(): Decimal {
    const tok = this.peek();
    if (!tok) {
      throw new Error('Incomplete expression');
    }

    if (tok.type === 'NUMBER') {
      this.consume();
      return new Decimal(tok.value);
    }

    if (tok.type === 'CONST') {
      this.consume();
      if (tok.value === 'π') return PI_DEC;
      if (tok.value === 'e') return E_DEC;
      if (tok.value === 'ANS') return this.ans;
    }

    if (tok.type === 'LPAREN') {
      this.consume();
      const inner = this.parseAddSub();
      const close = this.peek();
      if (!close || close.type !== 'RPAREN') {
        throw new Error('Syntax error: expected ")"');
      }
      this.consume();
      return inner;
    }

    if (tok.type === 'FUNC') {
      const fn = this.consume().value;
      let arg1: Decimal;
      let arg2: Decimal | undefined;

      if (this.peek()?.type === 'LPAREN') {
        this.consume();
        arg1 = this.parseAddSub();
        if (fn === 'root' && this.peek()?.type === 'COMMA') {
          this.consume();
          arg2 = this.parseAddSub();
        }
        if (this.peek()?.type !== 'RPAREN') {
          throw new Error(`Syntax error: expected ")" after ${fn}`);
        }
        this.consume();
      } else {
        // Allow e.g. √9 without parentheses
        arg1 = this.parseUnary();
      }

      switch (fn) {
        case 'sin':
        case 'cos':
        case 'tan':
          return computeTrig(fn, arg1, this.angleMode);
        case 'asin':
        case 'acos':
        case 'atan':
          return computeInverseTrig(fn, arg1, this.angleMode);
        case 'log':
          if (arg1.lte(0)) {
            throw new Error('Domain error: log requires positive input');
          }
          return Decimal.log10(arg1);
        case 'ln':
          if (arg1.lte(0)) {
            throw new Error('Domain error: ln requires positive input');
          }
          return Decimal.ln(arg1);
        case 'sqrt':
          if (arg1.lt(0)) {
            throw new Error('Domain error: square root of negative number');
          }
          return Decimal.sqrt(arg1);
        case 'abs':
          return arg1.abs();
        case 'root':
          if (arg2 === undefined) {
            throw new Error('Syntax error: root(n, x) requires two arguments');
          }
          if (arg1.isZero()) {
            throw new Error('Domain error: root degree cannot be zero');
          }
          if (arg2.lt(0)) {
            if (arg1.isInteger() && arg1.mod(2).abs().eq(1)) {
              return arg2.neg().pow(new Decimal(1).div(arg1)).neg();
            }
            throw new Error('Domain error: even root of negative number');
          }
          return arg2.pow(new Decimal(1).div(arg1));
        default:
          throw new Error(`Unknown function: ${fn}`);
      }
    }

    throw new Error(`Syntax error near "${tok.value}"`);
  }
}

export function formatDecimalResult(value: Decimal): string {
  if (!value.isFinite()) {
    return 'Error';
  }
  // Snap tiny floating-point transcendental noise (e.g. 1e-35) to 0
  if (value.abs().lt('1e-25')) {
    return '0';
  }

  // Round to 15 significant digits for crisp human display without 0.30000000000000004
  const rounded = value.toSignificantDigits(15, Decimal.ROUND_HALF_UP);
  const absVal = rounded.abs();

  if (absVal.gte('1e12') || (absVal.gt(0) && absVal.lt('1e-9'))) {
    // Clean exponential string without trailing decimal zeros
    return rounded.toExponential().replace(/(\.\d*?[1-9])0+(e)/, '$1$2').replace(/\.0+(e)/, '$1');
  }

  // Standard decimal form, strip trailing zeros
  const fixed = rounded.toFixed();
  if (fixed.includes('.')) {
    return fixed.replace(/\.?0+$/, '');
  }
  return fixed;
}

export function formatNumberForDisplay(raw: string): string {
  if (!raw) return '';
  const expIdx = raw.search(/[eE]/);
  const mantissa = expIdx >= 0 ? raw.slice(0, expIdx) : raw;
  const exponent = expIdx >= 0 ? raw.slice(expIdx) : '';

  const sign = mantissa.startsWith('-') || mantissa.startsWith('+') ? mantissa[0] : '';
  const unsignedMantissa = sign ? mantissa.slice(1) : mantissa;

  const dotIdx = unsignedMantissa.indexOf('.');
  const intPart = dotIdx >= 0 ? unsignedMantissa.slice(0, dotIdx) : unsignedMantissa;
  const fracPart = dotIdx >= 0 ? unsignedMantissa.slice(dotIdx) : '';

  const formattedInt =
    intPart.length > 3 && /^\d+$/.test(intPart)
      ? intPart.replace(/\B(?=(\d{3})+(?!\d))/g, ',')
      : intPart;

  return `${sign}${formattedInt}${fracPart}${exponent}`;
}

export interface FormattedExpression {
  formatted: string;
  rawToDisplay: number[];
  displayToRaw: number[];
}

const ATOMIC_TOKENS = [
  'asin(',
  'acos(',
  'atan(',
  'sqrt(',
  'sin(',
  'cos(',
  'tan(',
  'log(',
  'abs(',
  'ln(',
  'ANS',
  'nPr',
  'nCr',
  'ⁿ√',
  '√(',
];

export function formatExpressionWithMapping(raw: string): FormattedExpression {
  if (!raw) {
    return { formatted: '', rawToDisplay: [0], displayToRaw: [0] };
  }

  let out = '';
  const charStart = new Array<number>(raw.length).fill(-1);
  const charEnd = new Array<number>(raw.length).fill(-1);
  const hasTrailingSpaceAfter = new Array<boolean>(raw.length).fill(false);

  let i = 0;
  let prevWasValue = false;

  const appendFormattedNumberSlice = (start: number, end: number) => {
    const slice = raw.slice(start, end);
    const expIdx = slice.search(/[eE]/);
    const intEndOffset = (() => {
      const dotRel = slice.indexOf('.');
      if (dotRel >= 0 && (expIdx < 0 || dotRel < expIdx)) return dotRel;
      if (expIdx >= 0) return expIdx;
      return slice.length;
    })();

    const intDigitsCount = intEndOffset;
    for (let k = 0; k < slice.length; k++) {
      if (k > 0 && k < intDigitsCount && (intDigitsCount - k) % 3 === 0) {
        out += ',';
      }
      charStart[start + k] = out.length;
      out += slice[k];
      charEnd[start + k] = out.length;
    }
  };

  const appendBinaryOp = (start: number, len: number, displayOp: string) => {
    if (out.length > 0 && !out.endsWith(' ')) {
      out += ' ';
    }
    for (let k = 0; k < len; k++) {
      charStart[start + k] = out.length;
      if (k < displayOp.length) {
        out += displayOp[k];
      }
      charEnd[start + k] = out.length;
    }
    if (displayOp.length > len) {
      out += displayOp.slice(len);
      charEnd[start + len - 1] = out.length;
    }
    out += ' ';
    hasTrailingSpaceAfter[start + len - 1] = true;
  };

  while (i < raw.length) {
    const ch = raw[i];
    if (/\s/.test(ch)) {
      charStart[i] = out.length;
      charEnd[i] = out.length;
      i++;
      continue;
    }

    if ((ch >= '0' && ch <= '9') || ch === '.') {
      const start = i;
      let hasDot = false;
      while (i < raw.length) {
        const c = raw[i];
        if (c >= '0' && c <= '9') {
          i++;
        } else if (c === '.' && !hasDot) {
          hasDot = true;
          i++;
        } else if (
          (c === 'e' || c === 'E') &&
          i + 1 < raw.length &&
          ((raw[i + 1] >= '0' && raw[i + 1] <= '9') ||
            ((raw[i + 1] === '+' || raw[i + 1] === '-') &&
              i + 2 < raw.length &&
              raw[i + 2] >= '0' &&
              raw[i + 2] <= '9'))
        ) {
          i++;
          if (raw[i] === '+' || raw[i] === '-') i++;
          while (i < raw.length && raw[i] >= '0' && raw[i] <= '9') i++;
          break;
        } else {
          break;
        }
      }
      appendFormattedNumberSlice(start, i);
      prevWasValue = true;
      continue;
    }

    if (raw.startsWith('ⁿ√', i)) {
      appendBinaryOp(i, 2, 'ⁿ√');
      prevWasValue = false;
      i += 2;
      continue;
    }

    if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')) {
      const start = i;
      while (
        i < raw.length &&
        ((raw[i] >= 'a' && raw[i] <= 'z') || (raw[i] >= 'A' && raw[i] <= 'Z'))
      ) {
        i++;
      }
      const ident = raw.slice(start, i);
      if (ident === 'nPr' || ident === 'nCr') {
        appendBinaryOp(start, ident.length, ident);
        prevWasValue = false;
      } else {
        for (let k = 0; k < ident.length; k++) {
          charStart[start + k] = out.length;
          out += ident[k];
          charEnd[start + k] = out.length;
        }
        prevWasValue = ident === 'ANS' || ident === 'ans' || ident === 'e' || ident === 'pi';
      }
      continue;
    }

    if (ch === '+' || ch === '×' || ch === '÷') {
      appendBinaryOp(i, 1, ch);
      prevWasValue = false;
    } else if (ch === '-' || ch === '−') {
      if (prevWasValue) {
        appendBinaryOp(i, 1, ch);
      } else {
        charStart[i] = out.length;
        out += ch;
        charEnd[i] = out.length;
      }
      prevWasValue = false;
    } else if (ch === '^' || ch === '√' || ch === '(') {
      charStart[i] = out.length;
      out += ch;
      charEnd[i] = out.length;
      prevWasValue = false;
    } else if (ch === ')' || ch === '!' || ch === '%' || ch === 'π') {
      charStart[i] = out.length;
      out += ch;
      charEnd[i] = out.length;
      prevWasValue = true;
    } else if (ch === ',') {
      charStart[i] = out.length;
      out += ', ';
      charEnd[i] = out.length - 1;
      hasTrailingSpaceAfter[i] = true;
      prevWasValue = false;
    } else {
      charStart[i] = out.length;
      out += ch;
      charEnd[i] = out.length;
      prevWasValue = false;
    }
    i++;
  }

  const formatted = out.trimEnd();
  const clampDisplay = (v: number) => Math.max(0, Math.min(formatted.length, v));
  const rawToDisplay = new Array<number>(raw.length + 1);
  rawToDisplay[0] = 0;
  for (let r = 1; r < raw.length; r++) {
    rawToDisplay[r] = hasTrailingSpaceAfter[r - 1]
      ? clampDisplay(charStart[r])
      : clampDisplay(charEnd[r - 1]);
  }
  rawToDisplay[raw.length] = formatted.length;

  const displayToRaw = new Array<number>(formatted.length + 1);
  for (let d = 0; d <= formatted.length; d++) {
    let count = 0;
    while (count < raw.length && charStart[count] >= 0 && charStart[count] < d) {
      count++;
    }
    displayToRaw[d] = snapCursorToTokenBoundary(raw, count);
  }

  return { formatted, rawToDisplay, displayToRaw };
}

export function formatExpressionForDisplay(raw: string): string {
  return formatExpressionWithMapping(raw).formatted;
}

export function snapCursorToTokenBoundary(raw: string, cursor: number): number {
  const clamped = Math.max(0, Math.min(raw.length, cursor));
  let i = 0;
  while (i < raw.length) {
    const match = ATOMIC_TOKENS.find((tok) => raw.startsWith(tok, i));
    if (match) {
      const end = i + match.length;
      if (clamped > i && clamped < end) {
        return clamped - i < end - clamped ? i : end;
      }
      i = end;
    } else {
      i++;
    }
  }
  return clamped;
}

export function moveCursorLeft(raw: string, cursor: number): number {
  const pos = Math.max(0, Math.min(raw.length, cursor));
  if (pos === 0) return 0;
  const prefix = raw.slice(0, pos);
  const match = ATOMIC_TOKENS.find((tok) => prefix.endsWith(tok));
  return match ? pos - match.length : pos - 1;
}

export function moveCursorRight(raw: string, cursor: number): number {
  const pos = Math.max(0, Math.min(raw.length, cursor));
  if (pos >= raw.length) return raw.length;
  const suffix = raw.slice(pos);
  const match = ATOMIC_TOKENS.find((tok) => suffix.startsWith(tok));
  return match ? pos + match.length : pos + 1;
}

const BINARY_OP_CHARS = new Set(['+', '-', '−', '×', '÷', '^']);
const MULTI_CHAR_BINARY_OPS = ['ⁿ√', 'nPr', 'nCr'];
const REPLACEABLE_BINARY_OPS = new Set(['+', '-', '×', '÷', '^', 'ⁿ√', 'nPr', 'nCr']);

export function insertAtCursor(
  raw: string,
  cursor: number,
  token: string,
  justEvaluated: boolean,
  isOperatorStart: boolean
): { expression: string; cursorPosition: number } {
  if (justEvaluated && !isOperatorStart && cursor >= raw.length) {
    return { expression: token, cursorPosition: token.length };
  }
  const pos = Math.max(0, Math.min(raw.length, cursor));
  let prefix = raw.slice(0, pos);
  let suffix = raw.slice(pos);

  if (REPLACEABLE_BINARY_OPS.has(token)) {
    const trailingMulti = MULTI_CHAR_BINARY_OPS.find((op) => prefix.endsWith(op));
    const trailingSingle =
      !trailingMulti && prefix.length > 0 && BINARY_OP_CHARS.has(prefix[prefix.length - 1])
        ? prefix[prefix.length - 1]
        : undefined;
    const trailingOp = trailingMulti ?? trailingSingle;

    if (trailingOp) {
      const beforeOp = prefix.slice(0, prefix.length - trailingOp.length);
      const atUnaryStart = beforeOp.length === 0 || beforeOp[beforeOp.length - 1] === '(';
      if (atUnaryStart) {
        if (token === '-') {
          return { expression: `${beforeOp}-${suffix}`, cursorPosition: beforeOp.length + 1 };
        }
        return { expression: raw, cursorPosition: pos };
      }
      prefix = beforeOp;
    } else if ((prefix.length === 0 || prefix[prefix.length - 1] === '(') && token !== '-') {
      return { expression: raw, cursorPosition: pos };
    }

    const leadingMulti = MULTI_CHAR_BINARY_OPS.find((op) => suffix.startsWith(op));
    const leadingSingle =
      !leadingMulti && suffix.length > 0 && BINARY_OP_CHARS.has(suffix[0])
        ? suffix[0]
        : undefined;
    const leadingOp = leadingMulti ?? leadingSingle;
    if (leadingOp) {
      suffix = suffix.slice(leadingOp.length);
    }
  }

  const nextExpr = prefix + token + suffix;
  return { expression: nextExpr, cursorPosition: prefix.length + token.length };
}

export function backspaceAtCursor(
  raw: string,
  cursor: number
): { expression: string; cursorPosition: number } {
  const pos = Math.max(0, Math.min(raw.length, cursor));
  if (pos === 0) return { expression: raw, cursorPosition: 0 };
  const prefix = raw.slice(0, pos);
  const match = ATOMIC_TOKENS.find((tok) => prefix.endsWith(tok));
  const deleteLen = match ? match.length : 1;
  const nextExpr = raw.slice(0, pos - deleteLen) + raw.slice(pos);
  return { expression: nextExpr, cursorPosition: pos - deleteLen };
}

export function evaluateExpression(
  expression: string,
  angleMode: AngleMode = 'DEG',
  ansValue: string = '0'
): EvalResult {
  try {
    const trimmed = expression.trim();
    if (!trimmed) {
      return { ok: false, error: 'Empty expression' };
    }
    const ansDec = new Decimal(ansValue || '0');
    const tokens = autoCloseParentheses(tokenize(trimmed));
    const parser = new Parser(tokens, angleMode, ansDec);
    const value = parser.parse();
    return {
      ok: true,
      value,
      formatted: formatDecimalResult(value),
    };
  } catch (err) {
    const msg = err instanceof Error ? err.message : 'Syntax error';
    return { ok: false, error: msg };
  }
}

export function evaluateLivePreview(
  expression: string,
  angleMode: AngleMode = 'DEG',
  ansValue: string = '0'
): string | null {
  const trimmed = expression.trim();
  if (!trimmed) return null;
  // Don't evaluate trivial single number with no operator/function
  if (/^-?\d+(\.\d+)?$/.test(trimmed)) return null;
  const res = evaluateExpression(trimmed, angleMode, ansValue);
  return res.ok ? res.formatted : null;
}

export function applyReciprocalToExpression(expr: string): string {
  if (!expr.trim()) return '1÷(';
  // If ends with an operator or '(', just append '1÷('
  const last = expr.slice(-1);
  if ('+-×÷^('.includes(last)) {
    return expr + '1÷(';
  }
  // Wrap trailing number or parenthesized group
  if (last === ')') {
    let depth = 0;
    let idx = expr.length - 1;
    while (idx >= 0) {
      if (expr[idx] === ')') depth++;
      else if (expr[idx] === '(') depth--;
      if (depth === 0) break;
      idx--;
    }
    // Check if preceded by function name
    while (idx > 0 && /[a-zA-Z√]/.test(expr[idx - 1])) {
      idx--;
    }
    return expr.slice(0, idx) + '1÷(' + expr.slice(idx) + ')';
  }

  const match = expr.match(/(\d+(?:\.\d+)?|π|e|ANS)$/);
  if (match && match.index !== undefined) {
    return expr.slice(0, match.index) + '1÷(' + match[0] + ')';
  }
  return expr + '×1÷(';
}

export function applyNegateToExpression(expr: string): string {
  if (!expr) return '-';
  if (expr === '-') return '';
  const match = expr.match(/(-?\d+(?:\.\d+)?)$/);
  if (match && match.index !== undefined) {
    const token = match[0];
    const prefix = expr.slice(0, match.index);
    if (token.startsWith('-')) {
      // Check if it was unary negate vs subtraction
      if (prefix === '' || /[+\-×÷^(]$/.test(prefix)) {
        return prefix + token.slice(1);
      }
      return prefix + '+' + token.slice(1);
    }
    return prefix + '(-' + token + ')';
  }
  return expr + '(-';
}

export function backspaceExpression(expr: string): string {
  return backspaceAtCursor(expr, expr.length).expression;
}

const PLAIN_NUMBER_REGEX = /^-?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?$/;

export function resolveTransferableNumericResult(
  expression: string,
  livePreview: string | null,
  errorMessage: string | null,
  justEvaluated: boolean
): string | null {
  if (errorMessage && errorMessage.trim().length > 0) return null;
  let candidate: string | null = null;
  if (livePreview !== null && livePreview.trim().length > 0) {
    candidate = livePreview.trim();
  } else if (justEvaluated && expression.trim().length > 0) {
    candidate = expression.trim();
  } else if (expression.trim().length > 0 && PLAIN_NUMBER_REGEX.test(expression.trim())) {
    candidate = expression.trim();
  }
  if (!candidate) return null;
  const cleaned = candidate.replace(/,/g, '');
  if (!PLAIN_NUMBER_REGEX.test(cleaned)) return null;
  try {
    const dec = new Decimal(cleaned);
    return dec.isFinite() ? cleaned : null;
  } catch {
    return null;
  }
}

export function sanitizeNumericForTargetInput(
  rawNumeric: string,
  allowNegative: boolean
): string {
  try {
    const cleaned = rawNumeric.replace(/,/g, '').trim();
    if (!cleaned) return '0';
    let dec = new Decimal(cleaned);
    if (!dec.isFinite()) return '0';
    if (!allowNegative && dec.isNegative()) {
      dec = dec.abs();
    }
    const fixed = dec.toFixed();
    if (fixed === '-0') return '0';
    if (fixed.includes('.')) {
      const stripped = fixed.replace(/\.?0+$/, '');
      return stripped === '-0' || stripped === '' ? '0' : stripped;
    }
    return fixed;
  } catch {
    return '0';
  }
}
