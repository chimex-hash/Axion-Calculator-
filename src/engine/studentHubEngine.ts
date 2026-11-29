export type GpaScale = '5.0' | '4.0';

export interface CourseEntry {
  id: string;
  code: string;
  units: string;
  grade: string;
}

export interface GpaSummary {
  totalUnits: number;
  totalQualityPoints: number;
  gpa: number;
  formattedGpa: string;
  formattedUnits: string;
  formattedQualityPoints: string;
}

export interface QuadraticSolution {
  isValid: boolean;
  errorMessage?: string;
  discriminantLabel: string;
  natureLabel: string;
  rootsHeadline: string;
  steps: string[];
}

export interface StatisticsSolution {
  isValid: boolean;
  errorMessage?: string;
  count: number;
  sum: string;
  mean: string;
  median: string;
  populationStdDev: string;
  sampleStdDev: string;
  steps: string[];
}

const FIVE_POINT_GRADES = ['A', 'B', 'C', 'D', 'E', 'F'];
const FOUR_POINT_GRADES = ['A', 'B', 'C', 'D', 'F'];

export function gradesForScale(scale: GpaScale): string[] {
  return scale === '5.0' ? FIVE_POINT_GRADES : FOUR_POINT_GRADES;
}

export function gradePoints(grade: string, scale: GpaScale): number {
  const g = grade.trim().toUpperCase();
  if (scale === '5.0') {
    switch (g) {
      case 'A':
        return 5;
      case 'B':
        return 4;
      case 'C':
        return 3;
      case 'D':
        return 2;
      case 'E':
        return 1;
      default:
        return 0;
    }
  }
  switch (g) {
    case 'A':
      return 4;
    case 'B':
      return 3;
    case 'C':
      return 2;
    case 'D':
      return 1;
    default:
      return 0;
  }
}

export function normalizeGradeForScale(grade: string, scale: GpaScale): string {
  const g = grade.trim().toUpperCase();
  if (scale === '4.0' && g === 'E') return 'F';
  return gradesForScale(scale).includes(g) ? g : 'A';
}

export function defaultStarterCourses(): CourseEntry[] {
  return [
    { id: 'course-1', code: 'MTH 101', units: '3', grade: 'A' },
    { id: 'course-2', code: 'PHY 101', units: '3', grade: 'B' },
    { id: 'course-3', code: 'CSC 101', units: '2', grade: 'A' },
  ];
}

function cleanZero(v: number): number {
  return Math.abs(v) < 1e-12 ? 0 : v;
}

export function formatCompactNumber(value: number): string {
  const cleaned = cleanZero(value);
  if (Number.isInteger(cleaned) && Math.abs(cleaned) < 1e14) {
    return cleaned.toString();
  }
  return cleaned
    .toFixed(6)
    .replace(/0+$/, '')
    .replace(/\.$/, '');
}

export function calculateGpa(courses: CourseEntry[], scale: GpaScale): GpaSummary {
  let totalUnits = 0;
  let totalQualityPoints = 0;

  for (const course of courses) {
    const units = Number.parseFloat(course.units.trim());
    if (Number.isFinite(units) && units > 0) {
      totalUnits += units;
      totalQualityPoints += units * gradePoints(course.grade, scale);
    }
  }

  const gpa = totalUnits > 0 ? totalQualityPoints / totalUnits : 0;
  return {
    totalUnits,
    totalQualityPoints,
    gpa,
    formattedGpa: gpa.toFixed(2),
    formattedUnits: formatCompactNumber(totalUnits),
    formattedQualityPoints: formatCompactNumber(totalQualityPoints),
  };
}

