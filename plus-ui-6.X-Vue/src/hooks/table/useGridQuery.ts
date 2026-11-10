import type { Ref } from 'vue';
import { computed, ref } from 'vue';
import type { GridFilterCondition, GridQueryState, GridSortState } from '@/components/BizDataGrid/types';

/**
 * Grid 的筛选、排序和分页状态。页面不各自维护一套条件。
 */
export function useGridQuery(initial?: { pageSize?: number }) {
  const pageNum = ref(1);
  const pageSize = ref(initial?.pageSize ?? 10);
  const keyword = ref('');
  const filters = ref<GridFilterCondition[]>([]);
  const sort = ref<GridSortState>();
  let requestSerial = 0;

  const state = computed<GridQueryState>(() => ({
    pageNum: pageNum.value,
    pageSize: pageSize.value,
    keyword: keyword.value.trim() || undefined,
    filters: filters.value,
    sort: sort.value
  }));

  const nextRequestId = () => {
    requestSerial += 1;
    return requestSerial;
  };

  const resetToFirst = () => {
    pageNum.value = 1;
  };

  const upsertFilter = (condition: GridFilterCondition) => {
    const index = filters.value.findIndex(item => item.field === condition.field);
    if (index >= 0) {
      filters.value.splice(index, 1, condition);
    } else {
      filters.value.push(condition);
    }
    resetToFirst();
  };

  const removeFilter = (id: string) => {
    filters.value = filters.value.filter(item => item.id !== id);
    resetToFirst();
  };

  const clearQuery = () => {
    filters.value = [];
    keyword.value = '';
    sort.value = undefined;
    resetToFirst();
  };

  const setKeyword = (value: string) => {
    keyword.value = value;
    resetToFirst();
  };

  const setSort = (next?: GridSortState) => {
    sort.value = next;
    resetToFirst();
  };

  const setPage = (page: number, size?: number) => {
    if (size != null && size !== pageSize.value) {
      pageSize.value = size;
      pageNum.value = 1;
      return;
    }
    pageNum.value = page;
  };

  const replaceState = (next: Partial<GridQueryState> & { keyword?: string }) => {
    if (typeof next.pageSize === 'number' && next.pageSize > 0) {
      pageSize.value = next.pageSize;
    }
    if (typeof next.pageNum === 'number' && next.pageNum > 0) {
      pageNum.value = next.pageNum;
    }
    if (typeof next.keyword === 'string') {
      keyword.value = next.keyword;
    }
    if (next.filters) {
      filters.value = next.filters.map(item => ({
        ...item,
        value: Array.isArray(item.value) ? [...item.value] : item.value
      }));
    }
    if ('sort' in next) {
      sort.value = next.sort ? { ...next.sort } : undefined;
    }
  };

  return {
    pageNum,
    pageSize,
    keyword,
    filters,
    sort,
    state,
    nextRequestId,
    upsertFilter,
    removeFilter,
    clearQuery,
    setKeyword,
    setSort,
    setPage,
    replaceState
  };
}

/**
 * 连续筛选时丢弃过期响应，避免旧请求覆盖新结果。失败时不改筛选条件。
 */
export function useGridRequest<T>(fetcher: (state: GridQueryState) => Promise<{ rows: T[]; total: number }>) {
  const rows = ref([]) as Ref<T[]>;
  const total = ref(0);
  const loading = ref(false);
  let latest = 0;

  const load = async (state: GridQueryState) => {
    const requestId = ++latest;
    loading.value = true;
    try {
      const result = await fetcher(state);
      if (requestId !== latest) {
        return;
      }
      rows.value = result.rows || [];
      total.value = Number(result.total || 0);
    } catch {
      if (requestId !== latest) {
        return;
      }
    } finally {
      if (requestId === latest) {
        loading.value = false;
      }
    }
  };

  return { rows, total, loading, load };
}
