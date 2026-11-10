import type { GridFilterCondition, GridSortState } from '@/components/BizDataGrid/types';
import cache from '@/plugins/cache';

const PREFIX = 'biz-grid-workspace:';
const MAX_TEXT = 200;
const MAX_FILTERS = 30;
const MAX_SCROLL = 1000000;

export interface GridWorkspaceSnapshot {
  pageNum: number;
  pageSize: number;
  keyword: string;
  filters: GridFilterCondition[];
  sort?: GridSortState;
  scrollTop: number;
  scrollLeft: number;
}

const clipText = (value: unknown, max = MAX_TEXT) => {
  if (typeof value !== 'string') {
    return '';
  }
  return value.slice(0, max);
};

const finiteNumber = (value: unknown, min: number, max: number) => {
  const number = typeof value === 'number' ? value : Number(value);
  if (!Number.isFinite(number)) {
    return undefined;
  }
  const rounded = Math.trunc(number);
  if (rounded < min || rounded > max) {
    return undefined;
  }
  return rounded;
};

const filterValue = (value: unknown): unknown => {
  if (value == null || typeof value === 'string' || typeof value === 'number' || typeof value === 'boolean') {
    return typeof value === 'string' ? value.slice(0, MAX_TEXT) : value;
  }
  if (!Array.isArray(value) || value.length > MAX_FILTERS) {
    return undefined;
  }
  const items: Array<string | number> = [];
  for (const item of value) {
    if (typeof item === 'number' && Number.isFinite(item)) {
      items.push(item);
      continue;
    }
    if (typeof item === 'string') {
      items.push(item.slice(0, MAX_TEXT));
    }
  }
  return items;
};

const parseFilter = (value: unknown): GridFilterCondition | undefined => {
  if (!value || typeof value !== 'object') {
    return undefined;
  }
  const item = value as GridFilterCondition;
  const id = clipText(item.id);
  const field = clipText(item.field);
  if (!id || !field) {
    return undefined;
  }
  const parsedValue = filterValue(item.value);
  if (parsedValue === undefined && item.value != null) {
    return undefined;
  }
  return {
    id,
    field,
    fieldLabel: clipText(item.fieldLabel) || field,
    operator: clipText(item.operator, 40) || 'eq',
    value: parsedValue ?? null,
    displayValue: clipText(item.displayValue, 500)
  };
};

const parseSort = (value: unknown): GridSortState | undefined => {
  if (!value || typeof value !== 'object') {
    return undefined;
  }
  const sort = value as GridSortState;
  const field = clipText(sort.field);
  if (!field || (sort.order !== 'asc' && sort.order !== 'desc')) {
    return undefined;
  }
  return { field, order: sort.order };
};

export const gridWorkspaceKey = (path: string, columnStorageKey?: string) => {
  return `${PREFIX}${path || '/'}::${columnStorageKey || ''}`;
};

export const readGridWorkspace = (key: string): GridWorkspaceSnapshot | null => {
  try {
    const raw = cache.session.getJSON(key);
    if (!raw || typeof raw !== 'object') {
      return null;
    }
    const record = raw as Partial<GridWorkspaceSnapshot>;
    const pageNum = finiteNumber(record.pageNum, 1, 100000);
    const pageSize = finiteNumber(record.pageSize, 1, 500);
    if (!pageNum || !pageSize || !Array.isArray(record.filters) || record.filters.length > MAX_FILTERS) {
      return null;
    }
    const filters = record.filters.map(parseFilter);
    if (filters.some(item => !item)) {
      return null;
    }
    return {
      pageNum,
      pageSize,
      keyword: clipText(record.keyword),
      filters: filters as GridFilterCondition[],
      sort: parseSort(record.sort),
      scrollTop: finiteNumber(record.scrollTop, 0, MAX_SCROLL) ?? 0,
      scrollLeft: finiteNumber(record.scrollLeft, 0, MAX_SCROLL) ?? 0
    };
  } catch {
    return null;
  }
};

export const writeGridWorkspace = (key: string, snapshot: GridWorkspaceSnapshot) => {
  try {
    cache.session.setJSON(key, snapshot);
  } catch {
    // 隐私模式或配额不足时放弃写入，不打断查询。
  }
};

const keysWithPrefix = (prefix: string) => {
  if (typeof sessionStorage === 'undefined') {
    return [];
  }
  const keys: string[] = [];
  for (let index = 0; index < sessionStorage.length; index += 1) {
    const key = sessionStorage.key(index);
    if (key && key.startsWith(prefix)) {
      keys.push(key);
    }
  }
  return keys;
};

export const clearGridWorkspace = (path: string) => {
  keysWithPrefix(`${PREFIX}${path || '/'}::`).forEach(key => {
    cache.session.remove(key);
  });
};

export const clearAllGridWorkspaces = () => {
  keysWithPrefix(PREFIX).forEach(key => {
    cache.session.remove(key);
  });
};
