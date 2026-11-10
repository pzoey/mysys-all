<template>
  <div ref="rootRef" class="biz-data-grid">
    <div ref="toolbarRef">
    <GridToolbar
      :keyword="keyword"
      :placeholder="keywordPlaceholder"
      :filters="filters"
      :columns="columns"
      :hidden-fields="hiddenFields"
      @update:keyword="onKeywordInput"
      @search="commitKeyword"
      @edit="editFilter"
      @remove="removeCondition"
      @clear="clearAll"
      @refresh="emitQuery"
      @toggle-column="toggleColumn"
    />
    </div>

    <vxe-table
      ref="tableRef"
      class="biz-data-grid__table"
      border
      show-overflow
      :show-header-overflow="false"
      :height="tableHeight"
      :data="data"
      :loading="loading"
      :row-config="{ keyField: rowKey, isHover: true }"
      :checkbox-config="{ highlight: true }"
      :scroll-x="{ enabled: true, gt: 0 }"
      :scroll-y="{ enabled: true, gt: 0 }"
      @checkbox-change="emitSelection"
      @checkbox-all="emitSelection"
      @scroll="onTableScroll"
    >
      <vxe-column type="checkbox" width="48" align="center" fixed="left" />
      <template #empty>
        <el-empty description="暂无数据" :image-size="72" />
      </template>
      <vxe-column
        v-for="column in visibleColumns"
        :key="column.field"
        :field="column.field"
        :title="column.title"
        :width="column.width"
        :min-width="column.minWidth || 120"
        :align="column.align"
        :fixed="column.fixed"
        :show-overflow="column.showOverflow === false ? false : 'tooltip'"
        :show-header-overflow="false"
      >
        <template #header>
          <div class="biz-data-grid__header">
            <span
              class="biz-data-grid__title"
              :class="{ 'is-sortable': column.sortable }"
              @click.stop="column.sortable && cycleSort(column)"
            >{{ column.title }}</span>
            <button
              v-if="column.sortable"
              class="biz-data-grid__sort"
              :class="`is-${sortOrder(column) || 'none'}`"
              type="button"
              :title="sortLabel(column)"
              :aria-label="sortLabel(column)"
              @click.stop="cycleSort(column)"
            >
              <el-icon class="biz-data-grid__sort-up"><CaretTop /></el-icon>
              <el-icon class="biz-data-grid__sort-down"><CaretBottom /></el-icon>
            </button>
            <button
              v-if="column.filterable"
              :ref="el => setFilterAnchor(column, el)"
              class="biz-data-grid__icon biz-data-grid__filter"
              :class="{ 'is-active': hasFilter(column) }"
              type="button"
              title="筛选"
              aria-label="筛选"
              @click.stop="openFilter(column)"
            >
              <el-icon><Filter /></el-icon>
            </button>
          </div>
        </template>
        <template #default="{ row }">
          <slot :name="column.slot || column.field" :row="row">
            {{ displayCell(row, column.field) }}
          </slot>
        </template>
      </vxe-column>
      <vxe-column v-if="slots.actions" title="操作" :width="actionWidth" align="center" fixed="right">
        <template #default="{ row }">
          <slot name="actions" :row="row" />
        </template>
      </vxe-column>
    </vxe-table>

    <pagination
      v-if="total > 0"
      v-model:page="pageNum"
      v-model:limit="pageSize"
      :total="total"
      :auto-scroll="false"
      @pagination="onPagination"
    />

    <GridFilterPopover
      :visible="filterVisible"
      :anchor="activeAnchor"
      :column="activeColumn"
      :applied="activeCondition"
      @update:visible="filterVisible = $event"
      @apply="applyFilter"
    />
  </div>
</template>

<script setup lang="ts">
import { CaretBottom, CaretTop, Filter } from '@element-plus/icons-vue';
import type { VxeTableInstance } from 'vxe-table';
import cache from '@/plugins/cache';
import { useGridQuery } from '@/hooks/table/useGridQuery';
import { useTagsViewStore } from '@/store/modules/tagsView';
import { clearGridWorkspace, gridWorkspaceKey, readGridWorkspace, writeGridWorkspace } from '@/utils/gridWorkspace';
import GridFilterPopover from './components/GridFilterPopover.vue';
import GridToolbar from './components/GridToolbar.vue';
import type { BizGridColumn, GridFilterCondition, GridQueryPayload } from './types';