function parseStrictNumber(raw: string): number | null {
  const trimmed = raw.trim();
  if (!trimmed) return null;
  if (!/^[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?$/.test(trimmed)) return null;
  const n = Number(trimmed);
  return Number.isFinite(n) ? n : null;
}

export function solveQuadratic(
  aStr: string,
  bStr: string,
  cStr: string
): QuadraticSolution {
  const a = parseStrictNumber(aStr);
  const b = parseStrictNumber(bStr);
  const c = parseStrictNumber(cStr);

  if (a === null || b === null || c === null) {
    return {
      isValid: false,
      errorMessage: 'Enter valid numeric coefficients for a, b, and c.',
      discriminantLabel: '',
      natureLabel: '',
      rootsHeadline: '',
      steps: [],
    };
  }

  const eps = 1e-12;
  if (Math.abs(a) < eps) {
    if (Math.abs(b) < eps) {
      if (Math.abs(c) < eps) {
        return {
          isValid: true,
          discriminantLabel: 'Linear degenerate (a = 0, b = 0)',
          natureLabel: 'Identity (0 = 0)',
          rootsHeadline: 'Infinite solutions',
          steps: [
            '1. Since a = 0 and b = 0, the equation simplifies to c = 0.',
            '2. With c = 0, every real value of x satisfies 0 = 0.',
          ],
        };
      }
      return {
        isValid: true,
        discriminantLabel: 'Linear degenerate (a = 0, b = 0)',
        natureLabel: `Contradiction (${formatCompactNumber(c)} = 0)`,
        rootsHeadline: 'No solution',
        steps: [
          `1. Since a = 0 and b = 0, the equation reduces to ${formatCompactNumber(c)} = 0.`,
          `2. Because ${formatCompactNumber(c)} ≠ 0, there are no solutions.`,
        ],
      };
    }

    const root = cleanZero(-c / b);
    return {
      isValid: true,
      discriminantLabel: 'Linear mode (a = 0)',
      natureLabel: 'Single linear root',
      rootsHeadline: `x = ${formatCompactNumber(root)}`,
      steps: [
        `1. Since a = 0, solve the linear equation ${formatCompactNumber(b)}x + (${formatCompactNumber(c)}) = 0.`,
        `2. Isolate x: x = -(${formatCompactNumber(c)}) / ${formatCompactNumber(b)}.`,
        `3. Solution: x = ${formatCompactNumber(root)}.`,
      ],
    };
  }

  const bSq = b * b;
  const fourAc = 4 * a * c;
  const delta = cleanZero(bSq - fourAc);
  const twoA = 2 * a;

  const eqLine = `1. Standard form: ${formatCompactNumber(a)}x² + (${formatCompactNumber(b)})x + (${formatCompactNumber(c)}) = 0.`;
  const discStep = `2. Discriminant Δ = b² - 4ac = (${formatCompactNumber(b)})² - 4(${formatCompactNumber(a)})(${formatCompactNumber(c)}) = ${formatCompactNumber(bSq)} - (${formatCompactNumber(fourAc)}) = ${formatCompactNumber(delta)}.`;

  if (delta > eps) {
    const sqrtDelta = Math.sqrt(delta);
    const x1 = cleanZero((-b + sqrtDelta) / twoA);
    const x2 = cleanZero((-b - sqrtDelta) / twoA);
    return {
      isValid: true,
      discriminantLabel: `Δ = ${formatCompactNumber(delta)}`,
      natureLabel: 'Two distinct real roots (Δ > 0)',
      rootsHeadline: `x₁ = ${formatCompactNumber(x1)},  x₂ = ${formatCompactNumber(x2)}`,
      steps: [
        eqLine,
        discStep,
        `3. Since Δ > 0, apply x = (-b ± √Δ) / (2a) with √Δ = ${formatCompactNumber(sqrtDelta)} and 2a = ${formatCompactNumber(twoA)}.`,
        `4. x₁ = (${formatCompactNumber(-b)} + ${formatCompactNumber(sqrtDelta)}) / ${formatCompactNumber(twoA)} = ${formatCompactNumber(x1)}.`,
        `5. x₂ = (${formatCompactNumber(-b)} - ${formatCompactNumber(sqrtDelta)}) / ${formatCompactNumber(twoA)} = ${formatCompactNumber(x2)}.`,
      ],
    };
  }

  if (Math.abs(delta) <= eps) {
    const x = cleanZero(-b / twoA);
    return {
      isValid: true,
      discriminantLabel: 'Δ = 0',
      natureLabel: 'One repeated real root (Δ = 0)',
      rootsHeadline: `x = ${formatCompactNumber(x)}`,
      steps: [
        eqLine,
        discStep,
        '3. Since Δ = 0, both roots coincide at x = -b / (2a).',
        `4. x = ${formatCompactNumber(-b)} / ${formatCompactNumber(twoA)} = ${formatCompactNumber(x)}.`,
      ],
    };
  }

  const realPart = cleanZero(-b / twoA);
  const imagPart = cleanZero(Math.sqrt(Math.abs(delta)) / Math.abs(twoA));
  const realStr = formatCompactNumber(realPart);
  const imagStr = formatCompactNumber(imagPart);
  const headline =
    Math.abs(realPart) < eps
      ? `x₁ = ${imagStr}i,  x₂ = -${imagStr}i`
      : `x₁ = ${realStr} + ${imagStr}i,  x₂ = ${realStr} - ${imagStr}i`;

  return {
    isValid: true,
    discriminantLabel: `Δ = ${formatCompactNumber(delta)}`,
    natureLabel: 'Two complex conjugate roots (Δ < 0)',
    rootsHeadline: headline,
    steps: [
      eqLine,
      discStep,
      `3. Since Δ < 0, √Δ = √(${formatCompactNumber(Math.abs(delta))})i = ${formatCompactNumber(Math.sqrt(Math.abs(delta)))}i.`,
      `4. Real part: -b / (2a) = ${formatCompactNumber(-b)} / ${formatCompactNumber(twoA)} = ${realStr}.`,
      `5. Imaginary part: √|Δ| / |2a| = ${formatCompactNumber(Math.sqrt(Math.abs(delta)))} / ${formatCompactNumber(Math.abs(twoA))} = ${imagStr}.`,
      `6. Complex roots: ${headline}.`,
    ],
  };
}

export function solveStatistics(rawInput: string): StatisticsSolution {
  const parts = rawInput
    .split(/[,;\n]+/)
    .map((s) => s.trim())
    .filter((s) => s.length > 0);

  if (parts.length === 0) {
    return {
      isValid: false,
      errorMessage: 'Enter comma-separated numbers (e.g., 12, 15, 18, 22).',
      count: 0,
      sum: '0',
      mean: '0',
      median: '0',
      populationStdDev: '0',
      sampleStdDev: '0',
      steps: [],
    };
  }

  const values: number[] = [];
  for (const p of parts) {
    const n = parseStrictNumber(p);
    if (n === null) {
      return {
        isValid: false,
        errorMessage: `Invalid number near "${p}". Use comma-separated values.`,
        count: 0,
        sum: '0',
        mean: '0',
        median: '0',
        populationStdDev: '0',
        sampleStdDev: '0',
        steps: [],
      };
    }
    values.push(n);
  }

  const n = values.length;
  const sum = values.reduce((acc, v) => acc + v, 0);
  const mean = sum / n;
  const sorted = [...values].sort((a, b) => a - b);
  const median =
    n % 2 === 1
      ? sorted[Math.floor(n / 2)]
      : (sorted[n / 2 - 1] + sorted[n / 2]) / 2;

  let sumSqDiff = 0;
  for (const v of values) {
    const diff = v - mean;
    sumSqDiff += diff * diff;
  }
  const popVar = sumSqDiff / n;
  const popSd = Math.sqrt(popVar);
  const sampleSd = n > 1 ? Math.sqrt(sumSqDiff / (n - 1)) : 0;

  const sortedPreview = sorted.map(formatCompactNumber).join(', ');
  const medianStep =
    n % 2 === 1
      ? `4. Median (middle of sorted [${sortedPreview}]): ${formatCompactNumber(median)}.`
      : `4. Median (avg of middle pair ${formatCompactNumber(sorted[n / 2 - 1])} & ${formatCompactNumber(sorted[n / 2])} in [${sortedPreview}]): ${formatCompactNumber(median)}.`;

  const steps = [
    `1. Count: n = ${n} values.`,
    `2. Sum: Σx = ${formatCompactNumber(sum)}.`,
    `3. Mean: x̄ = ${formatCompactNumber(sum)} / ${n} = ${formatCompactNumber(mean)}.`,
    medianStep,
    `5. Sum of squared deviations: Σ(xᵢ - x̄)² = ${formatCompactNumber(sumSqDiff)}.`,
    `6. Population Std Dev (σ): √(${formatCompactNumber(sumSqDiff)} / ${n}) = √${formatCompactNumber(popVar)} = ${formatCompactNumber(popSd)}.`,
  ];
  if (n > 1) {
    steps.push(
      `7. Sample Std Dev (s): √(${formatCompactNumber(sumSqDiff)} / ${n - 1}) = ${formatCompactNumber(sampleSd)}.`
    );
  }

  return {
    isValid: true,
    count: n,
    sum: formatCompactNumber(sum),
    mean: formatCompactNumber(mean),
    median: formatCompactNumber(median),
    populationStdDev: formatCompactNumber(popSd),
    sampleStdDev: formatCompactNumber(sampleSd),
    steps,
  };
}
