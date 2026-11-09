<template>
  <div v-if="blocks.length">
    <template v-for="block in blocks" :key="block.code || block.title">
      <el-card v-if="block.type !== 'relatedList'" shadow="never" class="mb-3">
        <template v-if="block.title" #header>{{ block.title }}</template>
        <el-tabs v-if="block.type === 'tabs' && block.tabs?.length" v-model="activeTab[block.code || 'main']">
          <el-tab-pane v-for="tab in block.tabs" :key="tab.code || tab.title" :label="tab.title || tab.code" :name="tab.code || tab.title">
            <div v-for="g in tab.groups || []" :key="g.code || g.title" class="mb-3">
              <div v-if="g.title" class="text-sm text-gray-500 mb-2">{{ g.title }}</div>
              <el-row :gutter="12">
                <el-col v-for="f in fieldsOf(g)" :key="f.fieldCode" :span="spanOf(f, g)">
                  <el-form-item :label="f.fieldLabel" :prop="f.fieldCode">
                    <MetaFieldWidget v-model="form[f.fieldCode]" :field="f" :readonly="readonly" />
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
              <el-col v-for="f in fieldsOf(g)" :key="f.fieldCode" :span="spanOf(f, g)">
                <el-form-item :label="f.fieldLabel" :prop="f.fieldCode">
                  <MetaFieldWidget v-model="form[f.fieldCode]" :field="f" :readonly="readonly" />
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
        :inline-edit="readonly ? false : !!block.inlineEdit"
      />
    </template>
  </div>
  <el-row v-else :gutter="12">
    <el-col v-for="f in flatFields" :key="f.fieldCode" :span="spanOf(f)">
      <el-form-item :label="f.fieldLabel" :prop="f.fieldCode">
        <MetaFieldWidget v-model="form[f.fieldCode]" :field="f" :readonly="readonly" />
      </el-form-item>
    </el-col>
  </el-row>
</template>
<script setup lang="ts">
import type { MetaDef, MetaField, MetaLayoutBlock, MetaLayoutGroup } from '@/api/metabiz/types';
import MetaFieldWidget from './MetaFieldWidget.vue';
import MetaRelatedList from './MetaRelatedList.vue';

const props = withDefaults(
  defineProps<{
    meta: MetaDef;
    form: Record<string, any>;
    pkValue?: string | number | null;
    /** form=编辑布局；detail=详情布局（缺省回退 form） */
    viewType?: 'form' | 'detail';
    readonly?: boolean;
  }>(),
  { viewType: 'form', readonly: false }
);

const activeTab = reactive<Record<string, string>>({});
const resolvedLayout = computed(() => {
  const views = props.meta.views || {};
  if (props.viewType === 'detail') {
    return views.detail?.layout || views.defaultDetail?.layout || views.form?.layout || views.defaultForm?.layout || null;
  }
  return views.form?.layout || views.defaultForm?.layout || null;
});
const blocks = computed<MetaLayoutBlock[]>(() => resolvedLayout.value?.blocks || []);
const fieldMap = computed(() => {
  const m: Record<string, MetaField> = {};
  for (const f of props.meta.fields || []) m[f.fieldCode] = f;
  return m;
});
const flatFields = computed(() => (props.meta.fields || []).filter((f) => f.formShow));

const fieldsOf = (g: MetaLayoutGroup) => {
  const codes = g.fields || [];
  return codes.map((c) => fieldMap.value[c]).filter((f) => f && f.formShow);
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

watch(
  blocks,
  (bs) => {
    for (const b of bs || []) {
      const key = b.code || 'main';
      if (b.tabs?.length && !activeTab[key]) activeTab[key] = b.tabs[0].code || b.tabs[0].title || '0';
    }
  },
  { immediate: true, deep: true }
);
</script>
