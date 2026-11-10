<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-row :gutter="12">
        <el-col :span="4" v-for="c in cards" :key="c.key">
          <el-card shadow="never" class="cursor-pointer" :body-style="{ padding: '12px' }" @click="switchTab(c.key)">
            <div class="text-gray-500 text-sm">{{ c.label }}</div>
            <div class="text-2xl font-semibold mt-1">{{ summary[c.countKey] ?? 0 }}</div>
            <div v-if="c.key==='exec'" class="text-xs text-gray-400 mt-1">线索 {{ summary.taskPendingCount ?? 0 }} / 跟进 {{ summary.followExecCount ?? 0 }}</div>
          </el-card>
        </el-col>
      </el-row>
    </el-card>
    <el-card shadow="hover">
      <el-tabs v-model="activeTab" @tab-change="onTab">
        <el-tab-pane label="待我执行" name="exec" />
        <el-tab-pane label="待我验收" name="accept" />
        <el-tab-pane label="我发起" name="initiated" />
        <el-tab-pane label="我协同" name="collaborated" />
        <el-tab-pane label="已逾期" name="overdue" />
      </el-tabs>
      <div v-if="activeTab==='exec'" class="mb-2">
        <el-radio-group v-model="itemKind" size="small" @change="getList">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="task_pending">线索任务待推进</el-radio-button>
          <el-radio-button label="follow_exec">跟进待执行</el-radio-button>
        </el-radio-group>
      </div>
      <el-table v-loading="loading" border :data="rows">
        <el-table-column label="分类" width="140" align="center">
          <template #default="{ row }">{{ kindLabel(row.itemKind) }}</template>
        </el-table-column>
        <el-table-column label="标题" min-width="200" show-overflow-tooltip>
          <template #default="{ row }"><el-button link type="primary" @click="go(row)">{{ row.title }}</el-button></template>
        </el-table-column>
        <el-table-column label="编号" prop="code" width="140" />
        <el-table-column label="项目" prop="projectName" min-width="140" show-overflow-tooltip />
        <el-table-column label="任务" prop="taskName" min-width="140" show-overflow-tooltip />
        <el-table-column label="逾期" width="90" align="center">
          <template #default="{ row }"><span v-if="row.overdueDays">{{ row.overdueDays }}天</span><span v-else>-</span></template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="center">
          <template #default="{ row }"><el-button link type="primary" @click="go(row)">打开</el-button></template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="pageNum" v-model:limit="pageSize" :total="total" @pagination="getList" />
    </el-card>
  </div>
</template>
<script setup lang="ts" name="OdmTodo">
import { listOdmTodo, odmTodoSummary, type OdmTodoItemVO } from '@/api/odm/todo';
const router = useRouter();
const cards = [
  { key: 'exec', label: '待我执行', countKey: 'exec' },
  { key: 'accept', label: '待我验收', countKey: 'accept' },
  { key: 'initiated', label: '我发起', countKey: 'initiated' },
  { key: 'collaborated', label: '我协同', countKey: 'collaborated' },
  { key: 'overdue', label: '已逾期', countKey: 'overdue' }
];
const summary = ref<Record<string, number>>({});
const activeTab = ref('exec');
const itemKind = ref('');
const loading = ref(false);
const rows = ref<OdmTodoItemVO[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const kindLabel = (k?: string) => ({ task_pending: '线索待推进', follow_exec: '跟进待执行', follow_accept: '待验收', initiated: '我发起', collaborated: '我协同', overdue: '已逾期' } as any)[k || ''] || k || '-';
const loadSummary = async () => { summary.value = (await odmTodoSummary()).data || {}; };
const getList = async () => {
  loading.value = true;
  try {
    const res = await listOdmTodo({ tab: activeTab.value, itemKind: activeTab.value === 'exec' ? (itemKind.value || undefined) : undefined, pageNum: pageNum.value, pageSize: pageSize.value });
    rows.value = res.data.rows || [];
    total.value = res.data.total || 0;
  } finally { loading.value = false; }
};
const switchTab = (k: string) => { activeTab.value = k; pageNum.value = 1; getList(); };
const onTab = () => { itemKind.value = ''; pageNum.value = 1; getList(); };
const go = (row: OdmTodoItemVO) => { if (row.jumpPath) router.push(row.jumpPath); };
onMounted(async () => { await loadSummary(); await getList(); });
</script>
