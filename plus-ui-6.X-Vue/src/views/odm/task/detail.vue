<template>
  <div class="p-2" v-loading="loading">
    <el-card shadow="hover" class="mb-[10px]">
      <div class="flex items-center justify-between mb-3 flex-wrap gap-2">
        <div class="flex items-center gap-2 flex-wrap">
          <el-button icon="Back" @click="goBack">返回</el-button>
          <span class="text-lg font-semibold">{{ form.taskName || '线索任务详情' }}</span>
          <el-tag>{{ manageLabel(form.manageStatus) }}</el-tag>
          <el-tag type="info">{{ stageLabel(form.businessStage) }}</el-tag>
          <el-tag v-if="form.overdueDays" type="danger">逾期 {{ form.overdueDays }} 天<span v-if="form.overdueFrozen">（冻结）</span></el-tag>
        </div>
        <div class="flex gap-2 flex-wrap">
          <el-button v-hasPermi="['odm:follow:add']" plain :disabled="form.manageStatus==='3'||form.manageStatus==='5'" @click="addFollow">新增跟进</el-button>
          <el-button v-hasPermi="['odm:follow:advance']" type="warning" plain :disabled="form.manageStatus==='3'||form.manageStatus==='5'||form.businessStage==='6'||form.businessStage==='7'" @click="openAdvance">特权提前开单</el-button>
          <el-button v-hasPermi="['odm:task:edit']" type="primary" :loading="saving" @click="save">保存</el-button>
        </div>
      </div>
      <el-alert v-if="form.businessStage === '7' && form.manageStatus !== '4'" class="mb-3" type="warning" show-icon :closable="false" title="阶段已完结，请确认是否将管理状态标为已完成（统计上不算已完成任务）" />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="所属项目">
            <el-button v-if="form.projectId" v-hasPermi="[odmPerm.projectQuery]" link type="primary" @click="router.push(odmNav.projectDetail(form.projectId))">{{ form.projectCode }} / {{ form.projectName }}</el-button>
            <el-input v-else model-value="-" disabled />
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="任务编号" prop="taskCode"><el-input v-model="form.taskCode" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="任务名称" prop="taskName"><el-input v-model="form.taskName" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="客户">
            <el-button v-if="form.customerId" v-hasPermi="[odmPerm.customerList]" link type="primary" @click="router.push({ path: odmNav.customerList, query: { customerId: form.customerId } })">{{ form.customerName || form.customerId }}</el-button>
            <span v-else>-</span>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="品牌">
            <el-button v-if="form.brandId" v-hasPermi="[odmPerm.brandList]" link type="primary" @click="router.push({ path: odmNav.brandList, query: { brandId: form.brandId, customerId: form.customerId } })">{{ form.brandName || form.brandId }}</el-button>
            <span v-else>-</span>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="任务类型" prop="taskType"><el-select v-model="form.taskType" style="width:100%"><el-option v-for="o in taskTypeOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="业务阶段" prop="businessStage"><el-select v-model="form.businessStage" style="width:100%" :disabled="form.manageStatus==='3'||form.manageStatus==='5'"><el-option v-for="o in stageOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="管理状态" prop="manageStatus"><el-select v-model="form.manageStatus" style="width:100%"><el-option v-for="o in manageStatusOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="SBU" prop="taskSbu">
            <el-select v-model="form.taskSbu" clearable filterable style="width:100%" placeholder="请选择SBU">
              <el-option v-for="d in sbu" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="目标数量" prop="targetQty"><el-input v-model="form.targetQty" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="目标单价" prop="targetPrice"><el-input v-model="form.targetPrice" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="确认价格" prop="confirmPrice"><el-input v-model="form.confirmPrice" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="币种" prop="currency"><el-select v-model="form.currency" style="width:100%"><el-option label="USD" value="USD" /><el-option label="CNY" value="CNY" /><el-option label="EUR" value="EUR" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="预计下单" prop="planOrderDate"><el-date-picker v-model="form.planOrderDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="计划结束" prop="planEndDate"><el-date-picker v-model="(form as any).planEndDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="暂停时刻"><el-input :model-value="form.pauseAt || '-'" disabled /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="暂停累计天"><el-input :model-value="String(form.pauseDaysAccum ?? 0)" disabled /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="需求描述" prop="demandDesc"><el-input v-model="form.demandDesc" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="翻单调整" prop="adjustConfig"><el-input v-model="form.adjustConfig" placeholder="翻单开方案/打样时须填写" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="跟进" name="follows">
          <div class="mb-2">
            <el-button v-hasPermi="['odm:follow:add']" type="primary" plain icon="Plus" size="small" :disabled="form.manageStatus==='3'||form.manageStatus==='5'" @click="addFollow">新增线索任务跟进</el-button>
            <el-button v-hasPermi="['odm:follow:advance']" type="warning" plain size="small" :disabled="form.manageStatus==='3'||form.manageStatus==='5'||form.businessStage==='6'||form.businessStage==='7'" @click="openAdvance">特权提前开单</el-button>
          </div>
          <el-table border :data="followList" v-loading="tabLoading">
            <el-table-column label="标题" prop="followTitle" min-width="160" show-overflow-tooltip>
              <template #default="{ row }"><el-button link type="primary" @click="goFollow(row)">{{ row.followTitle }}</el-button></template>
            </el-table-column>
            <el-table-column label="类型" width="120" align="center"><template #default="{ row }">{{ followTypeLabel(row.followType) }}</template></el-table-column>
            <el-table-column label="执行状态" width="100" align="center"><template #default="{ row }">{{ execLabel(row.execStatus) }}</template></el-table-column>
            <el-table-column label="期望完成" prop="planCompleteDate" width="110" />
            <el-table-column label="逾期" width="90" align="center">
              <template #default="{ row }"><span v-if="row.overdueDays">{{ row.overdueDays }}天<span v-if="row.overdueFrozen">(冻)</span></span><span v-else>-</span></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="销售商品" name="sales">
          <div class="mb-2">
            <el-button v-hasPermi="['odm:salesProduct:add']" type="primary" plain icon="Plus" size="small" @click="goNewProduct">新增销售商品</el-button>
            <el-button v-hasPermi="[odmPerm.salesProductList]" link type="primary" size="small" @click="router.push({ path: odmNav.salesProductList, query: { taskId: taskId } })">打开列表</el-button>
          </div>
          <el-table border :data="productList" v-loading="tabLoading">
            <el-table-column label="编号" prop="productCode" min-width="140">
              <template #default="{ row }"><el-button v-hasPermi="[odmPerm.salesProductQuery]" link type="primary" @click="router.push(odmNav.salesProductDetail(row.productId))">{{ row.productCode }}</el-button></template>
            </el-table-column>
            <el-table-column label="名称" prop="productName" min-width="140" show-overflow-tooltip />
            <el-table-column label="版本" prop="versionNo" width="70" align="center" />
            <el-table-column label="有效" width="80" align="center"><template #default="{ row }"><el-tag v-if="row.isEffective==='1'" type="success">有效</el-tag><el-tag v-else type="info">历史</el-tag></template></el-table-column>
            <el-table-column label="单位" prop="salesUnit" width="80" align="center" />
            <el-table-column label="MOQ" prop="moq" width="80" align="right" />
            <el-table-column label="构成价" prop="composePrice" width="100" align="right" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="订单需求" name="demand">
          <div class="mb-2">
            <el-button v-hasPermi="['odm:orderDemand:add']" type="primary" plain icon="Plus" size="small" @click="goNewDemand">新增订单需求</el-button>
            <el-button v-hasPermi="[odmPerm.orderDemandList]" link type="primary" size="small" @click="router.push({ path: odmNav.orderDemandList, query: { taskId: taskId } })">打开列表</el-button>
          </div>
          <el-table border :data="demandList" v-loading="tabLoading">
            <el-table-column label="编号" prop="demandCode" min-width="140">
              <template #default="{ row }"><el-button v-hasPermi="[odmPerm.orderDemandQuery]" link type="primary" @click="router.push(odmNav.orderDemandDetail(row.demandId))">{{ row.demandCode }}</el-button></template>
            </el-table-column>
            <el-table-column label="客户PO" prop="poNum" min-width="120" />
            <el-table-column label="下单日" prop="orderDate" width="110" />
            <el-table-column label="交付日" prop="requestDeliveryDate" width="110" />
            <el-table-column label="数量" prop="totalQty" width="90" align="right" />
            <el-table-column label="金额" prop="totalAmount" width="110" align="right" />
            <el-table-column label="币种" prop="currency" width="80" align="center" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="客户确认" name="confirm">
          <el-form label-width="120px" class="max-w-xl">
            <el-form-item label="设计确认">
              <el-radio-group v-model="form.custDesignConfirm"><el-radio value="1">是</el-radio><el-radio value="2">否</el-radio></el-radio-group>
            </el-form-item>
            <el-form-item label="打样确认">
              <el-radio-group v-model="form.custSampleConfirm"><el-radio value="1">是</el-radio><el-radio value="2">否</el-radio></el-radio-group>
            </el-form-item>
            <el-form-item label="价格确认">
              <el-radio-group v-model="form.custPriceConfirm"><el-radio value="1">是</el-radio><el-radio value="2">否</el-radio></el-radio-group>
            </el-form-item>
            <el-form-item label="交期确认">
              <el-radio-group v-model="form.custDeliveryConfirm"><el-radio value="1">是</el-radio><el-radio value="2">否</el-radio></el-radio-group>
            </el-form-item>
            <el-button v-hasPermi="['odm:task:confirm']" type="primary" @click="saveConfirm">保存客户确认</el-button>
          </el-form>
        </el-tab-pane>
        <el-tab-pane label="责任/协同" name="party">
          <OdmPartyPanel v-if="form.taskId" biz-type="task" :biz-id="form.taskId" />
        </el-tab-pane>
        <el-tab-pane label="附件" name="files">
          <OdmFilePanel v-if="form.taskId" biz-type="task" :biz-id="form.taskId" />
        </el-tab-pane>
        <el-tab-pane label="归属项目" name="project">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="项目ID">{{ form.projectId }}</el-descriptions-item>
            <el-descriptions-item label="项目编号">{{ form.projectCode }}</el-descriptions-item>
            <el-descriptions-item label="项目名称">{{ form.projectName }}</el-descriptions-item>
            <el-descriptions-item label="跳转"><el-button v-hasPermi="[odmPerm.projectQuery]" link type="primary" @click="router.push(odmNav.projectDetail(form.projectId))">打开项目详情</el-button></el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane v-if="checkPermi(['odm:communication:list'])" label="消息沟通" name="communications">
          <OdmCommunicationPanel v-if="activeTab==='communications' && form.taskId" :customer-id="form.customerId" object-type="task" :object-id="form.taskId" />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="advanceVisible" title="特权提前开单" width="640px" append-to-body destroy-on-close>
      <el-alert type="warning" :closable="false" class="mb-3" title="生产/完结阶段禁止；翻单方案/打样仍须 adjust_config；须填写提前原因。" />
      <el-form ref="advanceRef" :model="advanceForm" :rules="advanceRules" label-width="100px">
        <el-form-item label="跟进类型" prop="followType">
          <el-select v-model="advanceForm.followType" style="width:100%">
            <el-option v-for="o in advanceTypes" :key="o.value" :label="o.label" :value="o.value" :disabled="o.disabled==='Y'" />
          </el-select>
        </el-form-item>
        <el-form-item label="跟进标题" prop="followTitle"><el-input v-model="advanceForm.followTitle" /></el-form-item>
        <el-form-item label="提前原因" prop="advanceReason"><el-input v-model="advanceForm.advanceReason" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" :loading="advanceSaving" @click="submitAdvance">提交</el-button>
        <el-button @click="advanceVisible=false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmTaskDetail">
