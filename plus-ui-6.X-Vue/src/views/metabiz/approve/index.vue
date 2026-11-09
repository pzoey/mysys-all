<template>
  <div class="p-2">
    <el-card shadow="never" class="mb-[10px]">
      <approvalButton
        @submitForm="() => undefined"
        @approvalVerifyOpen="approvalVerifyOpen"
        @handleApprovalRecord="handleApprovalRecord"
        :buttonLoading="buttonLoading"
        :id="pkId"
        :business-id="businessId"
        :instance-id="routeParams.instanceId"
        :status="rowStatus"
        :pageType="routeParams.type"
        :mode="false"
      />
    </el-card>
    <el-card shadow="never" class="metabiz-approve-body" v-loading="loading">
      <el-form v-if="ready" :model="form" label-width="100px">
        <MetaApproveLayout
          ref="layoutRef"
          :layout="approveLayout"
          :fields="fields"
          :form="form"
          :pk-value="pkId"
          :stale-fields="staleFields"
          :field-edit-map="fieldEditMap"
        />
        <div v-if="routeParams.type !== 'view' && editableCodes.length" class="metabiz-approve-actions">
          <el-button type="primary" :loading="saving" @click="saveEditable">保存可填字段</el-button>
        </div>
      </el-form>
      <el-empty v-else-if="!loading" description="无法加载审批上下文" />
    </el-card>
    <submitVerify ref="submitVerifyRef" :task-variables="taskVariables" @submit-callback="submitCallback" />
    <approvalRecord ref="approvalRecordRef" />
  </div>
</template>

<script setup name="MetaBizApprove" lang="ts">
import { useRoute } from 'vue-router';
import type { MetaField, MetaLayout } from '@/api/metabiz/types';
import { getApproveContext, patchApproveFields } from '@/api/metabiz/workflow';
import MetaApproveLayout from '@/components/metabiz/MetaApproveLayout.vue';
import ApprovalButton from '@/components/Process/approvalButton.vue';
import ApprovalRecord from '@/components/Process/approvalRecord.vue';
import SubmitVerify from '@/components/Process/submitVerify.vue';
import modal from '@/plugins/modal';
import tab from '@/plugins/tab';

const route = useRoute();
const loading = ref(true);
const saving = ref(false);
const buttonLoading = ref(false);
const ready = ref(false);
const businessId = ref('');
const flowCode = ref('');
const pkId = ref<string | number>('');
const form = ref<Record<string, any>>({});
const fields = ref<MetaField[]>([]);
const approveLayout = ref<MetaLayout | null>(null);
const staleFields = ref<string[]>([]);
const fieldEditMap = ref<Record<string, boolean>>({});
const rowStatus = ref('waiting');
const taskVariables = ref<Record<string, any>>({});
const layoutRef = ref<InstanceType<typeof MetaApproveLayout>>();
const submitVerifyRef = ref<InstanceType<typeof SubmitVerify>>();
const approvalRecordRef = ref<InstanceType<typeof ApprovalRecord>>();
const routeParams = ref<Record<string, any>>({});

const editableCodes = computed(() => layoutRef.value?.collectEditable?.() || []);

const parseApproveForm = (raw: string | null | undefined): MetaLayout | null => {
  if (!raw) return null;
  try {
    const j = typeof raw === 'string' ? JSON.parse(raw) : raw;
    // approveForm 可能是 { layout, fieldModes } 或直接 layout
    if (j.layout) return j.layout as MetaLayout;
    if (j.approveForm?.layout) return j.approveForm.layout as MetaLayout;
    if (j.blocks) return j as MetaLayout;
    return null;
  } catch {
    return null;
  }
};

const load = async () => {
  loading.value = true;
  ready.value = false;
  try {
    routeParams.value = { ...route.query };
    businessId.value = String(route.query.id || '');
    if (!businessId.value || !businessId.value.includes(':')) {
      modal.msgError('businessId 无效（应为 apiCode:主键）');
      return;
    }
    const res: any = await getApproveContext(businessId.value, flowCode.value || undefined);
    const data = res.data || {};
    flowCode.value = data.bind?.flowCode || '';
    form.value = { ...(data.row || {}) };
    pkId.value = data.id;
    rowStatus.value = data.row?.wfStatus || 'waiting';
    staleFields.value = data.staleFields || [];
    const fmap: Record<string, boolean> = {};
    const fl: MetaField[] = [];
    const fieldBag = data.fields || {};
    for (const code of Object.keys(fieldBag)) {
      const f = fieldBag[code];
      fl.push({
        fieldCode: f.fieldCode,
        fieldLabel: f.fieldLabel,
        widget: f.widget,
        dataType: f.dataType,
        refApiCode: f.refApiCode,
        refLabelField: f.refLabelField,
        extJson: f.extJson,
        formShow: true
      } as MetaField);
      fmap[code] = !!f.canEdit;
    }
    fields.value = fl;
    fieldEditMap.value = fmap;
    approveLayout.value = parseApproveForm(data.bind?.approveForm);
    ready.value = true;
  } catch (e: any) {
    modal.msgError(e?.message || '加载审批页失败');
  } finally {
    loading.value = false;
  }
};

const saveEditable = async () => {
  const codes = layoutRef.value?.collectEditable?.() || [];
  if (!codes.length) {
    modal.msgWarning('无可填字段');
    return;
  }
  await modal.confirm('确认保存可填字段？');
  const values: Record<string, any> = {};
  for (const c of codes) values[c] = form.value[c];
  saving.value = true;
  try {
    await patchApproveFields({ businessId: businessId.value, flowCode: flowCode.value, values });
    modal.msgSuccess('已保存');
  } finally {
    saving.value = false;
  }
};

const approvalVerifyOpen = () => {
  submitVerifyRef.value?.openDialog?.(String(routeParams.value.taskId));
};
const handleApprovalRecord = () => {
  approvalRecordRef.value?.init?.(routeParams.value.instanceId);
};
const submitCallback = async () => {
  await tab.closePage(route);
};

onMounted(load);
</script>

<style scoped>
.metabiz-approve-body {
  height: 78vh;
  overflow-y: auto;
}
.metabiz-approve-actions {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--el-border-color-lighter);
  text-align: right;
}
</style>
