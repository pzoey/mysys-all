<template>
  <div class="p-2" v-loading="booting">
    <el-card v-if="meta" shadow="hover" class="mb-[10px]">
      <el-form :inline="true" :model="query">
        <el-form-item v-for="f in searchFields" :key="f.fieldCode" :label="f.fieldLabel">
          <MetaPicker v-if="f.widget === 'metaPicker'" v-model="query[f.fieldCode]" :api-code="f.refApiCode!" :label-field="f.refLabelField" />
          <el-select v-else-if="f.widget === 'radio'" v-model="query[f.fieldCode]" clearable style="width: 140px">
            <el-option v-for="o in optionsOf(f)" :key="o.v" :label="o.l" :value="o.v" />
          </el-select>
          <el-input v-else v-model="query[f.fieldCode]" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-card v-if="meta" shadow="hover">
      <template #header>
        <el-button v-hasPermi="[perm('add')]" type="primary" plain icon="Plus" @click="formHost?.openCreate()">新增</el-button>
        <el-button v-hasPermi="[perm('remove')]" type="danger" plain icon="Delete" :disabled="!ids.length" @click="handleDelete()">删除</el-button>
      </template>
      <el-table v-loading="loading" border :data="rows" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column v-for="f in listFields" :key="f.fieldCode" :prop="f.fieldCode" :label="f.fieldLabel" min-width="120" show-overflow-tooltip />
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="[perm('edit')]" link type="primary" icon="Edit" @click="formHost?.openEdit(row[meta!.pkField])" />
            <el-button v-hasPermi="[perm('remove')]" link type="primary" icon="Delete" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="pageNum" v-model:limit="pageSize" :total="total" @pagination="getList" />
    </el-card>
    <MetaFormHost v-if="meta" ref="formHost" :meta="meta" :title="meta.objectName" @success="getList" />
  </div>
</template>
<script setup lang="ts">
import { delMetaRow, getMeta, queryMeta } from '@/api/metabiz';
import type { MetaDef, MetaField } from '@/api/metabiz/types';
import MetaFormHost from './MetaFormHost.vue';
import MetaPicker from './MetaPicker.vue';
const props = defineProps<{ apiCode: string }>();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const booting = ref(true);
const loading = ref(false);
const meta = ref<MetaDef>();
const rows = ref<any[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const query = reactive<Record<string, any>>({});
const ids = ref<Array<string | number>>([]);
const formHost = ref<InstanceType<typeof MetaFormHost>>();
const searchFields = computed(() => (meta.value?.fields || []).filter((f) => f.searchable));
const listFields = computed(() => (meta.value?.fields || []).filter((f) => f.listShow));
const perm = (a: string) => `metabiz:${props.apiCode}:${a}`;
const optionsOf = (f: MetaField) => {
  try { return (f.extJson ? JSON.parse(f.extJson) : {}).options || [{ l: '正常', v: '0' }, { l: '停用', v: '1' }]; }
  catch { return [{ l: '正常', v: '0' }, { l: '停用', v: '1' }]; }
};
const buildFilters = () =>
  Object.entries(query)
    .filter(([, v]) => v !== undefined && v !== null && String(v) !== '')
    .map(([field, value]) => {
      const f = meta.value?.fields.find((x) => x.fieldCode === field);
      const op = f?.widget === 'metaPicker' || f?.widget === 'radio' ? 'eq' : 'like';
      return { field, op, value };
    });
const getList = async () => {
  if (!meta.value) return;
  loading.value = true;
  try {
    const res = await queryMeta(props.apiCode, { filters: buildFilters(), pageNum: pageNum.value, pageSize: pageSize.value });
    rows.value = res.data.rows || [];
    total.value = res.data.total || 0;
  } finally {
    loading.value = false;
  }
};
const handleQuery = () => { pageNum.value = 1; getList(); };
const resetQuery = () => { Object.keys(query).forEach((k) => delete query[k]); handleQuery(); };
const onSel = (sel: any[]) => { ids.value = sel.map((r) => r[meta.value!.pkField]); };
const handleDelete = async (row?: any) => {
  const delIds = row ? [row[meta.value!.pkField]] : ids.value;
  await proxy?.$modal.confirm('确认删除？');
  await delMetaRow(props.apiCode, delIds as any);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};
const boot = async () => {
  booting.value = true;
  try {
    const res = await getMeta(props.apiCode);
    meta.value = res.data;
    await getList();
  } finally {
    booting.value = false;
  }
};
watch(() => props.apiCode, boot, { immediate: true });
</script>
