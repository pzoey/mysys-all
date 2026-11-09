<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="对象">
          <el-select v-model="apiCode" filterable clearable placeholder="选择对象" style="width: 260px" @change="loadPlans">
            <el-option v-for="o in objects" :key="o.apiCode" :label="`${o.objectName} (${o.apiCode})`" :value="o.apiCode" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="loadPlans">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
      <el-alert type="warning" :closable="false" title="禁止静默改表：先比对生成计划 → 人工确认 → 再执行。不会自动 DROP 物理列。" />
    </el-card>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10">
          <el-col :span="1.5">
            <el-button v-hasPermi="['metabiz:schema:query']" type="primary" plain icon="Plus" :disabled="!apiCode" @click="doCreate">
              比对生成计划
            </el-button>
          </el-col>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="plans">
        <el-table-column label="计划ID" prop="planId" min-width="160" show-overflow-tooltip />
        <el-table-column label="apiCode" prop="apiCode" width="140" show-overflow-tooltip />
        <el-table-column label="状态" prop="planStatus" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.planStatus)" size="small">{{ row.planStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip />
        <el-table-column label="确认时间" prop="confirmTime" min-width="160" />
        <el-table-column label="执行时间" prop="executeTime" min-width="160" />
        <el-table-column label="操作" width="260" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showDetail(row)">详情</el-button>
            <el-button
              v-hasPermi="['metabiz:schema:execute']"
              link
              type="success"
              :disabled="row.planStatus !== 'draft'"
              @click="doConfirm(row)"
            >确认</el-button>
            <el-button
              v-hasPermi="['metabiz:schema:execute']"
              link
              type="warning"
              :disabled="row.planStatus !== 'confirmed'"
              @click="doExecute(row)"
            >执行</el-button>
            <el-button
              v-hasPermi="['metabiz:schema:execute']"
              link
              type="danger"
              :disabled="row.planStatus === 'executed' || row.planStatus === 'cancelled'"
              @click="doCancel(row)"
            >取消</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && !plans.length" description="暂无 Schema 计划" />
    </el-card>

    <el-dialog v-model="detail.visible" title="Schema 计划详情" width="760px" append-to-body destroy-on-close>
      <el-descriptions :column="2" border class="mb-[10px]">
        <el-descriptions-item label="计划ID">{{ detail.row?.planId }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ detail.row?.planStatus }}</el-descriptions-item>
        <el-descriptions-item label="apiCode">{{ detail.row?.apiCode }}</el-descriptions-item>
        <el-descriptions-item label="versionId">{{ detail.row?.versionId }}</el-descriptions-item>
      </el-descriptions>
      <el-divider content-position="left">差异 JSON</el-divider>
      <el-input :model-value="pretty(detail.row?.planJson)" type="textarea" :rows="8" readonly />
      <el-divider content-position="left">DDL</el-divider>
      <el-input :model-value="detail.row?.ddlText || '(无)'" type="textarea" :rows="8" readonly />
      <el-divider content-position="left">执行日志</el-divider>
      <el-input :model-value="detail.row?.executeLog || '(无)'" type="textarea" :rows="5" readonly />
      <template #footer>
        <el-button type="primary" @click="detail.visible = false">关 闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="MetaBizSchema">
import {
  cancelSchemaPlan,
  confirmSchemaPlan,
  createSchemaPlan,
  executeSchemaPlan,
  listMetaObjects,
  listSchemaPlans
} from '@/api/metabiz/admin';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const objects = ref<any[]>([]);
const apiCode = ref('');
const plans = ref<any[]>([]);
const loading = ref(false);
const detail = reactive<{ visible: boolean; row: any }>({ visible: false, row: null });

const statusType = (s: string) => {
  if (s === 'draft') return 'info';
  if (s === 'confirmed') return 'warning';
  if (s === 'executed') return 'success';
  if (s === 'cancelled') return 'danger';
  return '';
};
const pretty = (json?: string) => {
  if (!json) return '';
  try {
    return JSON.stringify(JSON.parse(json), null, 2);
  } catch {
    return json;
  }
};

const loadObjects = async () => {
  const res = await listMetaObjects();
  objects.value = res.data || [];
};
const loadPlans = async () => {
  loading.value = true;
  try {
    const res = await listSchemaPlans(apiCode.value || undefined);
    plans.value = res.data || [];
  } finally {
    loading.value = false;
  }
};
const resetQuery = () => {
  apiCode.value = '';
  loadPlans();
};
const doCreate = async () => {
  if (!apiCode.value) return;
  await proxy?.$modal.confirm(`比对 ${apiCode.value} 与物理表并生成 DDL 计划？不会立即改表。`);
  const res = await createSchemaPlan(apiCode.value);
  proxy?.$modal.msgSuccess(`已生成计划 ${res.data?.planId || ''}`);
  await loadPlans();
  if (res.data) {
    detail.row = {
      planId: res.data.planId,
      apiCode: res.data.apiCode,
      versionId: res.data.versionId,
      planStatus: 'draft',
      planJson: JSON.stringify(res.data.diffs || []),
      ddlText: res.data.ddlText
    };
    detail.visible = true;
  }
};
const showDetail = (row: any) => {
  detail.row = row;
  detail.visible = true;
};
const doConfirm = async (row: any) => {
  await proxy?.$modal.confirm('确认该 DDL 计划？确认后才可执行。');
  await confirmSchemaPlan(row.planId);
  proxy?.$modal.msgSuccess('已确认');
  await loadPlans();
};
const doExecute = async (row: any) => {
  await proxy?.$modal.confirm('即将对数据库执行 DDL（白名单 ADD/MODIFY/CREATE）。请再次确认。');
  await executeSchemaPlan(row.planId);
  proxy?.$modal.msgSuccess('执行完成');
  await loadPlans();
};
const doCancel = async (row: any) => {
  await proxy?.$modal.confirm('取消该计划？');
  await cancelSchemaPlan(row.planId);
  proxy?.$modal.msgSuccess('已取消');
  await loadPlans();
};

onMounted(async () => {
  await loadObjects();
  await loadPlans();
});
</script>
