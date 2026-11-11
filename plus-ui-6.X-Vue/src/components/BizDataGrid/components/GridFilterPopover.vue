<template>
  <el-popover
    :visible="visible"
    virtual-triggering
    :virtual-ref="anchor"
    placement="bottom-start"
    :width="320"
    :teleported="true"
    popper-class="biz-grid-filter-popper"
    :popper-style="{ zIndex: FILTER_POPPER_Z_INDEX }"
  >
    <div class="grid-filter-panel" @mousedown.stop>
      <template v-if="column?.filterType === 'text'">
        <el-select
          v-model="draftOperator"
          class="grid-filter-panel__operator"
          teleported
          popper-class="biz-grid-filter-select"
          :popper-style="{ zIndex: FILTER_DROPDOWN_Z_INDEX }"
        >
          <el-option v-for="item in operatorOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-input v-model="draftText" clearable placeholder="请输入" @keyup.enter="apply" />
      </template>
      <template v-else>
        <el-input v-model="optionKeyword" clearable placeholder="搜索选项" class="grid-filter-panel__search" />
        <el-checkbox-group v-if="multiple" v-model="draftValues" class="grid-filter-panel__options">
          <el-checkbox v-for="item in filteredOptions" :key="String(item.value)" :value="item.value">
            {{ item.label }}
          </el-checkbox>
        </el-checkbox-group>
        <el-radio-group v-else v-model="draftSingle" class="grid-filter-panel__options">
          <el-radio v-for="item in filteredOptions" :key="String(item.value)" :value="item.value">
            {{ item.label }}
          </el-radio>
        </el-radio-group>
        <el-empty v-if="!filteredOptions.length" :image-size="48" description="没有匹配的选项" />
      </template>
      <div class="grid-filter-panel__actions">
        <el-button @click="cancel">取消</el-button>
        <el-button type="primary" @click="apply">确定</el-button>
      </div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { TEXT_OPERATOR_OPTIONS, buildDisplayValue } from '../filterTypes';
import type { BizGridColumn, GridFilterCondition, GridTextOperator } from '../types';

const FILTER_POPPER_Z_INDEX = 1000002;
const FILTER_DROPDOWN_Z_INDEX = 1000003;

const props = defineProps<{
  visible: boolean;
  anchor?: HTMLElement;
  column?: BizGridColumn;
  applied?: GridFilterCondition;
}>();

const emit = defineEmits<{
  'update:visible': [value: boolean];
  apply: [condition: GridFilterCondition | null];
}>();

const draftOperator = ref<GridTextOperator>('contains');
const draftText = ref('');
const draftValues = ref<Array<string | number>>([]);
const draftSingle = ref<string | number>();
const optionKeyword = ref('');

const multiple = computed(() => {
  if (typeof props.column?.multiple === 'boolean') {
    return props.column.multiple;
  }
  return props.column?.filterType === 'enum';
});
const operatorOptions = computed(() => {
  const allowed = props.column?.operators?.length ? props.column.operators : (['contains', 'eq'] as GridTextOperator[]);
  return TEXT_OPERATOR_OPTIONS.filter(item => allowed.includes(item.value));
});
const filteredOptions = computed(() => {
  const keyword = optionKeyword.value.trim().toLowerCase();
  const options = props.column?.options || [];
  if (!keyword) {
    return options;
  }
  return options.filter(item => item.label.toLowerCase().includes(keyword));
});

const resetDraft = () => {
  const applied = props.applied;
  optionKeyword.value = '';
  if (props.column?.filterType === 'text') {
    draftOperator.value = applied?.operator === 'eq' ? 'eq' : 'contains';
    draftText.value = applied ? String(applied.value ?? '') : '';
    return;
  }
  if (multiple.value) {
    draftValues.value = Array.isArray(applied?.value) ? [...applied.value] : [];
    return;
  }
  draftSingle.value = applied && !Array.isArray(applied.value) ? (applied.value as string | number) : undefined;
};

watch(
  () => [props.visible, props.column?.field, props.applied] as const,
  ([open]) => {
    if (open) {
      resetDraft();
    }
  }
);

const close = () => {
  emit('update:visible', false);
};

const cancel = () => {
  close();
};

const apply = () => {
  const column = props.column;
  if (!column) {
    close();
    return;
  }
  const field = column.filterField || column.field;
  if (column.filterType === 'text') {
    const text = draftText.value.trim();
    if (!text) {
      emit('apply', null);
      close();
      return;
    }
    emit('apply', {
      id: field,
      field,
      fieldLabel: column.title,
      operator: draftOperator.value,
      value: text,
      displayValue: buildDisplayValue('text', draftOperator.value, text)
    });
    close();
    return;
  }
  if (multiple.value) {
    if (!draftValues.value.length) {
      emit('apply', null);
      close();
      return;
    }
    emit('apply', {
      id: field,
      field,
      fieldLabel: column.title,
      operator: 'in',
      value: [...draftValues.value],
      displayValue: buildDisplayValue('enum', 'in', draftValues.value, column.options)
    });
    close();
    return;
  }
  if (draftSingle.value == null || draftSingle.value === '') {
    emit('apply', null);
    close();
    return;
  }
  emit('apply', {
    id: field,
    field,
    fieldLabel: column.title,
    operator: 'eq',
    value: draftSingle.value,
    displayValue: buildDisplayValue('remote', 'eq', draftSingle.value, column.options)
  });
  close();
};

const eventElement = (target: EventTarget | null) => {
  if (target instanceof Element) {
    return target;
  }
  if (target instanceof Node) {
    return target.parentElement;
  }
  return null;
};

const onDocumentPointer = (event: Event) => {
  if (!props.visible) {
    return;
  }
  const element = eventElement(event.target);
  if (!element) {
    return;
  }
  if (props.anchor?.contains(element)) {
    return;
  }
  if (element.closest('.biz-grid-filter-popper, .biz-grid-filter-select')) {
    return;
  }
  close();
};

onMounted(() => {
  document.addEventListener('mousedown', onDocumentPointer);
});

onBeforeUnmount(() => {
  document.removeEventListener('mousedown', onDocumentPointer);
});
</script>

<style lang="scss" scoped>
.grid-filter-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.grid-filter-panel__operator,
.grid-filter-panel__search {
  width: 100%;
}

.grid-filter-panel__options {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  max-height: 220px;
  overflow: auto;
}

.grid-filter-panel__actions {
  display: flex;
  justify-content: flex-end;
}
</style>

<style lang="scss">
.biz-grid-filter-popper.el-popper {
  overflow: visible;
}

.biz-grid-filter-select.el-popper {
  z-index: 1000003 !important;
}
</style>