import { odmNav, odmPerm } from '@/views/odm/objectNav';
import { customerConfirmOdmTask, getOdmTask, updateOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { useDict } from '@/utils/dict';
import { advanceOdmFollow, availableOdmFollowTypes, listOdmFollow } from '@/api/odm/follow';
import type { OdmFollowVO } from '@/api/odm/follow/types';
import { listOdmSalesProductByTask } from '@/api/odm/salesProduct';
import type { OdmSalesProductVO } from '@/api/odm/salesProduct/types';
import { listOdmOrderDemandByTask } from '@/api/odm/orderDemand';
import type { OdmOrderDemandVO } from '@/api/odm/orderDemand/types';
import OdmPartyPanel from '@/views/odm/components/OdmPartyPanel.vue';
import { checkPermi } from '@/utils/permission';
import OdmCommunicationPanel from '@/views/odm/components/OdmCommunicationPanel.vue';
import OdmFilePanel from '@/views/odm/components/OdmFilePanel.vue';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sbu } = toRefs<any>(useDict('sbu'));
const route = useRoute(); const router = useRouter();
const stageOptions = [{ v: '1', l: '需求沟通' }, { v: '2', l: '方案' }, { v: '3', l: '打样' }, { v: '4', l: '报价' }, { v: '5', l: '下单' }, { v: '6', l: '生产' }, { v: '7', l: '完结' }];
const manageStatusOptions = [{ v: '1', l: '待启动' }, { v: '2', l: '进行中' }, { v: '3', l: '已暂停' }, { v: '4', l: '已完成' }, { v: '5', l: '已终止' }];
const taskTypeOptions = [{ v: '1', l: '新产品开发' }, { v: '2', l: '产品升级更新' }, { v: '3', l: '翻单任务' }];
const followTypeOptions = [{ v: '1', l: '方案设计' }, { v: '2', l: '产品报价' }, { v: '3', l: '产品打样' }, { v: '4', l: '订单需求评审' }];
const execOptions = [{ v: '1', l: '待执行' }, { v: '2', l: '执行中' }, { v: '3', l: '待验收' }, { v: '4', l: '验收中' }, { v: '5', l: '已完成' }];
const stageLabel = (v?: string) => stageOptions.find((o) => o.v === v)?.l || v || '-';
const manageLabel = (v?: string) => manageStatusOptions.find((o) => o.v === v)?.l || v || '-';
const followTypeLabel = (v?: string) => followTypeOptions.find((o) => o.v === v)?.l || v || '-';
const execLabel = (v?: string) => execOptions.find((o) => o.v === v)?.l || v || '-';
const loading = ref(false); const saving = ref(false); const tabLoading = ref(false); const activeTab = ref('follows');
const formRef = ref<ElFormInstance>(); const form = ref<OdmTaskVO>({} as OdmTaskVO); const followList = ref<OdmFollowVO[]>([]);
const productList = ref<OdmSalesProductVO[]>([]); const demandList = ref<OdmOrderDemandVO[]>([]);
const rules = { taskName: [{ required: true, message: '名称不能为空', trigger: 'blur' }] };
const taskId = computed(() => route.params.taskId as string);
const advanceVisible = ref(false); const advanceSaving = ref(false);
const advanceRef = ref<ElFormInstance>();
const advanceTypes = ref<Array<{ value: string; label: string; disabled?: string }>>([]);
const advanceForm = reactive({ followType: '', followTitle: '', advanceReason: '' });
const advanceRules = {
  followType: [{ required: true, message: '请选择类型', trigger: 'change' }],
  followTitle: [{ required: true, message: '标题不能为空', trigger: 'blur' }],
  advanceReason: [{ required: true, message: '提前原因必填', trigger: 'blur' }]
};
const loadTabs = async () => {
  tabLoading.value = true;
  try {
    followList.value = (await listOdmFollow({ pageNum: 1, pageSize: 200, taskId: taskId.value })).data.rows || [];
    productList.value = (await listOdmSalesProductByTask(taskId.value)).data || [];
    demandList.value = (await listOdmOrderDemandByTask(taskId.value)).data || [];
  } finally { tabLoading.value = false; }
};
const goNewProduct = () => { router.push({ path: odmNav.salesProductDetail(0), query: { taskId: taskId.value } }); };
const goNewDemand = () => { router.push({ path: odmNav.orderDemandDetail(0), query: { taskId: taskId.value } }); };
const loadDetail = async () => {
  loading.value = true;
  try { form.value = (await getOdmTask(taskId.value)).data || ({} as OdmTaskVO); await loadTabs(); }
  finally { loading.value = false; }
};
const save = () => {
  formRef.value?.validate(async (ok: boolean) => {
    if (!ok) return; saving.value = true;
    try {
      const payload: any = { ...form.value };
      delete payload.overdueDays; delete payload.overdueFrozen; delete payload.projectCode; delete payload.projectName;
      delete payload.customerName; delete payload.brandName;
      await updateOdmTask(payload); proxy?.$modal.msgSuccess('保存成功'); await loadDetail();
    } finally { saving.value = false; }
  });
};
const saveConfirm = async () => {
  await customerConfirmOdmTask(taskId.value, {
    design: form.value.custDesignConfirm,
    sample: form.value.custSampleConfirm,
    price: form.value.custPriceConfirm,
    delivery: form.value.custDeliveryConfirm
  });
  proxy?.$modal.msgSuccess('客户确认已保存');
  await loadDetail();
};
const openAdvance = async () => {
  const res = await availableOdmFollowTypes(taskId.value, true);
  advanceTypes.value = (res.data || []) as any;
  advanceForm.followType = advanceTypes.value.find(x => x.disabled !== 'Y')?.value || '';
  advanceForm.followTitle = '';
  advanceForm.advanceReason = '';
  advanceVisible.value = true;
};
const submitAdvance = () => {
  advanceRef.value?.validate(async (ok: boolean) => {
    if (!ok) return;
    advanceSaving.value = true;
    try {
      await advanceOdmFollow({
        taskId: taskId.value,
        followType: advanceForm.followType,
        followTitle: advanceForm.followTitle,
        advanceReason: advanceForm.advanceReason,
        execStatus: '1',
        status: '0'
      } as any);
      proxy?.$modal.msgSuccess('特权提前开单成功');
      advanceVisible.value = false;
      await loadTabs();
    } finally { advanceSaving.value = false; }
  });
};
const goBack = () => { router.push(odmNav.taskList); };
const goFollow = (row: OdmFollowVO) => { router.push(odmNav.followDetail(row.followId)); };
const addFollow = () => { router.push({ path: odmNav.followList, query: { taskId: taskId.value, openAdd: '1' } }); };
onMounted(loadDetail);
const boundTaskPath = route.path;
const boundTaskId = String(route.params.taskId ?? '');
watch(() => route.params.taskId, id => {
  if (route.path !== boundTaskPath) return;
  const next = String(id ?? '');
  if (!next || next === boundTaskId) return;
  loadDetail();
});
</script>

