<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="任务">
          <el-select v-model="queryParams.taskId" clearable filterable style="width: 240px">
            <el-option v-for="t in taskOptions" :key="t.taskId" :label="`${t.taskCode || t.taskId} / ${t.taskName}`" :value="t.taskId" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="queryParams.followType" clearable style="width: 160px">
            <el-option v-for="o in followTypeOptions" :key="o.v" :label="o.l" :value="o.v" />
          </el-select>
        </el-form-item>
        <el-form-item label="执行状态">
          <el-select v-model="queryParams.execStatus" clearable style="width: 140px">
            <el-option v-for="o in execOptions" :key="o.v" :label="o.l" :value="o.v" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务阶段">
          <el-select v-model="queryParams.businessStage" clearable style="width: 140px">
            <el-option v-for="o in stageOptions" :key="o.v" :label="o.l" :value="o.v" />
          </el-select>
        </el-form-item>
        <el-form-item label="范围">
          <el-radio-group v-model="queryParams.mineScope" @change="handleQuery">
            <el-radio-button value="">全部</el-radio-button>
            <el-radio-button value="initiated">我发起的</el-radio-button>
            <el-radio-button value="received">我收到的</el-radio-button>
            <el-radio-button value="collaborated">我协同的</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <template #header>
        <el-button v-hasPermi="['odm:follow:add']" type="primary" plain icon="Plus" @click="handleAdd(false)">新增线索任务跟进</el-button>
        <el-button v-hasPermi="['odm:follow:advance']" type="warning" plain @click="handleAdd(true)">特权提前开单</el-button>
        <el-button v-hasPermi="['odm:follow:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
        <el-button v-hasPermi="['odm:follow:migrate']" type="warning" plain @click="handleMigrate">迁移历史跟进流程</el-button>
      </template>
      <el-table v-loading="loading" border :data="dataList" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="项目" min-width="140" show-overflow-tooltip><template #default="{ row }">{{ row.projectCode }} / {{ row.projectName }}</template></el-table-column>
        <el-table-column label="任务" min-width="150"><template #default="{ row }">{{ row.taskCode }} / {{ row.taskName }}</template></el-table-column>
        <el-table-column label="客户" prop="customerName" min-width="110" show-overflow-tooltip />
        <el-table-column label="标题" prop="followTitle" min-width="160" show-overflow-tooltip>
          <template #default="{ row }"><el-button link type="primary" @click="goDetail(row)">{{ row.followTitle }}</el-button></template>
        </el-table-column>
        <el-table-column label="类型" width="120" align="center"><template #default="{ row }">{{ followTypeLabel(row.followType) }}</template></el-table-column>
        <el-table-column label="执行状态" width="100" align="center"><template #default="{ row }">{{ execLabel(row.execStatus) }}</template></el-table-column>
        <el-table-column label="期望完成" prop="planCompleteDate" width="110" align="center" />
        <el-table-column label="逾期" width="90" align="center">
          <template #default="{ row }">
            <span v-if="row.overdueDays != null && row.overdueDays > 0">{{ row.overdueDays }}天<span v-if="row.overdueFrozen">(冻)</span></span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="报价" prop="finalPrice" width="100" align="right" />
        <el-table-column label="操作" width="150" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="['odm:follow:query']" link type="primary" @click="goDetail(row)">详情</el-button>
            <el-button v-hasPermi="['odm:follow:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
            <el-button v-hasPermi="['odm:follow:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="820px" append-to-body destroy-on-close>
      <el-alert v-if="isAdvance" type="warning" :closable="false" class="mb-3" title="特权提前：生产/完结禁开；翻单方案/打样须 adjust_config；原因必填。" />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="所属任务" prop="taskId"><el-select v-model="form.taskId" filterable style="width:100%" @change="onTaskChange"><el-option v-for="t in taskOptions" :key="t.taskId" :label="`${t.taskCode || t.taskId} / ${t.taskName}`" :value="t.taskId" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="跟进编号" prop="followCode"><el-input v-model="form.followCode" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="跟进标题" prop="followTitle"><el-input v-model="form.followTitle" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="跟进类型" prop="followType"><el-select v-model="form.followType" style="width:100%"><el-option v-for="o in matrixTypes" :key="o.value" :label="o.label" :value="o.value" :disabled="o.disabled==='Y'" /></el-select><div v-if="!matrixTypes.length" class="text-xs text-gray-400 mt-1">当前阶段无可用类型</div></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="执行状态" prop="execStatus"><el-select v-model="form.execStatus" style="width:100%"><el-option v-for="o in execOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="期望完成" prop="planCompleteDate"><el-date-picker v-model="form.planCompleteDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="24" v-if="isAdvance"><el-form-item label="提前原因" prop="advanceReason"><el-input v-model="(form as any).advanceReason" type="textarea" :rows="2" /></el-form-item></el-col>

          <template v-if="form.followType==='1'">
            <el-col :span="12"><el-form-item label="方案类型" prop="designType"><el-input v-model="form.designType" /></el-form-item></el-col>
          </template>
          <template v-else-if="form.followType==='3'">
            <el-col :span="12"><el-form-item label="打样类型" prop="sampleType"><el-input v-model="form.sampleType" /></el-form-item></el-col>
          </template>
          <template v-else-if="form.followType==='2'">
            <el-col :span="16"><el-form-item label="销售商品" prop="salesProductId">
              <el-select v-model="(form as any).salesProductId" clearable filterable style="width:100%" placeholder="引用任务当前有效销售商品">
                <el-option v-for="p in productOptions" :key="p.productId" :label="`${p.productCode || ''} / ${p.productName} / V${p.versionNo}${p.isEffective==='1'?'（有效）':''}`" :value="p.productId" :disabled="p.isEffective!=='1' && String(p.productId)!==String((form as any).salesProductId)" />
              </el-select>
            </el-form-item></el-col>
            <el-col :span="8"><el-form-item label="本次报价" prop="finalPrice"><el-input v-model="form.finalPrice" /></el-form-item></el-col>
            <el-col :span="8"><el-form-item label="预估成本"><el-input v-model="(form as any).realCost" /></el-form-item></el-col>
            <el-col :span="8"><el-form-item label="实际成本"><el-input v-model="(form as any).actCost" /></el-form-item></el-col>
            <el-col :span="8"><el-form-item label="目标毛利率"><el-input v-model="(form as any).targetGrossRate" /></el-form-item></el-col>
            <el-col :span="8"><el-form-item label="预计数量" prop="preOrderQty"><el-input v-model="form.preOrderQty" /></el-form-item></el-col>
          </template>
          <template v-else-if="form.followType==='4'">
            <el-col :span="16"><el-form-item label="订单需求" prop="orderDemandId">
              <el-select v-model="(form as any).orderDemandId" clearable filterable style="width:100%" placeholder="引用一张订单需求">
                <el-option v-for="d in demandOptions" :key="d.demandId" :label="`${d.demandCode || d.demandId} / ${d.poNum || '无PO'} / ${d.totalQty || ''} ${d.currency || ''}`" :value="d.demandId" />
              </el-select>
            </el-form-item></el-col>
            <el-col :span="8"><el-form-item label="预计数量" prop="preOrderQty"><el-input v-model="form.preOrderQty" /></el-form-item></el-col>
            <template v-if="(form as any).orderDemandId">
              <el-col :span="8"><el-form-item label="PO号"><el-input :model-value="selectedDemand?.poNum || '-'" disabled /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="订单数量"><el-input :model-value="String(selectedDemand?.totalQty ?? '-')" disabled /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="下单日期"><el-input :model-value="selectedDemand?.orderDate || '-'" disabled /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="要求交货日"><el-input :model-value="selectedDemand?.requestDeliveryDate || '-'" disabled /></el-form-item></el-col>
            </template>
            <template v-else-if="form.orderPoNum || form.orderQty || form.orderDate">
              <el-col :span="24"><el-alert type="info" :closable="false" title="以下为历史跟进字段，只读。新单请引用订单需求对象。" class="mb-2" /></el-col>
              <el-col :span="8"><el-form-item label="历史PO"><el-input v-model="form.orderPoNum" disabled /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="历史数量"><el-input v-model="form.orderQty" disabled /></el-form-item></el-col>
              <el-col :span="8"><el-form-item label="历史下单日"><el-date-picker v-model="form.orderDate" type="date" value-format="YYYY-MM-DD" style="width:100%" disabled /></el-form-item></el-col>
            </template>
          </template>

          <el-col :span="24"><el-form-item label="请求说明" prop="requestNote"><el-input v-model="form.requestNote" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer><el-button type="primary" @click="submitForm">确定</el-button><el-button @click="dialog.visible=false">取消</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmFollow">
import { optionOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { addOdmFollow, advanceOdmFollow, availableOdmFollowTypes, delOdmFollow, getOdmFollow, listOdmFollow, migrateOdmFollowWorkflow, updateOdmFollow } from '@/api/odm/follow';
import type { OdmFollowForm, OdmFollowQuery, OdmFollowVO } from '@/api/odm/follow/types';
import { listOdmSalesProductByTask } from '@/api/odm/salesProduct';
import type { OdmSalesProductVO } from '@/api/odm/salesProduct/types';
import { listOdmOrderDemandByTask } from '@/api/odm/orderDemand';
import type { OdmOrderDemandVO } from '@/api/odm/orderDemand/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const router = useRouter(); const route = useRoute();
const followTypeOptions = [{ v: '1', l: '方案设计' }, { v: '2', l: '产品报价' }, { v: '3', l: '产品打样' }, { v: '4', l: '订单需求评审' }];
const stageOptions = [{ v: '1', l: '需求沟通' }, { v: '2', l: '方案' }, { v: '3', l: '打样' }, { v: '4', l: '报价' }, { v: '5', l: '下单' }, { v: '6', l: '生产' }, { v: '7', l: '完结' }];
const matrixTypes = ref<Array<{ value: string; label: string; disabled?: string }>>([...followTypeOptions.map(o=>({value:o.v,label:o.l}))]);
const isAdvance = ref(false);
const productOptions = ref<OdmSalesProductVO[]>([]);
const demandOptions = ref<OdmOrderDemandVO[]>([]);
const selectedDemand = computed(() => demandOptions.value.find((d) => String(d.demandId) === String((form.value as any).orderDemandId)));
const onTaskChange = async (taskId?: string | number) => {
  if (!taskId) {
    matrixTypes.value = followTypeOptions.map(o=>({value:o.v,label:o.l}));
    productOptions.value = [];
    demandOptions.value = [];
    return;
  }
  const res = await availableOdmFollowTypes(taskId, isAdvance.value);
  matrixTypes.value = (res.data || []) as any;
  if (!matrixTypes.value.find(x => x.value === form.value.followType && x.disabled !== 'Y')) {
    form.value.followType = matrixTypes.value.find(x => x.disabled !== 'Y')?.value || '';
  }
  productOptions.value = (await listOdmSalesProductByTask(taskId)).data || [];
  demandOptions.value = (await listOdmOrderDemandByTask(taskId)).data || [];
};
const execOptions = [{ v: '1', l: '待执行' }, { v: '2', l: '执行中' }, { v: '3', l: '待验收' }, { v: '4', l: '验收中' }, { v: '5', l: '已完成' }, { v: '6', l: '已取消' }];
const followTypeLabel = (v?: string) => followTypeOptions.find((o) => o.v === v)?.l || v || '-';
const execLabel = (v?: string) => execOptions.find((o) => o.v === v)?.l || v || '-';
const loading = ref(true); const total = ref(0); const dataList = ref<OdmFollowVO[]>([]); const taskOptions = ref<OdmTaskVO[]>([]);
const ids = ref<Array<string | number>>([]); const multiple = ref(true); const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmFollowForm = { followTitle: '', followType: '1', execStatus: '1', status: '0' };
const form = ref<OdmFollowForm>({ ...initForm });
const queryParams = reactive<OdmFollowQuery>({ pageNum: 1, pageSize: 10, mineScope: '' });
const rules = computed(() => ({
  taskId: [{ required: true, message: '任务不能为空', trigger: 'change' }],
  followTitle: [{ required: true, message: '标题不能为空', trigger: 'blur' }],
  ...(isAdvance.value ? { advanceReason: [{ required: true, message: '提前原因必填', trigger: 'blur' }] } : {})
}));
const loadTasks = async () => { const res = await optionOdmTask(); taskOptions.value = res.data || []; };
const getList = async () => { loading.value = true; const res = await listOdmFollow(queryParams); dataList.value = res.data.rows; total.value = res.data.total; loading.value = false; };
const handleQuery = () => { queryParams.pageNum = 1; getList(); };
const resetQuery = () => { queryParams.taskId = undefined; queryParams.followType = undefined; queryParams.execStatus = undefined; queryParams.businessStage = undefined; queryParams.mineScope = ''; handleQuery(); };
const onSel = (sel: OdmFollowVO[]) => { ids.value = sel.map((i) => i.followId); multiple.value = !sel.length; };
const handleAdd = async (advance: boolean) => {
  isAdvance.value = advance;
  form.value = { ...initForm };
  if (route.query.taskId) form.value.taskId = route.query.taskId as any;
  dialog.visible = true;
  dialog.title = advance ? '特权提前开跟进' : '新增线索任务跟进';
  if (form.value.taskId) await onTaskChange(form.value.taskId);
};
const handleUpdate = async (row: OdmFollowVO) => {
  isAdvance.value = false;
  const res = await getOdmFollow(row.followId);
  form.value = { ...initForm, ...res.data };
  dialog.visible = true; dialog.title = '修改线索任务跟进';
  if (form.value.taskId) await onTaskChange(form.value.taskId);
};
const submitForm = () => {
  formRef.value?.validate(async (ok: boolean) => {
    if (!ok) return;
    if (form.value.followId) await updateOdmFollow(form.value);
    else if (isAdvance.value) await advanceOdmFollow(form.value as any);
    else await addOdmFollow(form.value);
    proxy?.$modal.msgSuccess('操作成功');
    dialog.visible = false;
    await getList();
  });
};
const handleDelete = async (row?: OdmFollowVO) => { const delIds = row?.followId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmFollow(delIds); proxy?.$modal.msgSuccess('删除成功'); await getList(); };
const handleMigrate = async () => {
  await proxy?.$modal.confirm('将为未结跟进启动或补齐流程实例，已完成和已取消跟进只回填流程状态。可重复执行。请确认已发布流程定义 odm_task_follow。');
  const res = await migrateOdmFollowWorkflow();
  const data = res.data || {};
  proxy?.$modal.msgSuccess(`迁移完成：新建 ${data.started || 0}，推进验收 ${data.advancedToAccept || 0}，补推 ${data.repaired || 0}，状态回填 ${data.statusOnly || 0}，跳过 ${data.skipped || 0}，失败 ${data.failed || 0}`);
  if (data.errors && data.errors.length) {
    console.warn('跟进流程迁移失败明细', data.errors);
  }
  await getList();
};
const goDetail = (row: OdmFollowVO) => { router.push(`/odm/follow-detail/${row.followId}`); };
onMounted(async () => {
  await loadTasks();
  await getList();
  if (route.query.openAdd === '1') {
    await handleAdd(false);
  }
});
</script>
