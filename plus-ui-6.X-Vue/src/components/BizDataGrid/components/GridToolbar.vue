<template>
  <div class="grid-toolbar">
    <el-input
      v-if="showKeyword"
      :model-value="keyword"
      class="grid-toolbar__search"
      clearable
      :placeholder="placeholder"
      @update:model-value="value => emit('update:keyword', value)"
      @keyup.enter="emit('search')"
      @clear="emit('search')"
    >
      <template #prefix>
        <el-icon><Search /></el-icon>
      </template>
    </el-input>

    <div class="grid-toolbar__chips">
      <GridFilterChip
        v-for="item in filters"
        :key="item.id"
        :condition="item"
        @edit="emit('edit', item)"
        @remove="emit('remove', item)"
      />
      <el-button v-if="filters.length || keyword" link type="primary" @click="emit('clear')">清除全部筛选</el-button>
    </div>

    <div class="grid-toolbar__actions">
      <el-tooltip content="刷新" placement="top">
        <el-button circle @click="emit('refresh')">
          <el-icon><Refresh /></el-icon>
        </el-button>
      </el-tooltip>
      <el-popover placement="bottom-end" trigger="click" :width="220" teleported>
        <template #reference>
          <el-button circle>
            <el-icon><Setting /></el-icon>
          </el-button>
        </template>
        <div class="grid-toolbar__columns">
          <div class="grid-toolbar__columns-title">显示列</div>
          <el-checkbox
            v-for="column in columns"
            :key="column.field"
            :model-value="!hiddenFields.includes(column.field)"
            @change="value => emit('toggle-column', column.field, Boolean(value))"
          >
            {{ column.title }}
          </el-checkbox>
        </div>
      </el-popover>
    </div>
  </div>
</template>

<script setup lang="ts">
import { Refresh, Search, Setting } from '@element-plus/icons-vue';
import type { BizGridColumn, GridFilterCondition } from '../types';
import GridFilterChip from './GridFilterChip.vue';

withDefaults(
  defineProps<{
    keyword: string;
    placeholder: string;
    showKeyword?: boolean;
    filters: GridFilterCondition[];
    columns: BizGridColumn[];
    hiddenFields: string[];
  }>(),
  { showKeyword: true }
);

const emit = defineEmits<{
  'update:keyword': [value: string];
  search: [];
  edit: [condition: GridFilterCondition];
  remove: [condition: GridFilterCondition];
  clear: [];
  refresh: [];
  'toggle-column': [field: string, visible: boolean];
}>();
</script>

<style lang="scss" scoped>
.grid-toolbar {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 10px;
}

.grid-toolbar__search {
  width: var(--biz-grid-search-width, 260px);
  flex: 0 0 auto;
}

.grid-toolbar__chips {
  display: flex;
  flex: 1;
  flex-wrap: wrap;
  gap: 6px;
  min-width: 0;
  align-items: center;
}

.grid-toolbar__actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.grid-toolbar__columns {
  display: flex;
  flex-direction: column;
  gap: 6px;
  max-height: 280px;
  overflow: auto;
}

.grid-toolbar__columns-title {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