const props = withDefaults(
  defineProps<{
    columns: BizGridColumn[];
    data: Record<string, any>[];
    loading?: boolean;
    total?: number;
    rowKey?: string;
    columnStorageKey?: string;
    keywordPlaceholder?: string;
    actionWidth?: number | string;
    pageSize?: number;
  }>(),
  {
    loading: false,
    total: 0,
    rowKey: 'id',
    columnStorageKey: '',
    keywordPlaceholder: '搜索',
    actionWidth: 160,
    pageSize: 10
  }
);

const emit = defineEmits<{
  query: [state: GridQueryPayload];
  'selection-change': [rows: Record<string, any>[]];
}>();

const slots = useSlots();
const rootRef = ref<HTMLElement>();
const toolbarRef = ref<HTMLElement>();
const tableRef = ref<VxeTableInstance>();
const tableHeight = ref(420);
const filterVisible = ref(false);
const activeColumn = ref<BizGridColumn>();
const anchorMap = new Map<string, HTMLElement>();
const activeAnchor = ref<HTMLElement>();
const hiddenFields = ref<string[]>([]);
let keywordTimer = 0;

const route = useRoute();
const { pageNum, pageSize, keyword, filters, sort, state, nextRequestId, upsertFilter, removeFilter, clearQuery, setKeyword, setSort, setPage, replaceState } =
  useGridQuery({ pageSize: props.pageSize });

const workspaceKey = computed(() => gridWorkspaceKey(route.path, props.columnStorageKey));
const pendingScroll = ref<{ left: number; top: number } | null>(null);
let scrollLock = false;
let persistTimer = 0;
let workspaceAlive = true;
let persistReady = false;

const savedWorkspace = readGridWorkspace(workspaceKey.value);
if (savedWorkspace) {
  replaceState({
    pageNum: savedWorkspace.pageNum,
    pageSize: savedWorkspace.pageSize,
    keyword: savedWorkspace.keyword,
    filters: savedWorkspace.filters,
    sort: savedWorkspace.sort
  });
  if (savedWorkspace.scrollTop > 0 || savedWorkspace.scrollLeft > 0) {
    pendingScroll.value = { left: savedWorkspace.scrollLeft, top: savedWorkspace.scrollTop };
  }
}

const visibleColumns = computed(() => props.columns.filter(column => !hiddenFields.value.includes(column.field)));
const activeCondition = computed(() => {
  const field = activeColumn.value ? activeColumn.value.filterField || activeColumn.value.field : '';
  return filters.value.find(item => item.field === field);
});

const storageKey = computed(() => (props.columnStorageKey ? `biz-grid-columns:${props.columnStorageKey}` : ''));

const loadColumns = () => {
  if (!storageKey.value) {
    return;
  }
  const saved = cache.local.getJSON(storageKey.value);
  hiddenFields.value = Array.isArray(saved) ? saved.filter(item => typeof item === 'string') : [];
};

const saveColumns = () => {
  if (!storageKey.value) {
    return;
  }
  cache.local.setJSON(storageKey.value, hiddenFields.value);
};

const displayCell = (row: Record<string, any>, field: string) => {
  const value = row[field];
  return value == null || value === '' ? '-' : value;
};

const sortOrder = (column: BizGridColumn) => {
  const field = column.sortField || column.field;
  return sort.value?.field === field ? sort.value.order : undefined;
};

const sortLabel = (column: BizGridColumn) => {
  const order = sortOrder(column);
  if (order === 'asc') {
    return '升序，点击切换为降序';
  }
  if (order === 'desc') {
    return '降序，点击取消排序';
  }
  return '排序，点击切换为升序';
};

const hasFilter = (column: BizGridColumn) => {
  const field = column.filterField || column.field;
  return filters.value.some(item => item.field === field);
};

const setFilterAnchor = (column: BizGridColumn, el: unknown) => {
  const element = el instanceof HTMLElement ? el : (el as { $el?: HTMLElement } | null)?.$el;
  if (!element) {
    anchorMap.delete(column.field);
    return;
  }
  anchorMap.set(column.field, element);
};

const emitQuery = () => {
  emit('query', { ...state.value, filters: [...state.value.filters], requestId: nextRequestId() });
};

const emitSelection = () => {
  emit('selection-change', tableRef.value?.getCheckboxRecords() || []);
};

const openFilter = (column: BizGridColumn) => {
  if (filterVisible.value && activeColumn.value?.field === column.field) {
    filterVisible.value = false;
    return;
  }
  activeColumn.value = column;
  activeAnchor.value = anchorMap.get(column.field);
  filterVisible.value = true;
};

