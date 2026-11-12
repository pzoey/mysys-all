<template>
  <div class="p-2" v-loading="loading">
    <el-card shadow="hover" class="mb-[10px]">
      <div class="flex items-center justify-between mb-3">
        <div class="flex items-center gap-2">
          <el-button icon="Back" @click="goBack">返回</el-button>
          <span class="text-lg font-semibold">{{ form.projectName || '项目详情' }}</span>
          <el-tag>{{ manageLabel(form.manageStatus) }}</el-tag>
          <el-tag type="info">{{ stageLabel(form.projectStage) }}</el-tag>
          <el-tag v-if="form.stageProgressPct != null" type="success">阶段进度约 {{ form.stageProgressPct }}%</el-tag>
        </div>
        <div>
          <el-button v-hasPermi="['odm:project:edit']" type="primary" :loading="saving" @click="save">保存</el-button>
        </div>
      </div>
      <el-descriptions :column="4" border class="mb-3">
        <el-descriptions-item label="任务数">{{ form.taskCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="进行中">{{ form.inProgressTaskCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="待验收跟进">{{ form.pendingAcceptFollowCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="逾期任务">{{ form.overdueTaskCount ?? 0 }}</el-descriptions-item>
      </el-descriptions>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="项目编号" prop="projectCode"><el-input v-model="form.projectCode" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="项目名称" prop="projectName"><el-input v-model="form.projectName" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="年度" prop="projectYear"><el-input v-model="form.projectYear" /></el-form-item></el-col>
          <el-col :span="8">
            <el-form-item label="客户" prop="customerId">
              <el-select v-model="form.customerId" filterable style="width:100%" :disabled="!!form.hasTasks" @change="onCustomerChange">
                <el-option v-for="c in customerOptions" :key="c.customerId" :label="c.customerName" :value="c.customerId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="品牌" prop="brandId">
              <el-select v-model="form.brandId" filterable clearable style="width:100%" :disabled="!form.customerId" @change="onBrandChange">
                <el-option v-for="b in brandOptions" :key="b.brandId" :label="b.brandName" :value="b.brandId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="销售目的地" prop="salesCountryId">
              <el-select v-model="form.salesCountryId" filterable clearable style="width:100%" @change="onSalesCountryChange">
                <el-option v-for="c in countryOptions" :key="c.countryId" :label="c.countryName" :value="c.countryId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8" v-if="form.salesToCountry"><el-form-item label="历史销售国家"><el-input v-model="form.salesToCountry" disabled /></el-form-item></el-col>
          <el-col v-for="role in projectRoles" :key="role.field" :span="8">
            <el-form-item :label="role.label" :prop="role.field">
              <el-button @click="pickRole(role.field)">选择人员</el-button>
              <span class="ml-2">{{ pickedNames[String(form[role.field])] || (form as any)[role.name] || form[role.field] || '未选择' }}</span>
            </el-form-item>
          </el-col>
          <el-col :span="8"><el-form-item label="项目阶段" prop="projectStage"><el-select v-model="form.projectStage" style="width:100%"><el-option v-for="o in stageOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="管理状态" prop="manageStatus"><el-select v-model="form.manageStatus" style="width:100%"><el-option v-for="o in manageStatusOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="币种" prop="currency"><el-select v-model="form.currency" style="width:100%"><el-option label="USD" value="USD" /><el-option label="CNY" value="CNY" /><el-option label="EUR" value="EUR" /><el-option label="GBP" value="GBP" /><el-option label="AUD" value="AUD" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="目标数量" prop="targetQty"><el-input v-model="form.targetQty" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="目标金额" prop="targetAmount"><el-input v-model="form.targetAmount" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="计划完成" prop="planCompleteDate"><el-date-picker v-model="form.planCompleteDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="暂停时刻"><el-input :model-value="form.pauseAt || '-'" disabled /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="暂停累计天"><el-input :model-value="String(form.pauseDaysAccum ?? 0)" disabled /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="项目说明" prop="projectDesc"><el-input v-model="form.projectDesc" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
    </el-card>

    <el-card shadow="hover">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="线索任务" name="tasks">
          <div class="mb-2"><el-button v-hasPermi="['odm:task:add']" type="primary" plain icon="Plus" size="small" @click="addTask">新增线索任务</el-button></div>
          <el-table border :data="taskList" v-loading="tabLoading">
            <el-table-column label="编号" prop="taskCode" min-width="110">
              <template #default="{ row }"><el-button link type="primary" @click="goTask(row)">{{ row.taskCode || row.taskId }}</el-button></template>
            </el-table-column>
            <el-table-column label="名称" prop="taskName" min-width="160" show-overflow-tooltip />
            <el-table-column label="类型" width="110" align="center"><template #default="{ row }">{{ taskTypeLabel(row.taskType) }}</template></el-table-column>
            <el-table-column label="阶段" width="100" align="center"><template #default="{ row }">{{ stageLabel(row.businessStage) }}</template></el-table-column>
            <el-table-column label="管理状态" width="100" align="center"><template #default="{ row }">{{ manageLabel(row.manageStatus) }}</template></el-table-column>
            <el-table-column label="逾期" width="90" align="center">
              <template #default="{ row }"><span v-if="row.overdueDays">{{ row.overdueDays }}天<span v-if="row.overdueFrozen">(冻)</span></span><span v-else>-</span></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="跟进汇总" name="follows">
          <el-table border :data="followList" v-loading="tabLoading">
            <el-table-column label="任务" min-width="140"><template #default="{ row }">{{ row.taskCode }} / {{ row.taskName }}</template></el-table-column>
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
        <el-tab-pane label="附件" name="files">
          <OdmFilePanel v-if="form.projectId" biz-type="project" :biz-id="form.projectId" />
        </el-tab-pane>
        <el-tab-pane label="客户/品牌快照" name="snapshot">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="客户">
              <el-button v-if="form.customerId" v-hasPermi="[odmPerm.customerList]" link type="primary" @click="router.push({ path: odmNav.customerList, query: { customerId: form.customerId } })">{{ form.customerName || form.customerId }}</el-button>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item label="品牌">
              <el-button v-if="form.brandId" v-hasPermi="[odmPerm.brandList]" link type="primary" @click="router.push({ path: odmNav.brandList, query: { brandId: form.brandId, customerId: form.customerId } })">{{ form.brandName || form.brandId }}</el-button>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item label="销售目的地">
              <el-button v-if="form.salesCountryId" v-hasPermi="[odmPerm.countryList]" link type="primary" @click="router.push({ path: odmNav.countryList, query: { countryId: form.salesCountryId } })">{{ form.salesCountryName || form.salesToCountry || form.salesCountryId }}</el-button>
              <span v-else>{{ form.salesToCountry || '-' }}</span>
            </el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane v-if="checkPermi(['odm:communication:list'])" label="消息沟通" name="communications">
          <OdmCommunicationPanel v-if="activeTab==='communications' && form.projectId" :customer-id="form.customerId" object-type="project" :object-id="form.projectId" />
        </el-tab-pane>
      </el-tabs>
    </el-card>
    <UserSelect ref="userSelectRef" :multiple="false" :data="form[pickingRole]" @confirm-call-back="onRolePicked" />
  </div>
</template>
<script setup lang="ts" name="OdmProjectDetail">
import UserSelect from '@/components/UserSelect/index.vue';
import type { UserVO } from '@/api/system/user/types';
import { optionOdmBrand } from '@/api/odm/brand';
import type { OdmBrandVO } from '@/api/odm/brand/types';
import { optionOdmCountry } from '@/api/odm/country';
import type { OdmCountryVO } from '@/api/odm/country/types';
import { optionOdmCustomer } from '@/api/odm/customer';
import type { OdmCustomerVO } from '@/api/odm/customer/types';
import { getOdmProject, updateOdmProject } from '@/api/odm/project';
import { checkPermi } from '@/utils/permission';
import OdmCommunicationPanel from '@/views/odm/components/OdmCommunicationPanel.vue';
import OdmFilePanel from '@/views/odm/components/OdmFilePanel.vue';
import type { OdmProjectVO } from '@/api/odm/project/types';
import { listOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { listOdmFollow } from '@/api/odm/follow';
import { odmNav, odmPerm } from '@/views/odm/objectNav';
import type { OdmFollowVO } from '@/api/odm/follow/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute(); const router = useRouter();
const stageOptions = [{ v: '1', l: '需求沟通' }, { v: '2', l: '方案' }, { v: '3', l: '打样' }, { v: '4', l: '报价' }, { v: '5', l: '下单' }, { v: '6', l: '生产' }, { v: '7', l: '完结' }];
const manageStatusOptions = [{ v: '1', l: '待启动' }, { v: '2', l: '进行中' }, { v: '3', l: '已暂停' }, { v: '4', l: '已完成' }, { v: '5', l: '已终止' }];
const taskTypeOptions = [{ v: '1', l: '新产品开发' }, { v: '2', l: '产品升级更新' }, { v: '3', l: '翻单任务' }];
const followTypeOptions = [{ v: '1', l: '方案设计' }, { v: '2', l: '产品报价' }, { v: '3', l: '产品打样' }, { v: '4', l: '订单需求评审' }];
const execOptions = [{ v: '1', l: '待执行' }, { v: '2', l: '执行中' }, { v: '3', l: '待验收' }, { v: '4', l: '验收中' }, { v: '5', l: '已完成' }];
const stageLabel = (v?: string) => stageOptions.find((o) => o.v === v)?.l || v || '-';
const manageLabel = (v?: string) => manageStatusOptions.find((o) => o.v === v)?.l || v || '-';
const taskTypeLabel = (v?: string) => taskTypeOptions.find((o) => o.v === v)?.l || v || '-';
const followTypeLabel = (v?: string) => followTypeOptions.find((o) => o.v === v)?.l || v || '-';
const execLabel = (v?: string) => execOptions.find((o) => o.v === v)?.l || v || '-';
const loading = ref(false); const saving = ref(false); const tabLoading = ref(false);
const activeTab = ref('tasks');
const formRef = ref<ElFormInstance>();
const form = ref<OdmProjectVO>({} as OdmProjectVO);
const customerOptions = ref<OdmCustomerVO[]>([]); const brandOptions = ref<OdmBrandVO[]>([]); const countryOptions = ref<OdmCountryVO[]>([]);
const taskList = ref<OdmTaskVO[]>([]); const followList = ref<OdmFollowVO[]>([]);
const projectRoles = [
  { field: 'arUserId', name: 'arUserName', label: 'AR' },
  { field: 'frUserId', name: 'frUserName', label: 'FR' },
  { field: 'srUserId', name: 'srUserName', label: 'SR' }
] as const;
type ProjectRoleField = typeof projectRoles[number]['field'];
const userSelectRef = ref<InstanceType<typeof UserSelect>>();
const pickingRole = ref<ProjectRoleField>('arUserId');
const pickedNames = reactive<Record<string, string>>({});
const pickRole = async (field: ProjectRoleField) => {
  pickingRole.value = field;
  await nextTick();
  userSelectRef.value?.open();
};
const onRolePicked = (users: UserVO[]) => {
  const user = users[0];
  if (!user) return;
  form.value[pickingRole.value] = user.userId;
  pickedNames[String(user.userId)] = user.nickName || user.userName;
  formRef.value?.validateField(pickingRole.value);
};
const rules = {
  arUserId: [{ required: true, message: '请选择项目AR', trigger: 'change' }],
  frUserId: [{ required: true, message: '请选择项目FR', trigger: 'change' }],
  srUserId: [{ required: true, message: '请选择项目SR', trigger: 'change' }],
  projectCode: [{ required: true, message: '编号不能为空', trigger: 'blur' }], projectName: [{ required: true, message: '名称不能为空', trigger: 'blur' }] };
const projectId = computed(() => route.params.projectId as string);
const loadBrands = async (customerId?: string | number) => {
  if (!customerId) { brandOptions.value = []; return; }
  brandOptions.value = (await optionOdmBrand(customerId)).data || [];
};
const onCustomerChange = async (id?: string | number) => {
  form.value.brandId = undefined as any; form.value.brandName = undefined;
  form.value.customerName = customerOptions.value.find((x) => x.customerId === id)?.customerName;
  await loadBrands(id);
};
const onBrandChange = (id?: string | number) => { form.value.brandName = brandOptions.value.find((x) => x.brandId === id)?.brandName; };
const onSalesCountryChange = (id?: string | number) => { form.value.salesCountryName = countryOptions.value.find((x) => x.countryId === id)?.countryName; };
const loadTabs = async () => {
  if (!projectId.value) return;
  tabLoading.value = true;
  try {
    const [tRes, fRes] = await Promise.all([
      listOdmTask({ pageNum: 1, pageSize: 200, projectId: projectId.value }),
      listOdmFollow({ pageNum: 1, pageSize: 200, projectId: projectId.value })
    ]);
    taskList.value = tRes.data.rows || [];
    followList.value = fRes.data.rows || [];
  } finally { tabLoading.value = false; }
};
const loadDetail = async () => {
  loading.value = true;
  try {
    const res = await getOdmProject(projectId.value);
    form.value = res.data || ({} as OdmProjectVO);
    await loadBrands(form.value.customerId);
    await loadTabs();
  } finally { loading.value = false; }
};
const save = () => {
  formRef.value?.validate(async (ok: boolean) => {
    if (!ok) return;
    saving.value = true;
    try {
      const payload: any = { ...form.value };
      delete payload.salesToCountry; delete payload.hasTasks; delete payload.taskCount;
      delete payload.completedTaskCount; delete payload.inProgressTaskCount;
      delete payload.pendingAcceptFollowCount; delete payload.overdueTaskCount; delete payload.stageProgressPct;
      await updateOdmProject(payload);
      proxy?.$modal.msgSuccess('保存成功');
      await loadDetail();
    } finally { saving.value = false; }
  });
};
const goBack = () => { router.push(odmNav.projectList); };
const goTask = (row: OdmTaskVO) => { router.push(odmNav.taskDetail(row.taskId)); };
const goFollow = (row: OdmFollowVO) => { router.push(odmNav.followDetail(row.followId)); };
const addTask = () => { router.push({ path: odmNav.taskList, query: { projectId: projectId.value, openAdd: '1' } }); };
onMounted(async () => {
  customerOptions.value = (await optionOdmCustomer()).data || [];
  countryOptions.value = (await optionOdmCountry()).data || [];
  await loadDetail();
});
const boundProjectPath = route.path;
const boundProjectId = String(route.params.projectId ?? '');
watch(() => route.params.projectId, id => {
  if (route.path !== boundProjectPath) return;
  const next = String(id ?? '');
  if (!next || next === boundProjectId) return;
  loadDetail();
});
</script>

