<template>
  <div class="p-2" v-loading="booting">
    <el-card v-if="meta" shadow="hover" class="mb-[10px]">
      <el-form :inline="true" :model="query">
        <el-form-item v-for="f in searchFields" :key="f.fieldCode" :label="f.fieldLabel">
          <MetaPicker v-if="f.widget === 'metaPicker'" v-model="query[f.fieldCode]" :api-code="f.refApiCode!" :label-field="f.refLabelField" />
          <el-select v-else-if="f.widget === 'radio'" v-model="query[f.fieldCode]" clearable style="width: 140px">
            <el-option v-for="o in optionsOf(f)" :key="o.v" :label="o.l" :value="o.v" />
          </el-select>
          <el-input v-else v-model="query[f.fieldCode]" clearable style="width: 200px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card v-if="meta" shadow="hover">
      <template #header>
        <el-row :gutter="10">
          <el-col :span="1.5">
            <el-button v-hasPermi="[perm('add')]" type="primary" plain icon="Plus" @click="formHost?.openCreate()">新增</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="[perm('remove')]" type="danger" plain icon="Delete" :disabled="!ids.length" @click="handleDelete()">删除</el-button>
          </el-col>
        </el-row>
      </template>
      <el-table v-loading="loading" border :data="rows" @selection-change="onSel">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column v-for="f in listFields" :key="f.fieldCode" :label="f.fieldLabel" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <template v-if="f.widget === 'metaPicker'">
              {{ row[f.fieldCode + 'Label'] || row[f.fieldCode] || '-' }}
            </template>
            <template v-else-if="f.fieldCode === 'coverOssId' && row.coverOssId">
              <MetaCoverThumb :oss-id="row.coverOssId" />
            </template>
            <template v-else>{{ row[f.fieldCode] ?? '-' }}</template>
          </template>
        </el-table-column>
        <el-table-column label="操作" :width="opsWidth" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="[perm('query')]" link type="primary" icon="View" @click="formHost?.openDetail(row[meta!.pkField])">详情</el-button>
            <el-button v-hasPermi="[perm('edit')]" link type="primary" icon="Edit" @click="formHost?.openEdit(row[meta!.pkField])" />
            <el-button
              v-for="a in workflowActions"
              :key="a.actionCode"
              v-hasPermi="[perm(a.permSuffix || 'edit')]"
              link
              type="warning"
              @click="runAction(a, row)"
            >{{ a.actionName || a.actionCode }}</el-button>
            <el-button v-hasPermi="[perm('remove')]" link type="primary" icon="Delete" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="pageNum" v-model:limit="pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-empty v-else-if="!booting" description="未加载到元对象定义" />
    <MetaFormHost v-if="meta" ref="formHost" :meta="meta" :title="meta.objectName" @success="getList" />
  </div>
</template>
<script setup lang="ts">
import { delMetaRow, queryMeta, runMetaAction } from '@/api/metabiz';
import { getMetaCached } from '@/api/metabiz/metaCache';
import type { MetaDef, MetaField } from '@/api/metabiz/types';
import MetaFormHost from './MetaFormHost.vue';
import MetaPicker from './MetaPicker.vue';
import MetaCoverThumb from './MetaCoverThumb.vue';

const props = defineProps<{ apiCode: string }>();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const booting = ref(false);
const loading = ref(false);
const meta = ref<MetaDef>();
const rows = ref<any[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const query = reactive<Record<string, any>>({});
const ids = ref<Array<string | number>>([]);
const formHost = ref<InstanceType<typeof MetaFormHost>>();

let bootSeq = 0;
let bootInflight: Promise<void> | null = null;
let bootInflightCode = '';

const searchFields = computed(() => (meta.value?.fields || []).filter((f) => f.searchable));
const listFields = computed(() => {
  const cols = meta.value?.views?.list?.layout?.columns || meta.value?.views?.defaultList?.layout?.columns;
  const all = (meta.value?.fields || []).filter((f) => f.listShow);
  if (!cols?.length) return all;
  const map = Object.fromEntries(all.map((f) => [f.fieldCode, f]));
  return cols.map((c) => map[c]).filter(Boolean) as MetaField[];
});
const perm = (a: string) => `metabiz:${props.apiCode}:${a}`;
const workflowActions = computed(() =>
  (meta.value?.actions || []).filter((a) => a.handlerKey === 'workflowSubmit')
);
const opsWidth = computed(() => 200 + Math.min(workflowActions.value.length, 3) * 72);

const runAction = async (a: any, row: any) => {
  if (!meta.value) return;
  await proxy?.$modal.confirm(`确认执行【${a.actionName || a.actionCode}】？`);
  await runMetaAction(props.apiCode, a.actionCode, { id: row[meta.value.pkField], params: {} });
  proxy?.$modal.msgSuccess('已提交');
  await getList();
};

const optionsOf = (f: MetaField) => {
  try {
    return (f.extJson ? JSON.parse(f.extJson) : {}).options || [
      { l: '正常', v: '0' },
      { l: '停用', v: '1' }
    ];
  } catch {
    return [
      { l: '正常', v: '0' },
      { l: '停用', v: '1' }
    ];
  }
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
  if (!meta.value || !props.apiCode) return;
  loading.value = true;
  try {
    const res = await queryMeta(props.apiCode, {
      filters: buildFilters(),
      pageNum: pageNum.value,
      pageSize: pageSize.value
    });
    rows.value = res.data.rows || [];
    total.value = res.data.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleQuery = () => {
  pageNum.value = 1;
  getList();
};
const resetQuery = () => {
  Object.keys(query).forEach((k) => delete query[k]);
  handleQuery();
};
const onSel = (sel: any[]) => {
  ids.value = sel.map((r) => r[meta.value!.pkField]);
};
const handleDelete = async (row?: any) => {
  const delIds = row ? [row[meta.value!.pkField]] : ids.value;
  await proxy?.$modal.confirm('确认删除选中的数据？');
  await delMetaRow(props.apiCode, delIds as any);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

const ensureList = async () => {
  if (!props.apiCode || !meta.value) return;
  if (loading.value || booting.value) return;
  await getList();
};

const boot = async (apiCode: string, opts?: { resetQuery?: boolean }) => {
  if (!apiCode) {
    meta.value = undefined;
    rows.value = [];
    total.value = 0;
    return;
  }
  if (meta.value?.apiCode === apiCode) {
    if (rows.value.length === 0) await ensureList();
    return;
  }
  if (bootInflight && bootInflightCode === apiCode) {
    await bootInflight;
    return;
  }
  const seq = ++bootSeq;
  bootInflightCode = apiCode;
  booting.value = true;
  const run = (async () => {
    try {
      if (opts?.resetQuery !== false) {
        Object.keys(query).forEach((k) => delete query[k]);
        pageNum.value = 1;
        ids.value = [];
      }
      const def = await getMetaCached(apiCode);
      if (seq !== bootSeq) return;
      meta.value = def;
      await getList();
    } finally {
      if (seq === bootSeq) booting.value = false;
      if (bootInflightCode === apiCode) {
        bootInflight = null;
        bootInflightCode = '';
      }
    }
  })();
  bootInflight = run;
  await run;
};

watch(
  () => props.apiCode,
  (code, prev) => {
    if (code === prev) return;
    boot(code || '', { resetQuery: true });
  },
  { immediate: true }
);

onActivated(() => {
  if (!props.apiCode) return;
  if (meta.value?.apiCode === props.apiCode) {
    if (rows.value.length === 0) ensureList();
    return;
  }
  boot(props.apiCode, { resetQuery: false });
});
</script>