const editFilter = (condition: GridFilterCondition) => {
  const column = props.columns.find(item => (item.filterField || item.field) === condition.field);
  if (!column) {
    return;
  }
  openFilter(column);
};

const applyFilter = (condition: GridFilterCondition | null) => {
  if (!condition) {
    const field = activeColumn.value?.filterField || activeColumn.value?.field;
    const current = filters.value.find(item => item.field === field);
    if (current) {
      removeFilter(current.id);
      emitQuery();
    }
    return;
  }
  upsertFilter(condition);
  emitQuery();
};

const removeCondition = (condition: GridFilterCondition) => {
  removeFilter(condition.id);
  emitQuery();
};

const clearAll = () => {
  window.clearTimeout(keywordTimer);
  clearQuery();
  emitQuery();
};

const commitKeyword = () => {
  window.clearTimeout(keywordTimer);
  setKeyword(keyword.value);
  emitQuery();
};

const onKeywordInput = (value: string) => {
  keyword.value = value;
  window.clearTimeout(keywordTimer);
  keywordTimer = window.setTimeout(() => {
    setKeyword(keyword.value);
    emitQuery();
  }, 300);
};

const cycleSort = (column: BizGridColumn) => {
  const field = column.sortField || column.field;
  const current = sort.value?.field === field ? sort.value.order : undefined;
  if (!current) {
    setSort({ field, order: 'asc' });
  } else if (current === 'asc') {
    setSort({ field, order: 'desc' });
  } else {
    setSort(undefined);
  }
  emitQuery();
};

const onPagination = ({ page, limit }: { page: number; limit: number }) => {
  setPage(page, limit);
  emitQuery();
};

const toggleColumn = (field: string, visible: boolean) => {
  if (!visible && visibleColumns.value.length <= 1) {
    return;
  }
  if (visible) {
    hiddenFields.value = hiddenFields.value.filter(item => item !== field);
  } else if (!hiddenFields.value.includes(field)) {
    hiddenFields.value = [...hiddenFields.value, field];
  }
  saveColumns();
};

const measure = () => {
  const top = rootRef.value?.getBoundingClientRect().top ?? 160;
  const toolbarHeight = toolbarRef.value?.offsetHeight ?? 42;
  tableHeight.value = Math.max(260, Math.floor(window.innerHeight - top - toolbarHeight - 78));
};

const currentScroll = () => {
  const scroll = tableRef.value?.getScroll?.();
  return {
    left: Number(scroll?.scrollLeft || 0),
    top: Number(scroll?.scrollTop || 0)
  };
};

const persistWorkspace = () => {
  if (!workspaceAlive) {
    return;
  }
  const scroll = pendingScroll.value ?? currentScroll();
  writeGridWorkspace(workspaceKey.value, {
    pageNum: pageNum.value,
    pageSize: pageSize.value,
    keyword: keyword.value,
    filters: filters.value.map(item => ({
      ...item,
      value: Array.isArray(item.value) ? [...item.value] : item.value
    })),
    sort: sort.value ? { field: sort.value.field, order: sort.value.order } : undefined,
    scrollLeft: Math.max(0, Math.round(scroll.left)),
    scrollTop: Math.max(0, Math.round(scroll.top))
  });
};

const schedulePersist = () => {
  window.clearTimeout(persistTimer);
  persistTimer = window.setTimeout(persistWorkspace, 150);
};

const onTableScroll = () => {
  if (scrollLock || pendingScroll.value) {
    return;
  }
  schedulePersist();
};

const applyPendingScroll = async () => {
  const target = pendingScroll.value;
  const table = tableRef.value;
  if (!target || !table?.scrollTo) {
    return;
  }
  scrollLock = true;
  try {
    await nextTick();
    await table.scrollTo(target.left, target.top);
    const actual = table.getScroll?.();
    const missedTop = target.top > 20 && Number(actual?.scrollTop || 0) < target.top / 2;
    const missedLeft = target.left > 20 && Number(actual?.scrollLeft || 0) < target.left / 2;
    if (missedTop || missedLeft) {
      await new Promise(resolve => window.setTimeout(resolve, 50));
      await table.scrollTo(target.left, target.top);
    }
  } catch {
    // 行数不够或表格尚未完成布局时，保留已恢复的查询条件即可。
  } finally {
    pendingScroll.value = null;
    scrollLock = false;
    schedulePersist();
  }
};

watch(
  state,
  () => {
    if (!persistReady) {
      return;
    }
    pendingScroll.value = null;
    schedulePersist();
  },
  { deep: true }
);

