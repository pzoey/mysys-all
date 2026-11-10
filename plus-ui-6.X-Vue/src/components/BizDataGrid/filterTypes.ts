import type { GridFilterOption, GridTextOperator } from './types';

export const TEXT_OPERATOR_OPTIONS: Array<{ value: GridTextOperator; label: string }> = [
  { value: 'contains', label: '包含' },
  { value: 'eq', label: '等于' }
];

export const textOperatorLabel = (operator: string) => {
  return TEXT_OPERATOR_OPTIONS.find(item => item.value === operator)?.label || operator;
};

export const optionLabel = (options: GridFilterOption[] | undefined, value: unknown) => {
  const found = options?.find(item => String(item.value) === String(value));
  return found?.label || (value == null || value === '' ? '' : String(value));
};

export const buildDisplayValue = (
  filterType: string | undefined,
  operator: string,
  value: unknown,
  options?: GridFilterOption[]
) => {
  if (filterType === 'text') {
    return `${textOperatorLabel(operator)} ${value ?? ''}`;
  }
  if (Array.isArray(value)) {
    const labels = value.map(item => optionLabel(options, item)).filter(Boolean);
    return labels.join('、');
  }
  return optionLabel(options, value);
};
