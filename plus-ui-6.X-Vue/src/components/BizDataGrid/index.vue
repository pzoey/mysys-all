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
      :height="tableHeight"
      :data="data"
      :loading="loading"
      :row-config="{ keyField: rowKey, isHover: true }"
      :checkbox-config="{ highlight: true }"
      :scroll-x="{ enabled: true, gt: 0 }"
      :scroll-y="{ enabled: true, gt: 0 }"
      @checkbox-change="emitSelection"
      @checkbox-all="emitSelection"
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
      >
        <template #header>
          <div class="biz-data-grid__header">
            <span class="biz-data-grid__title">{{ column.title }}</span>
            <button
              v-if="column.sortable"
              class="biz-data-grid__icon"
              :class="{ 'is-active': sort?.field === (column.sortField || column.field) }"
              type="button"
              title="排序"
              @click.stop="cycleSort(column)"
            >
              <el-icon v-if="sortOrder(column) === 'asc'"><CaretTop /></el-icon>
              <el-icon v-else-if="sortOrder(column) === 'desc'"><CaretBottom /></el-icon>
              <el-icon v-else><DCaret /></el-icon>
            </button>
            <button
              v-if="column.filterable"
              :ref="el => setFilterAnchor(column, el)"
              class="biz-data-grid__icon"
              :class="{ 'is-active': hasFilter(column) }"
              type="button"
              title="筛选"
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
      v-show="total > 0"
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
import { CaretBottom, CaretTop, DCaret, Filter } from '@element-plus/icons-vue';
import type { VxeTableInstance } from 'vxe-table';
import cache from '@/plugins/cache';
import { useGridQuery } from '@/hooks/table/useGridQuery';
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

const { pageNum, pageSize, keyword, filters, sort, state, nextRequestId, upsertFilter, removeFilter, clearQuery, setKeyword, setSort, setPage } =
  useGridQuery({ pageSize: props.pageSize });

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

onMounted(() => {
  loadColumns();
  measure();
  window.addEventListener('resize', measure);
  emitQuery();
});

onActivated(() => {
  nextTick(() => measure());
});

onBeforeUnmount(() => {
  window.clearTimeout(keywordTimer);
  window.removeEventListener('resize', measure);
});

defineExpose({ refresh: emitQuery, clear: clearAll });
</script>

<style lang="scss" scoped>
.biz-data-grid {
  padding: 12px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
}

.biz-data-grid__header {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  max-width: 100%;
}

.biz-data-grid__title {
  overflow: hidden;
  text-overflow: ellipsis;
}

.biz-data-grid__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  padding: 0;
  border: 0;
  border-radius: 4px;
  background: transparent;
  color: var(--el-text-color-secondary);
  cursor: pointer;
}

.biz-data-grid__icon.is-active,
.biz-data-grid__icon:hover {
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
}
</style>
