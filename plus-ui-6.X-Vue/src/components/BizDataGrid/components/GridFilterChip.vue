<template>
  <button class="grid-filter-chip" type="button" @click="emit('edit')">
    <span class="grid-filter-chip__text">{{ condition.fieldLabel }}：{{ condition.displayValue }}</span>
    <el-icon class="grid-filter-chip__close" @click.stop="emit('remove')"><Close /></el-icon>
  </button>
</template>

<script setup lang="ts">
import { Close } from '@element-plus/icons-vue';
import type { GridFilterCondition } from '../types';

defineProps<{
  condition: GridFilterCondition;
}>();

const emit = defineEmits<{
  edit: [];
  remove: [];
}>();
</script>

<style lang="scss" scoped>
.grid-filter-chip {
  display: inline-flex;
  align-items: center;
  max-width: 280px;
  height: var(--biz-grid-chip-height, 26px);
  padding: 0 6px 0 8px;
  border: 1px solid var(--el-color-primary-light-5);
  border-radius: 999px;
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
  cursor: pointer;
  font-size: var(--biz-grid-font-size, 12px);
}

.grid-filter-chip__text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.grid-filter-chip__close {
  margin-left: 4px;
  border-radius: 50%;
}

.grid-filter-chip__close:hover {
  background: var(--el-color-primary-light-7);
}
</style>