watch(
  () => props.loading,
  loading => {
    if (!loading && pendingScroll.value) {
      void applyPendingScroll();
    }
  }
);

onMounted(() => {
  loadColumns();
  measure();
  window.addEventListener('resize', measure);
  window.addEventListener('beforeunload', persistWorkspace);
  persistReady = true;
  emitQuery();
});

onActivated(() => {
  nextTick(() => measure());
});

onBeforeUnmount(() => {
  workspaceAlive = false;
  window.clearTimeout(keywordTimer);
  window.clearTimeout(persistTimer);
  window.removeEventListener('resize', measure);
  window.removeEventListener('beforeunload', persistWorkspace);
  const stillOpen = useTagsViewStore().visitedViews.some(view => view.path === route.path);
  if (stillOpen) {
    workspaceAlive = true;
    persistWorkspace();
    workspaceAlive = false;
    return;
  }
  clearGridWorkspace(route.path);
});

defineExpose({ refresh: emitQuery, clear: clearAll });
</script>

<style lang="scss" scoped>
.biz-data-grid {
  padding: 12px;
  background: var(--app-surface-bg);
  border: 1px solid var(--app-surface-border);
  border-radius: 8px;
  color: var(--app-text-title);
}

.biz-data-grid__table {
  --vxe-ui-font-color: var(--el-text-color-regular);
  --vxe-ui-font-primary-color: var(--el-color-primary);
  --vxe-ui-layout-background-color: var(--app-surface-bg);
  --vxe-ui-table-header-background-color: var(--tableHeaderBg);
  --vxe-ui-table-header-font-color: var(--tableHeaderTextColor);
  --vxe-ui-table-footer-background-color: var(--app-surface-bg);
  --vxe-ui-table-border-color: var(--app-surface-border);
}

.biz-data-grid__table:deep(.vxe-table--header-wrapper),
.biz-data-grid__table:deep(.vxe-table--header) {
  background-color: var(--tableHeaderBg);
  color: var(--tableHeaderTextColor);
}

.biz-data-grid__table:deep(.vxe-header--column) {
  color: var(--tableHeaderTextColor);
}

.biz-data-grid__table:deep(.vxe-table--body-wrapper),
.biz-data-grid__table:deep(.vxe-table--empty-block),
.biz-data-grid__table:deep(.vxe-table--empty-placeholder) {
  background-color: var(--app-surface-bg);
  color: var(--el-text-color-regular);
}

.biz-data-grid__table:deep(.vxe-header--column .vxe-cell),
.biz-data-grid__table:deep(.vxe-header--column .vxe-cell--wrapper),
.biz-data-grid__table:deep(.vxe-header--column .vxe-cell--title) {
  overflow: visible;
}

.biz-data-grid__table:deep(.vxe-header--column .vxe-cell--wrapper) {
  display: flex;
  align-items: center;
  width: 100%;
  min-width: 0;
}

.biz-data-grid__table:deep(.vxe-header--column .vxe-cell--title) {
  flex: 1 1 auto;
  min-width: 0;
}

.biz-data-grid__header {
  display: flex;
  align-items: center;
  gap: 2px;
  width: 100%;
  min-width: 0;
}

.biz-data-grid__title {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.biz-data-grid__title.is-sortable {
  cursor: pointer;
}

.biz-data-grid__sort,
.biz-data-grid__icon {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  padding: 0;
  border: 0;
  border-radius: 4px;
  background: transparent;
  cursor: pointer;
}

.biz-data-grid__sort {
  flex-direction: column;
  width: 18px;
  height: 24px;
  color: var(--el-text-color-regular);
}

.biz-data-grid__sort .el-icon {
  width: 14px;
  height: 12px;
  font-size: 12px;
  line-height: 12px;
}

.biz-data-grid__sort.is-asc .biz-data-grid__sort-down,
.biz-data-grid__sort.is-desc .biz-data-grid__sort-up {
  color: var(--el-text-color-placeholder);
}

.biz-data-grid__sort.is-asc .biz-data-grid__sort-up,
.biz-data-grid__sort.is-desc .biz-data-grid__sort-down,
.biz-data-grid__sort:hover {
  color: var(--el-color-primary);
}

.biz-data-grid__icon {
  width: 22px;
  height: 22px;
  color: var(--el-text-color-secondary);
}

.biz-data-grid__icon.is-active,
.biz-data-grid__icon:hover {
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}
</style>
