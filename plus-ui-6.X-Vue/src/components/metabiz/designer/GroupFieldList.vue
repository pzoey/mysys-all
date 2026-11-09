<template>
  <draggable :list="items" item-key="fieldCode" group="fields" :disabled="disabled" class="field-drop" @change="sync">
    <template #item="{ element }">
      <div class="field-chip" @click.stop>
        <el-icon class="cursor-move"><Rank /></el-icon>
        <span>{{ labelOf(element.fieldCode) }}</span>
        <el-tag size="small" type="info">{{ element.fieldCode }}</el-tag>
        <el-select :model-value="spanOf(element.fieldCode)" size="small" style="width: 88px" :disabled="disabled" @change="(v) => setSpan(element.fieldCode, v)">
          <el-option :value="6" label="span 6" />
          <el-option :value="8" label="span 8" />
          <el-option :value="12" label="span 12" />
          <el-option :value="16" label="span 16" />
          <el-option :value="24" label="span 24" />
        </el-select>
        <el-select v-if="enableMode" :model-value="modeOf(element.fieldCode)" size="small" style="width: 108px" :disabled="disabled" @change="(v) => setMode(element.fieldCode, v)">
          <el-option value="hidden" label="hidden" />
          <el-option value="readonly" label="readonly" />
          <el-option value="editable" label="editable" />
        </el-select>
        <el-button link type="danger" :disabled="disabled" @click="remove(element.fieldCode)">移出</el-button>
      </div>
    </template>
  </draggable>
</template>
<script setup lang="ts">
import type { MetaLayoutGroup } from '@/api/metabiz/types';
import { Rank } from '@element-plus/icons-vue';
import draggable from 'vuedraggable';

const props = defineProps<{
  group: MetaLayoutGroup;
  disabled?: boolean;
  enableMode?: boolean;
  labelOf: (code: string) => string;
}>();
const emit = defineEmits<{ (e: 'changed'): void }>();

type Item = { fieldCode: string };
const items = ref<Item[]>([]);

const reload = () => {
  items.value = (props.group.fields || []).map((c) => ({ fieldCode: c }));
};
watch(() => props.group.fields, reload, { immediate: true, deep: true });

const sync = () => {
  const seen = new Set<string>();
  const next: Item[] = [];
  for (const it of items.value) {
    if (!it?.fieldCode || seen.has(it.fieldCode)) continue;
    seen.add(it.fieldCode);
    next.push(it);
  }
  items.value = next;
  props.group.fields = next.map((x) => x.fieldCode);
  props.group.fieldSpans = props.group.fieldSpans || {};
  emit('changed');
};
const remove = (code: string) => {
  items.value = items.value.filter((x) => x.fieldCode !== code);
  if (props.group.fieldSpans) delete props.group.fieldSpans[code];
  if (props.group.fieldModes) delete props.group.fieldModes[code];
  sync();
};
const spanOf = (code: string) => props.group.fieldSpans?.[code] ?? 12;
const setSpan = (code: string, v: number) => {
  props.group.fieldSpans = props.group.fieldSpans || {};
  props.group.fieldSpans[code] = v;
  emit('changed');
};
const modeOf = (code: string) => props.group.fieldModes?.[code] || 'editable';
const setMode = (code: string, v: string) => {
  props.group.fieldModes = props.group.fieldModes || {};
  props.group.fieldModes[code] = v as any;
  emit('changed');
};
</script>
<style scoped>
.field-drop {
  min-height: 44px; border: 1px dashed var(--el-border-color); border-radius: 4px; padding: 6px; background: var(--el-bg-color);
}
.field-chip {
  display: flex; align-items: center; gap: 6px; padding: 4px 6px; margin-bottom: 6px; border-radius: 4px; background: var(--el-fill-color);
}
.cursor-move { cursor: move; }
</style>
