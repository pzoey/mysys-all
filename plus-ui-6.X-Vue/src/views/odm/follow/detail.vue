<template>
  <div class="p-2" v-loading="loading">
    <el-card shadow="hover" class="mb-[10px]">
      <div class="flex items-center justify-between mb-3 flex-wrap gap-2">
        <div class="flex items-center gap-2 flex-wrap">
          <el-button icon="Back" @click="goBack">返回</el-button>
          <span class="text-lg font-semibold">{{ form.followTitle || '线索任务跟进详情' }}</span>
          <el-tag>{{ execLabel(form.execStatus) }}</el-tag>
          <el-tag type="info">{{ followTypeLabel(form.followType) }}</el-tag>
          <el-tag v-if="form.advanceFlag==='Y'" type="warning">特权提前</el-tag>
          <el-tag v-if="form.overdueDays" type="danger">逾期 {{ form.overdueDays }} 天<span v-if="form.overdueFrozen">（冻结）</span></el-tag>
        </div>
        <div class="flex items-center gap-2 flex-wrap">
          <el-button v-if="form.execStatus==='1'" v-hasPermi="['odm:follow:edit']" @click="doStart">开始执行</el-button>
          <el-button v-if="form.execStatus==='2'" v-hasPermi="['odm:follow:edit']" type="warning" @click="doSubmitAccept">提交验收</el-button>
          <el-button v-if="form.execStatus==='3'" v-hasPermi="['odm:follow:edit']" @click="doReviewing">进入验收中</el-button>
          <el-button v-if="form.execStatus==='3'||form.execStatus==='4'" v-hasPermi="['odm:follow:edit']" type="success" @click="doAccept(true)">验收通过</el-button>
          <el-button v-if="form.execStatus==='3'||form.execStatus==='4'" v-hasPermi="['odm:follow:edit']" type="danger" @click="doAccept(false)">验收驳回</el-button>
          <el-button v-if="form.execStatus!=='5'&&form.execStatus!=='6'" v-hasPermi="['odm:follow:edit']" @click="doCancel">取消</el-button>
          <el-button v-hasPermi="['odm:follow:edit']" type="primary" :loading="saving" @click="save">保存</el-button>
        </div>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="所属任务">
            <el-button v-if="form.taskId" v-hasPermi="[odmPerm.taskQuery]" link type="primary" @click="router.push(odmNav.taskDetail(form.taskId))">{{ form.taskCode }} / {{ form.taskName }}</el-button>
            <span v-else>-</span>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="所属项目">
            <el-button v-if="form.projectId" v-hasPermi="[odmPerm.projectQuery]" link type="primary" @click="router.push(odmNav.projectDetail(form.projectId))">{{ form.projectCode }} / {{ form.projectName }}</el-button>
            <span v-else>-</span>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="客户">
            <el-button v-if="form.customerId" v-hasPermi="[odmPerm.customerList]" link type="primary" @click="router.push({ path: odmNav.customerList, query: { customerId: form.customerId } })">{{ form.customerName || form.customerId }}</el-button>
            <span v-else>{{ form.customerName || '-' }}</span>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="跟进编号" prop="followCode"><el-input v-model="form.followCode" /></el-form-item></el-col>
          <el-col :span="16"><el-form-item label="跟进标题" prop="followTitle"><el-input v-model="form.followTitle" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="跟进类型" prop="followType"><el-select v-model="form.followType" style="width:100%" disabled><el-option v-for="o in followTypeOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="发起人"><span>{{ form.initiatorUserName || form.initiatorUserId || '-' }}</span></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="执行人"><span>{{ form.mainUserName || form.mainUserId || '-' }}</span></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="验收人"><span>{{ form.acceptUserName || form.acceptUserId || '-' }}</span></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="当前主责"><span>{{ form.ownerUserId ? (form.ownerUserName || form.ownerUserId) : '无' }}</span></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="执行状态"><el-input :model-value="execLabel(form.execStatus)" disabled /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="期望完成" prop="planCompleteDate"><el-date-picker v-model="form.planCompleteDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="内部完成"><el-input :model-value="form.completeDate || '-'" disabled /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="验收通过时间"><el-input :model-value="form.acceptTime || '-'" disabled /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="暂停累计天"><el-input :model-value="String(form.pauseDaysAccum ?? 0)" disabled /></el-form-item></el-col>
          <el-col :span="24" v-if="form.advanceFlag==='Y'"><el-form-item label="提前原因"><el-input :model-value="form.advanceReason || '-'" disabled type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="请求说明" prop="requestNote"><el-input v-model="form.requestNote" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="回复说明" prop="responseNote"><el-input v-model="form.responseNote" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="验收说明" prop="confirmNote"><el-input v-model="form.confirmNote" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="差异字段" name="diff">
          <el-form label-width="120px" class="max-w-3xl">
            <template v-if="form.followType==='1'">
              <el-form-item label="方案类型"><el-input v-model="form.designType" placeholder="design_type" /></el-form-item>
            </template>
            <template v-else-if="form.followType==='3'">
              <el-form-item label="打样类型"><el-input v-model="form.sampleType" placeholder="sample_type" /></el-form-item>
            </template>
            <template v-else-if="form.followType==='2'">
              <el-form-item label="销售商品">
                <div class="flex w-full gap-2">
                <el-select v-model="(form as any).salesProductId" clearable filterable style="width:100%">
                  <el-option v-for="p in productOptions" :key="p.productId" :label="`${p.productCode || ''} / ${p.productName} / V${p.versionNo}${p.isEffective==='1'?'（有效）':''}`" :value="p.productId" :disabled="p.isEffective!=='1' && String(p.productId)!==String((form as any).salesProductId)" />
                </el-select>
                <el-button v-if="(form as any).salesProductId" v-hasPermi="[odmPerm.salesProductQuery]" link type="primary" @click="router.push(odmNav.salesProductDetail((form as any).salesProductId))">打开</el-button>
                </div>
              </el-form-item>
              <el-form-item label="本次报价"><el-input v-model="(form as any).finalPrice" /></el-form-item>
              <el-form-item label="预估成本"><el-input v-model="(form as any).realCost" /></el-form-item>
              <el-form-item label="实际成本"><el-input v-model="(form as any).actCost" /></el-form-item>
              <el-form-item label="目标毛利率"><el-input v-model="(form as any).targetGrossRate" /></el-form-item>
              <el-form-item label="预计数量"><el-input v-model="(form as any).preOrderQty" /></el-form-item>
              <el-alert v-if="form.preOrderQty" class="mb-2" type="info" :closable="false"
                :title="quoteHint" />
            </template>
            <template v-else-if="form.followType==='4'">
              <el-form-item label="订单需求">
                <div class="flex w-full gap-2">
                <el-select v-model="(form as any).orderDemandId" clearable filterable style="width:100%">
                  <el-option v-for="d in demandOptions" :key="d.demandId" :label="`${d.demandCode || d.demandId} / ${d.poNum || '无PO'} / ${d.totalQty || ''}`" :value="d.demandId" />
                </el-select>
                <el-button v-if="(form as any).orderDemandId" v-hasPermi="[odmPerm.orderDemandQuery]" link type="primary" @click="router.push(odmNav.orderDemandDetail((form as any).orderDemandId))">打开</el-button>
                </div>
              </el-form-item>
              <el-form-item label="PO号"><el-input :model-value="(form as any).orderDemandPoNum || form.orderPoNum || '-'" disabled /></el-form-item>
              <el-form-item label="订单数量"><el-input :model-value="String((form as any).orderDemandQty ?? form.orderQty ?? '-')" disabled /></el-form-item>
              <el-form-item label="下单日期"><el-input :model-value="(form as any).orderDemandOrderDate || form.orderDate || '-'" disabled /></el-form-item>
              <el-form-item label="要求交货日"><el-input :model-value="(form as any).orderDemandDeliveryDate || (form as any).requestDeliveryDate || '-'" disabled /></el-form-item>
              <el-form-item label="预计数量"><el-input v-model="(form as any).preOrderQty" /></el-form-item>
            </template>
            <el-empty v-else description="未知跟进类型" />
            <el-button v-hasPermi="['odm:follow:edit']" type="primary" class="mt-2" :loading="saving" @click="save">保存差异字段</el-button>
          </el-form>
        </el-tab-pane>
        <el-tab-pane label="执行与验收" name="exec">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="执行状态">{{ execLabel(form.execStatus) }}</el-descriptions-item>
            <el-descriptions-item label="期望完成">{{ form.planCompleteDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="内部完成(提交验收)">{{ form.completeDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="验收通过时间">{{ form.acceptTime || '-' }}</el-descriptions-item>
            <el-descriptions-item label="验收结果">{{ form.acceptResult==='1'?'通过':(form.acceptResult==='2'?'驳回':'-') }}</el-descriptions-item>
            <el-descriptions-item label="逾期">{{ form.overdueDays != null ? form.overdueDays + '天' : '-' }}{{ form.overdueFrozen ? '（冻结）' : '' }}</el-descriptions-item>
            <el-descriptions-item label="驳回原因" :span="2">{{ form.rejectNote || '-' }}</el-descriptions-item>
            <el-descriptions-item label="请求说明" :span="2">{{ form.requestNote || '-' }}</el-descriptions-item>
            <el-descriptions-item label="回复说明" :span="2">{{ form.responseNote || '-' }}</el-descriptions-item>
            <el-descriptions-item label="验收说明" :span="2">{{ form.confirmNote || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane label="责任/协同" name="party">
          <OdmPartyPanel v-if="form.followId" biz-type="follow" :biz-id="form.followId" />
        </el-tab-pane>
        <el-tab-pane label="附件" name="files">
          <OdmFilePanel v-if="form.followId" biz-type="follow" :biz-id="form.followId" />
        </el-tab-pane>
        <el-tab-pane label="归属任务" name="task">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="任务ID">{{ form.taskId }}</el-descriptions-item>
            <el-descriptions-item label="任务"><el-button v-hasPermi="[odmPerm.taskQuery]" link type="primary" @click="router.push(odmNav.taskDetail(form.taskId))">{{ form.taskCode }} / {{ form.taskName }}</el-button></el-descriptions-item>
            <el-descriptions-item label="项目"><el-button v-hasPermi="[odmPerm.projectQuery]" link type="primary" @click="router.push(odmNav.projectDetail(form.projectId))">{{ form.projectCode }} / {{ form.projectName }}</el-button></el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane label="流程记录" name="flow">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="流程状态">{{ form.wfStatus || '-' }}</el-descriptions-item>
            <el-descriptions-item label="流程编码">{{ form.wfFlowCode || '-' }}</el-descriptions-item>
            <el-descriptions-item label="流程实例">{{ form.wfInstanceId || '尚未接入流程' }}</el-descriptions-item>
          </el-descriptions>
          <div class="mt-3">
            <el-button type="primary" :disabled="!form.followId" @click="openFlowRecord">查看流程图与审批记录</el-button>
          </div>
        </el-tab-pane>
      </el-tabs>
    <approval-record ref="approvalRecordRef" />
    </el-card>
  </div>
</template>
<script setup lang="ts" name="OdmFollowDetail">
import { acceptOdmFollow, cancelOdmFollow, changeOdmFollowExecStatus, getOdmFollow, submitOdmFollowAccept, updateOdmFollow } from '@/api/odm/follow';
import type { OdmFollowVO } from '@/api/odm/follow/types';
import { listOdmSalesProductByTask } from '@/api/odm/salesProduct';
import type { OdmSalesProductVO } from '@/api/odm/salesProduct/types';
import { listOdmOrderDemandByTask } from '@/api/odm/orderDemand';
import type { OdmOrderDemandVO } from '@/api/odm/orderDemand/types';
import OdmPartyPanel from '@/views/odm/components/OdmPartyPanel.vue';
import OdmFilePanel from '@/views/odm/components/OdmFilePanel.vue';
import ApprovalRecord from '@/components/Process/approvalRecord.vue';
import { odmNav, odmPerm } from '@/views/odm/objectNav';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute(); const router = useRouter();
const followTypeOptions = [{ v: '1', l: '方案设计' }, { v: '2', l: '产品报价' }, { v: '3', l: '产品打样' }, { v: '4', l: '订单需求评审' }];
const execOptions = [{ v: '1', l: '待执行' }, { v: '2', l: '执行中' }, { v: '3', l: '待验收' }, { v: '4', l: '验收中' }, { v: '5', l: '已完成' }, { v: '6', l: '已取消' }];
const followTypeLabel = (v?: string) => followTypeOptions.find((o) => o.v === v)?.l || v || '-';
const execLabel = (v?: string) => execOptions.find((o) => o.v === v)?.l || v || '-';
const loading = ref(false); const saving = ref(false); const activeTab = ref('diff');
const formRef = ref<ElFormInstance>(); const form = ref<OdmFollowVO>({} as OdmFollowVO);
const approvalRecordRef = ref<InstanceType<typeof ApprovalRecord>>();
const productOptions = ref<OdmSalesProductVO[]>([]);
const demandOptions = ref<OdmOrderDemandVO[]>([]);
const rules = { followTitle: [{ required: true, message: '标题不能为空', trigger: 'blur' }] };
const pickRouteValue = (v: unknown): string => {
  if (Array.isArray(v)) v = v[0];
  return v == null ? '' : String(v).trim();
};
const isBizId = (v: string) => /^\d+$/.test(v);
const followId = computed(() => {
  const candidates = [route.params.followId, route.query.id, route.query.followId].map(pickRouteValue).filter(Boolean);
  return candidates.find(isBizId) || candidates[0] || '';
});
const quoteHint = computed(() => {
  if (form.value.quoteCompareHint) return form.value.quoteCompareHint;
  if (form.value.quoteTierUnitPrice != null) {
    return `当前有效版本 ${form.value.quoteEffectiveProductName || ''} V${form.value.quoteEffectiveVersionNo || ''}：预计数量命中单价 ${form.value.quoteTierUnitPrice}。本次报价仍由报价人填写，不自动改确认价和客户确认。`;
  }
  return '填写预计数量后，详情按任务当前有效销售商品档价展示对照；本次报价仍由报价人填写。';
});
const loadDetail = async () => {
  if (!followId.value || !isBizId(followId.value)) {
    form.value = {} as OdmFollowVO;
    return;
  }
  loading.value = true;
  try {
    form.value = (await getOdmFollow(followId.value)).data || ({} as OdmFollowVO);
    if (form.value.taskId) {
      productOptions.value = (await listOdmSalesProductByTask(form.value.taskId)).data || [];
      demandOptions.value = (await listOdmOrderDemandByTask(form.value.taskId)).data || [];
    }
  } finally { loading.value = false; }
};
const save = () => {
  formRef.value?.validate(async (ok: boolean) => {
    if (!ok) return; saving.value = true;
    try {
      const payload: any = { ...form.value };
      delete payload.overdueDays; delete payload.overdueFrozen; delete payload.taskCode; delete payload.taskName;
      delete payload.projectCode; delete payload.projectName; delete payload.customerName;
      await updateOdmFollow(payload); proxy?.$modal.msgSuccess('保存成功'); await loadDetail();
    } finally { saving.value = false; }
  });
};
const doStart = async () => { await changeOdmFollowExecStatus(followId.value, '2'); proxy?.$modal.msgSuccess('已开始执行'); await loadDetail(); };
const doReviewing = async () => { await changeOdmFollowExecStatus(followId.value, '4'); proxy?.$modal.msgSuccess('已进入验收中'); await loadDetail(); };
const doSubmitAccept = async () => { await submitOdmFollowAccept(followId.value); proxy?.$modal.msgSuccess('已提交验收'); await loadDetail(); };
const doAccept = async (pass: boolean) => {
  let note = '';
  if (!pass) {
    const res = await ElMessageBox.prompt('请输入驳回原因', '验收驳回', { confirmButtonText: '确定', cancelButtonText: '取消', inputPattern: /.+/, inputErrorMessage: '驳回原因必填' });
    note = res.value;
  }
  await acceptOdmFollow(followId.value, pass ? 'pass' : 'reject', note);
  proxy?.$modal.msgSuccess(pass ? '验收通过' : '已驳回');
  await loadDetail();
};
const doCancel = async () => {
  await proxy?.$modal.confirm('确认取消该跟进？');
  await cancelOdmFollow(followId.value);
  proxy?.$modal.msgSuccess('已取消');
  await loadDetail();
};
const openFlowRecord = () => {
  approvalRecordRef.value?.init({ businessId: form.value.followId, instanceId: form.value.wfInstanceId });
};
const goBack = () => { router.push(odmNav.followList); };
onMounted(loadDetail);
const boundFollowPath = route.path;
const boundFollowId = followId.value;
watch(followId, id => {
  if (route.path !== boundFollowPath) return;
  if (!id || id === boundFollowId) return;
  loadDetail();
});
</script>
