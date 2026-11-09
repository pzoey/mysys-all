<template>
  <div>
    <el-alert v-if="staleFields.length" type="warning" :closable="false" class="mb-3" show-icon
      :title="'配置含失效字段（已跳过渲染）：' + staleFields.join(', ')" />
    <template v-for="block in visibleBlocks" :key="block.code || block.title">
      <el-card v-if="block.type !== 'relatedList'" shadow="never" class="mb-3">
        <template v-if="block.title" #header>{{ block.title }}</template>
        <el-tabs v-if="block.type === 'tabs' && block.tabs?.length" v-model="activeTab[block.code || 'main']">
          <el-tab-pane v-for="tab in block.tabs" :key="tab.code || tab.title" :label="tab.title || tab.code" :name="tab.code || tab.title">
            <div v-for="g in tab.groups || []" :key="g.code || g.title" class="mb-3">
              <div v-if="g.title" class="text-sm text-gray-500 mb-2">{{ g.title }}</div>
              <el-row :gutter="12">
                <el-col v-for="item in fieldsOf(g)" :key="item.field.fieldCode" :span="spanOf(item.field, g)">
                  <el-form-item :label="item.field.fieldLabel" :prop="item.field.fieldCode">
                    <template v-if="item.mode === 'readonly' && item.field.widget === 'metaPicker'">
                      <span>{{ form[item.field.fieldCode + 'Label'] ?? form[item.field.fieldCode] ?? '-' }}</span>
                    </template>
                    <MetaFieldWidget
                      v-else
                      v-model="form[item.field.fieldCode]"
                      :field="item.field"
                      :readonly="item.mode !== 'editable' || !canEdit(item.field)"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </el-tab-pane>
        </el-tabs>
        <template v-else>
          <div v-for="g in block.groups || defaultGroup(block)" :key="g.code || g.title" class="mb-3">
            <div v-if="g.title" class="text-sm text-gray-500 mb-2">{{ g.title }}</div>
            <el-row :gutter="12">
              <el-col v-for="item in fieldsOf(g)" :key="item.field.fieldCode" :span="spanOf(item.field, g)">
                <el-form-item :label="item.field.fieldLabel" :prop="item.field.fieldCode">
                  <template v-if="item.mode === 'readonly' && item.field.widget === 'metaPicker'">
                    <span>{{ form[item.field.fieldCode + 'Label'] ?? form[item.field.fieldCode] ?? '-' }}</span>
                  </template>
                  <MetaFieldWidget
                    v-else
                    v-model="form[item.field.fieldCode]"
                    :field="item.field"
                    :readonly="item.mode !== 'editable' || !canEdit(item.field)"
                  />
                </el-form-item>
              </el-col>
            </el-row>
          </div>
        </template>
      </el-card>
      <MetaRelatedList
        v-else-if="pkValue"
        :title="block.title || '关联'"
        :api-code="block.apiCode!"
        :foreign-field="block.foreignField!"
        :foreign-value="pkValue"
        :inline-edit="false"
      />
    </template>
  </div>
</template>
<script setup lang="ts">
import type { MetaField, MetaLayout, MetaLayoutBlock, MetaLayoutGroup } from '@/api/metabiz/types';
import MetaFieldWidget from './MetaFieldWidget.vue';
import MetaRelatedList from './MetaRelatedList.vue';

const props = defineProps<{
  layout: MetaLayout | null | undefined;
  fields: MetaField[];
  form: Record<string, any>;
  pkValue?: string | number | null;
  staleFields?: string[];
  /** fieldCode -> canEdit from server (permission) */
  fieldEditMap?: Record<string, boolean>;
}>();

const stale = computed(() => new Set(props.staleFields || []));
const activeTab = reactive<Record<string, string>>({});
const fieldMap = computed(() => {
  const m: Record<string, MetaField> = {};
  for (const f of props.fields || []) m[f.fieldCode] = f;
  return m;
});
const visibleBlocks = computed(() => props.layout?.blocks || []);

type Item = { field: MetaField; mode: 'hidden' | 'readonly' | 'editable' };
const modeOf = (g: MetaLayoutGroup, code: string): Item['mode'] => {
  const m = (g.fieldModes?.[code] as any) || 'readonly';
  if (m === 'hidden' || m === 'editable' || m === 'readonly') return m;
  return 'readonly';
};
const fieldsOf = (g: MetaLayoutGroup): Item[] => {
  const out: Item[] = [];
  for (const c of g.fields || []) {
    if (stale.value.has(c)) continue;
    const f = fieldMap.value[c];
    if (!f) continue;
    const mode = modeOf(g, c);
    if (mode === 'hidden') continue;
    out.push({ field: f, mode });
  }
  return out;
};
const defaultGroup = (block: MetaLayoutBlock): MetaLayoutGroup[] => {
  if (block.fields?.length) return [{ fields: block.fields }];
  return [];
};
const spanOf = (f: MetaField, g?: MetaLayoutGroup) => {
  const fromLayout = g?.fieldSpans?.[f.fieldCode];
  if (fromLayout) return fromLayout;
  return f.widget === 'textarea' || (f.widget || '').startsWith('slot:') ? 24 : 12;
};
const canEdit = (f: MetaField) => {
  if (props.fieldEditMap && props.fieldEditMap[f.fieldCode] === false) return false;
  return true;
};
watch(
  visibleBlocks,
  (bs) => {
    for (const b of bs || []) {
      const key = b.code || 'main';
      if (b.tabs?.length && !activeTab[key]) activeTab[key] = b.tabs[0].code || b.tabs[0].title || '0';
    }
  },
  { immediate: true, deep: true }
);

/** 收集可回写字段 */
const collectEditable = () => {
  const codes = new Set<string>();
  const walk = (blocks: MetaLayoutBlock[]) => {
    for (const b of blocks || []) {
      if (b.type === 'relatedList') continue;
      const groups = [...(b.groups || []), ...(b.tabs || []).flatMap((t) => t.groups || [])];
      if (b.fields?.length) groups.push({ fields: b.fields });
      for (const g of groups) {
        for (const c of g.fields || []) {
          if (stale.value.has(c)) continue;
          if (modeOf(g, c) === 'editable' && canEdit(fieldMap.value[c] || ({ fieldCode: c } as any))) {
            codes.add(c);
          }
        }
      }
    }
  };
  walk(visibleBlocks.value);
  return [...codes];
};
defineExpose({ collectEditable });
</script>
