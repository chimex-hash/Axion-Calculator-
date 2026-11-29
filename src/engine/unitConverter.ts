import Decimal from 'decimal.js';
import { formatNumberForDisplay } from './scientificEngine';

export type UnitCategoryId =
  | 'length'
  | 'mass'
  | 'temperature'
  | 'area'
  | 'volume'
  | 'speed'
  | 'time'
  | 'storage'
  | 'energy';

export interface UnitDefinition {
  id: string;
  name: string;
  symbol: string;
  /** Factor to convert 1 unit -> base unit (not used for temperature). */
  toBaseFactor: string;
}

export interface ConvertedUnitRow {
  unit: UnitDefinition;
  rawValue: string;
  formattedValue: string;
  isBaseUnit: boolean;
}

export interface UnitCategory {
  id: UnitCategoryId;
  label: string;
  baseUnitId: string;
  units: UnitDefinition[];
}

export const UNIT_CATEGORIES: UnitCategory[] = [
  {
    id: 'length',
    label: 'Length',
    baseUnitId: 'm',
    units: [
      { id: 'mm', name: 'Millimeter', symbol: 'mm', toBaseFactor: '0.001' },
      { id: 'cm', name: 'Centimeter', symbol: 'cm', toBaseFactor: '0.01' },
      { id: 'm', name: 'Meter', symbol: 'm', toBaseFactor: '1' },
      { id: 'km', name: 'Kilometer', symbol: 'km', toBaseFactor: '1000' },
      { id: 'in', name: 'Inch', symbol: 'in', toBaseFactor: '0.0254' },
      { id: 'ft', name: 'Foot', symbol: 'ft', toBaseFactor: '0.3048' },
      { id: 'yd', name: 'Yard', symbol: 'yd', toBaseFactor: '0.9144' },
      { id: 'mi', name: 'Mile', symbol: 'mi', toBaseFactor: '1609.344' },
      { id: 'nmi', name: 'Nautical Mile', symbol: 'nmi', toBaseFactor: '1852' },
    ],
  },
  {
    id: 'mass',
    label: 'Weight/Mass',
    baseUnitId: 'kg',
    units: [
      { id: 'mg', name: 'Milligram', symbol: 'mg', toBaseFactor: '0.000001' },
      { id: 'g', name: 'Gram', symbol: 'g', toBaseFactor: '0.001' },
      { id: 'kg', name: 'Kilogram', symbol: 'kg', toBaseFactor: '1' },
      { id: 't', name: 'Metric Tonne', symbol: 't', toBaseFactor: '1000' },
      { id: 'oz', name: 'Ounce', symbol: 'oz', toBaseFactor: '0.028349523125' },
      { id: 'lb', name: 'Pound', symbol: 'lb', toBaseFactor: '0.45359237' },
      { id: 'st', name: 'Stone', symbol: 'st', toBaseFactor: '6.35029318' },
    ],
  },
  {
    id: 'temperature',
    label: 'Temperature',
    baseUnitId: 'c',
    units: [
      { id: 'c', name: 'Celsius', symbol: '°C', toBaseFactor: '1' },
      { id: 'f', name: 'Fahrenheit', symbol: '°F', toBaseFactor: '1' },
      { id: 'k', name: 'Kelvin', symbol: 'K', toBaseFactor: '1' },
    ],
  },
  {
    id: 'storage',
    label: 'Data Storage',
    baseUnitId: 'b',
    units: [
      { id: 'bit', name: 'Bit', symbol: 'bit', toBaseFactor: '0.125' },
      { id: 'b', name: 'Byte', symbol: 'B', toBaseFactor: '1' },
      { id: 'kb', name: 'Kilobyte (SI)', symbol: 'KB', toBaseFactor: '1000' },
      { id: 'mb', name: 'Megabyte (SI)', symbol: 'MB', toBaseFactor: '1000000' },
      { id: 'gb', name: 'Gigabyte (SI)', symbol: 'GB', toBaseFactor: '1000000000' },
      { id: 'tb', name: 'Terabyte (SI)', symbol: 'TB', toBaseFactor: '1000000000000' },
      { id: 'kib', name: 'Kibibyte (Binary)', symbol: 'KiB', toBaseFactor: '1024' },
      { id: 'mib', name: 'Mebibyte (Binary)', symbol: 'MiB', toBaseFactor: '1048576' },
      { id: 'gib', name: 'Gibibyte (Binary)', symbol: 'GiB', toBaseFactor: '1073741824' },
      { id: 'tib', name: 'Tebibyte (Binary)', symbol: 'TiB', toBaseFactor: '1099511627776' },
    ],
  },
  {
    id: 'area',
    label: 'Area',
    baseUnitId: 'm2',
    units: [
      { id: 'mm2', name: 'Square Millimeter', symbol: 'mm²', toBaseFactor: '0.000001' },
      { id: 'cm2', name: 'Square Centimeter', symbol: 'cm²', toBaseFactor: '0.0001' },
      { id: 'm2', name: 'Square Meter', symbol: 'm²', toBaseFactor: '1' },
      { id: 'ha', name: 'Hectare', symbol: 'ha', toBaseFactor: '10000' },
      { id: 'km2', name: 'Square Kilometer', symbol: 'km²', toBaseFactor: '1000000' },
      { id: 'ft2', name: 'Square Foot', symbol: 'ft²', toBaseFactor: '0.09290304' },
      { id: 'ac', name: 'Acre', symbol: 'ac', toBaseFactor: '4046.8564224' },
      { id: 'mi2', name: 'Square Mile', symbol: 'mi²', toBaseFactor: '2589988.110336' },
    ],
  },
  {
    id: 'speed',
    label: 'Speed',
    baseUnitId: 'ms',
    units: [
      { id: 'ms', name: 'Meters per Second', symbol: 'm/s', toBaseFactor: '1' },
      { id: 'kmh', name: 'Kilometers per Hour', symbol: 'km/h', toBaseFactor: '0.27777777777777778' },
      { id: 'mph', name: 'Miles per Hour', symbol: 'mph', toBaseFactor: '0.44704' },
      { id: 'kn', name: 'Knot', symbol: 'kn', toBaseFactor: '0.51444444444444444' },
      { id: 'mach', name: 'Mach (Sea Level)', symbol: 'Ma', toBaseFactor: '340.29' },
    ],
  },
  {
    id: 'volume',
    label: 'Volume',
    baseUnitId: 'l',
    units: [
      { id: 'ml', name: 'Milliliter', symbol: 'mL', toBaseFactor: '0.001' },
      { id: 'l', name: 'Liter', symbol: 'L', toBaseFactor: '1' },
      { id: 'm3', name: 'Cubic Meter', symbol: 'm³', toBaseFactor: '1000' },
      { id: 'tsp', name: 'US Teaspoon', symbol: 'tsp', toBaseFactor: '0.00492892159375' },
      { id: 'tbsp', name: 'US Tablespoon', symbol: 'tbsp', toBaseFactor: '0.01478676478125' },
      { id: 'floz', name: 'US Fluid Ounce', symbol: 'fl oz', toBaseFactor: '0.0295735295625' },
      { id: 'cup', name: 'US Cup', symbol: 'cup', toBaseFactor: '0.2365882365' },
      { id: 'gal', name: 'US Gallon', symbol: 'gal', toBaseFactor: '3.785411784' },
    ],
  },
  {
    id: 'time',
    label: 'Time',
    baseUnitId: 's',
    units: [
      { id: 'ms', name: 'Millisecond', symbol: 'ms', toBaseFactor: '0.001' },
      { id: 's', name: 'Second', symbol: 's', toBaseFactor: '1' },
      { id: 'min', name: 'Minute', symbol: 'min', toBaseFactor: '60' },
      { id: 'hr', name: 'Hour', symbol: 'h', toBaseFactor: '3600' },
      { id: 'day', name: 'Day', symbol: 'd', toBaseFactor: '86400' },
      { id: 'wk', name: 'Week', symbol: 'wk', toBaseFactor: '604800' },
      { id: 'yr', name: 'Year (365d)', symbol: 'yr', toBaseFactor: '31536000' },
    ],
  },
  {
    id: 'energy',
    label: 'Energy & Power',
    baseUnitId: 'j',
    units: [
      { id: 'j', name: 'Joule', symbol: 'J', toBaseFactor: '1' },
      { id: 'kj', name: 'Kilojoule', symbol: 'kJ', toBaseFactor: '1000' },
      { id: 'cal', name: 'Calorie (th)', symbol: 'cal', toBaseFactor: '4.184' },
      { id: 'kcal', name: 'Kilocalorie', symbol: 'kcal', toBaseFactor: '4184' },
      { id: 'wh', name: 'Watt-hour', symbol: 'Wh', toBaseFactor: '3600' },
      { id: 'kwh', name: 'Kilowatt-hour', symbol: 'kWh', toBaseFactor: '3600000' },
      { id: 'btu', name: 'BTU (IT)', symbol: 'BTU', toBaseFactor: '1055.05585262' },
      { id: 'ev', name: 'Electronvolt', symbol: 'eV', toBaseFactor: '1.602176634e-19' },
    ],
  },
];

