<template>
  <el-card shadow="never" class="mb-3">
    <template #header>
      <div class="flex items-center justify-between">
        <span>{{ title }}</span>
        <el-button v-if="inlineEdit" type="primary" link icon="Plus" @click="addRow">新增行</el-button>
      </div>
    </template>
    <el-table v-loading="loading" :data="rows" border size="small">
      <el-table-column v-for="f in listFields" :key="f.fieldCode" :label="f.fieldLabel" min-width="120">
        <template #default="{ row }">
          <template v-if="inlineEdit && !f.readonly">
            <MetaFieldWidget v-model="row[f.fieldCode]" :field="f" />
          </template>
          <template v-else>
            <span v-if="f.widget === 'metaPicker'">{{ row[f.fieldCode + 'Label'] || row[f.fieldCode] || '-' }}</span>
            <span v-else>{{ row[f.fieldCode] ?? '-' }}</span>
          </template>
        </template>
      </el-table-column>
      <el-table-column v-if="inlineEdit" label="操作" width="140" fixed="right" align="center">
        <template #default="{ row, $index }">
          <el-button link type="primary" @click="saveRow(row)">保存</el-button>
          <el-button link type="danger" @click="removeRow(row, $index)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
<script setup lang="ts">
import { createMetaRow, delMetaRow, getMeta, queryMeta, updateMetaRow } from '@/api/metabiz';
import { getMetaCached } from '@/api/metabiz/metaCache';
import type { MetaDef, MetaField } from '@/api/metabiz/types';
import MetaFieldWidget from './MetaFieldWidget.vue';

const props = defineProps<{
  title: string;
  apiCode: string;
  foreignField: string;
  foreignValue: string | number;
  inlineEdit?: boolean;
}>();

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const loading = ref(false);
const rows = ref<any[]>([]);
const relMeta = ref<MetaDef>();
const listFields = computed(() => (relMeta.value?.fields || []).filter((f) => f.listShow || f.formShow).slice(0, 8));

const load = async () => {
  if (!props.foreignValue && props.foreignValue !== 0) {
    rows.value = [];
    return;
  }
  loading.value = true;
  try {
    if (!relMeta.value) relMeta.value = await getMetaCached(props.apiCode);
    const res = await queryMeta(props.apiCode, {
      filters: [{ field: props.foreignField, op: 'eq', value: props.foreignValue }],
      pageNum: 1,
      pageSize: 100
    });
    rows.value = (res.data.rows || []).map((r: any) => ({ ...r }));
  } finally {
    loading.value = false;
  }
};

const addRow = () => {
  if (!relMeta.value) return;
  const row: Record<string, any> = { [props.foreignField]: props.foreignValue };
  for (const f of relMeta.value.fields) {
    if (f.defaultValue != null) row[f.fieldCode] = f.defaultValue;
  }
  rows.value.unshift(row);
};

const saveRow = async (row: any) => {
  row[props.foreignField] = props.foreignValue;
  const pk = relMeta.value!.pkField;
  try {
    if (row[pk]) await updateMetaRow(props.apiCode, row);
    else {
      const id = await createMetaRow(props.apiCode, row);
      row[pk] = (id as any)?.data ?? id;
    }
    proxy?.$modal.msgSuccess('已保存');
    await load();
  } catch (e: any) {
    // bomGuard 等校验错误走全局提示
  }
};

const removeRow = async (row: any, index: number) => {
  const pk = relMeta.value!.pkField;
  if (!row[pk]) {
    rows.value.splice(index, 1);
    return;
  }
  await proxy?.$modal.confirm('确认删除该行？');
  await delMetaRow(props.apiCode, row[pk]);
  proxy?.$modal.msgSuccess('已删除');
  await load();
};

watch(
  () => [props.apiCode, props.foreignField, props.foreignValue],
  () => load(),
  { immediate: true }
);
</script>