export function formatConvertedValue(val: Decimal): string {
  if (!val.isFinite()) return '0';
  if (val.isZero()) return '0';
  const rounded = val.toSignificantDigits(12, Decimal.ROUND_HALF_UP);
  const absVal = rounded.abs();
  if (absVal.gte('1e12') || absVal.lt('1e-8')) {
    return rounded
      .toExponential()
      .replace(/(\.\d*?[1-9])0+(e)/, '$1$2')
      .replace(/\.0+(e)/, '$1');
  }
  const fixed = rounded.toFixed();
  return fixed.includes('.') ? fixed.replace(/\.?0+$/, '') : fixed;
}

export function convertUnit(
  valueStr: string,
  categoryId: UnitCategoryId,
  fromUnitId: string,
  toUnitId: string
): string {
  const cleaned = valueStr.replace(/,/g, '').trim();
  if (!cleaned || cleaned === '-' || cleaned === '.') return '0';

  let input: Decimal;
  try {
    input = new Decimal(cleaned);
  } catch {
    return '0';
  }

  if (fromUnitId === toUnitId) {
    return formatConvertedValue(input);
  }

  if (categoryId === 'temperature') {
    let celsius: Decimal;
    if (fromUnitId === 'c') {
      celsius = input;
    } else if (fromUnitId === 'f') {
      celsius = input.minus(32).times(5).div(9);
    } else {
      celsius = input.minus('273.15');
    }

    let output: Decimal;
    if (toUnitId === 'c') {
      output = celsius;
    } else if (toUnitId === 'f') {
      output = celsius.times(9).div(5).plus(32);
    } else {
      output = celsius.plus('273.15');
    }
    return formatConvertedValue(output);
  }

  const category = UNIT_CATEGORIES.find((c) => c.id === categoryId);
  if (!category) return '0';

  const fromUnit = category.units.find((u) => u.id === fromUnitId);
  const toUnit = category.units.find((u) => u.id === toUnitId);
  if (!fromUnit || !toUnit) return '0';

  const baseValue = input.times(new Decimal(fromUnit.toBaseFactor));
  const converted = baseValue.div(new Decimal(toUnit.toBaseFactor));
  return formatConvertedValue(converted);
}

export function convertAllUnits(
  valueStr: string,
  categoryId: UnitCategoryId,
  baseUnitId: string
): ConvertedUnitRow[] {
  const category = UNIT_CATEGORIES.find((c) => c.id === categoryId);
  if (!category) return [];
  return category.units.map((target) => {
    const rawValue = convertUnit(valueStr, categoryId, baseUnitId, target.id);
    return {
      unit: target,
      rawValue,
      formattedValue: formatNumberForDisplay(rawValue),
      isBaseUnit: target.id === baseUnitId,
    };
  });
}
