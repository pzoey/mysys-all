<template>
  <div class="p-2">
    <div class="odm-grid-page__head">
      <h2 class="odm-grid-page__title">ODM 项目</h2>
      <div>
        <el-button v-hasPermi="['odm:project:add']" type="primary" plain icon="Plus" @click="handleAdd">新增ODM项目</el-button>
        <el-button v-hasPermi="['odm:project:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </div>
    </div>
    <BizDataGrid
      ref="gridRef"
      column-storage-key="odm-project"
      keyword-placeholder="搜索编号、名称、客户"
      row-key="projectId"
      :columns="columns"
      :data="dataList"
      :loading="loading"
      :total="total"
      action-width="220"
      @query="loadList"
      @selection-change="onSel"
    >
      <template #projectCode="{ row }">
        <el-button link type="primary" @click="goDetail(row)">{{ row.projectCode }}</el-button>
      </template>
      <template #projectStage="{ row }">{{ stageLabel(row.projectStage) }}</template>
      <template #manageStatus="{ row }">{{ manageLabel(row.manageStatus) }}</template>
      <template #salesCountryName="{ row }">{{ row.salesCountryName || row.salesToCountry || '-' }}</template>
      <template #actions="{ row }">
        <el-button v-hasPermi="[odmPerm.projectQuery]" link type="primary" @click="goDetail(row)">详情</el-button>
        <el-button v-hasPermi="[odmPerm.taskList]" link type="primary" @click="goTasks(row)">任务</el-button>
        <el-button v-hasPermi="['odm:project:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
        <el-button v-hasPermi="['odm:project:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
      </template>
    </BizDataGrid>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="820px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="项目编号" prop="projectCode"><el-input v-model="form.projectCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="项目名称" prop="projectName"><el-input v-model="form.projectName" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="客户" prop="customerId">
              <el-select v-model="form.customerId" filterable style="width:100%" :disabled="!!form.projectId && hasTasks" @change="onCustomerChange">
                <el-option v-for="c in customerOptions" :key="c.customerId" :label="c.customerName" :value="c.customerId" />
              </el-select>
              <div v-if="form.projectId && hasTasks" class="text-xs text-gray-400 mt-1">已有下属线索任务，禁止更换客户</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品牌" prop="brandId">
              <el-select v-model="form.brandId" filterable clearable style="width:100%" :disabled="!form.customerId" @change="onBrandChange">
                <el-option v-for="b in brandOptions" :key="b.brandId" :label="b.brandName" :value="b.brandId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="销售目的地" prop="salesCountryId">
              <el-select v-model="form.salesCountryId" filterable clearable style="width:100%" @change="onSalesCountryChange">
                <el-option v-for="c in countryOptions" :key="c.countryId" :label="c.countryName" :value="c.countryId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.projectId && form.salesToCountry">
            <el-form-item label="历史销售国家"><el-input :model-value="form.salesToCountry as any" disabled /></el-form-item>
          </el-col>
          <el-col v-for="role in projectRoles" :key="role.field" :span="8">
            <el-form-item :label="role.label" :prop="role.field">
              <el-button @click="pickRole(role.field)">选择人员</el-button>
              <span class="ml-2">{{ pickedNames[String(form[role.field])] || (form as any)[role.name] || form[role.field] || '未选择' }}</span>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="项目阶段" prop="projectStage"><el-select v-model="form.projectStage" style="width:100%"><el-option v-for="o in stageOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="管理状态" prop="manageStatus"><el-select v-model="form.manageStatus" style="width:100%"><el-option v-for="o in manageStatusOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="年度" prop="projectYear"><el-input v-model="form.projectYear" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="币种" prop="currency"><el-select v-model="form.currency" style="width:100%"><el-option label="USD" value="USD" /><el-option label="CNY" value="CNY" /><el-option label="EUR" value="EUR" /><el-option label="GBP" value="GBP" /><el-option label="AUD" value="AUD" /></el-select></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="计划完成" prop="planCompleteDate"><el-date-picker v-model="form.planCompleteDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="目标数量" prop="targetQty"><el-input v-model="form.targetQty" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="目标金额" prop="targetAmount"><el-input v-model="form.targetAmount" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="项目说明" prop="projectDesc"><el-input v-model="form.projectDesc" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">确定</el-button>
        <el-button @click="dialog.visible=false">取消</el-button>
      </template>
    </el-dialog>
    <UserSelect ref="userSelectRef" :multiple="false" :data="form[pickingRole]" @confirm-call-back="onRolePicked" />
  </div>
</template>
<script setup lang="ts" name="OdmProject">
import UserSelect from '@/components/UserSelect/index.vue';
import type { UserVO } from '@/api/system/user/types';
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type { BizGridColumn, GridFilterCondition, GridQueryState } from '@/components/BizDataGrid/types';
import { useGridRequest } from '@/hooks/table/useGridQuery';
import { idFilter, odmNav, odmPerm, queryText } from '@/views/odm/objectNav';
import { optionOdmBrand } from '@/api/odm/brand';
import type { OdmBrandVO } from '@/api/odm/brand/types';
import { optionOdmCountry } from '@/api/odm/country';
import type { OdmCountryVO } from '@/api/odm/country/types';
import { optionOdmCustomer } from '@/api/odm/customer';
import type { OdmCustomerVO } from '@/api/odm/customer/types';
import { addOdmProject, delOdmProject, getOdmProject, listOdmProject, updateOdmProject } from '@/api/odm/project';
import type { OdmProjectForm, OdmProjectQuery, OdmProjectVO } from '@/api/odm/project/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const router = useRouter();
const stageOptions = [
  { v: '1', l: '需求沟通' }, { v: '2', l: '方案' }, { v: '3', l: '打样' }, { v: '4', l: '报价' },
  { v: '5', l: '下单' }, { v: '6', l: '生产' }, { v: '7', l: '完结' }
];
const manageStatusOptions = [
  { v: '1', l: '待启动' }, { v: '2', l: '进行中' }, { v: '3', l: '已暂停' }, { v: '4', l: '已完成' }, { v: '5', l: '已终止' }
];
const stageLabel = (v?: string) => stageOptions.find((o) => o.v === v)?.l || v || '-';
const manageLabel = (v?: string) => manageStatusOptions.find((o) => o.v === v)?.l || v || '-';
const customerOptions = ref<OdmCustomerVO[]>([]);
const brandOptions = ref<OdmBrandVO[]>([]);
const countryOptions = ref<OdmCountryVO[]>([]);
const gridRef = ref<{ refresh: () => void; upsertExternalFilter: (condition: GridFilterCondition) => void }>();
const ids = ref<Array<string | number>>([]);
const multiple = ref(true);
const hasTasks = ref(false);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmProjectForm = { projectCode: '', projectName: '', projectStage: '1', manageStatus: '1', currency: 'USD', status: '0' };
const form = ref<OdmProjectForm & { salesToCountry?: string }>({ ...initForm });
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

const columns = computed<BizGridColumn[]>(() => [
  { field: 'projectCode', title: '编号', minWidth: 140, sortable: true, filterable: true, filterType: 'text', operators: ['contains', 'eq'], slot: 'projectCode' },
  { field: 'projectName', title: '名称', minWidth: 160, sortable: true, filterable: true, filterType: 'text', operators: ['contains', 'eq'] },
  {
    field: 'customerName',
    title: '客户',
    minWidth: 140,
    sortable: true,
    sortField: 'customerName',
    filterable: true,
    filterField: 'customerId',
    filterType: 'remote',
    options: customerOptions.value.map(item => ({ label: item.customerName, value: item.customerId }))
  },
  { field: 'brandName', title: '品牌', minWidth: 120 },
  { field: 'salesCountryName', title: '销售目的地', minWidth: 120, slot: 'salesCountryName' },
  { field: 'projectStage', title: '阶段', width: 110, align: 'center', sortable: true, slot: 'projectStage' },
  {
    field: 'manageStatus',
    title: '管理状态',
    width: 130,
    align: 'center',
    sortable: true,
    filterable: true,
    filterType: 'enum',
    slot: 'manageStatus',
    options: manageStatusOptions.map(item => ({ label: item.l, value: item.v }))
  },
  { field: 'currency', title: '币种', width: 80, align: 'center' },
  { field: 'targetAmount', title: '目标金额', width: 120, align: 'right' }
]);

const toProjectQuery = (state: GridQueryState): OdmProjectQuery => {
  const query: OdmProjectQuery = {
    pageNum: state.pageNum,
    pageSize: state.pageSize,
    keyword: state.keyword
  };
  if (state.sort) {
    query.orderByColumn = state.sort.field;
    query.isAsc = state.sort.order;
  }
  state.filters.forEach(filter => {
    if (filter.field === 'projectCode') {
      query.projectCode = String(filter.value ?? '');
      query.projectCodeMatch = filter.operator === 'eq' ? 'eq' : 'like';
    } else if (filter.field === 'projectName') {
      query.projectName = String(filter.value ?? '');
      query.projectNameMatch = filter.operator === 'eq' ? 'eq' : 'like';
    } else if (filter.field === 'customerId' && filter.value != null && filter.value !== '') {
      query.customerId = filter.value as string | number;
    } else if (filter.field === 'brandId' && filter.value != null && filter.value !== '') {
      query.brandId = filter.value as string | number;
    } else if (filter.field === 'salesCountryId' && filter.value != null && filter.value !== '') {
      query.salesCountryId = filter.value as string | number;
    } else if (filter.field === 'manageStatus') {
      const values = Array.isArray(filter.value) ? filter.value : [filter.value];
      query.manageStatuses = values.map(item => String(item)).filter(Boolean).join(',');
    }
  });
  return query;
};

const { rows: dataList, total, loading, load } = useGridRequest<OdmProjectVO>(async state => {
  const res = await listOdmProject(toProjectQuery(state));
  return { rows: res.data?.rows || [], total: res.data?.total || 0 };
});
const loadList = (state: GridQueryState) => load(state);

const onSel = (sel: OdmProjectVO[]) => { ids.value = sel.map((i) => i.projectId); multiple.value = !sel.length; };
const loadBrands = async (customerId?: string | number) => {
  if (!customerId) { brandOptions.value = []; return; }
  brandOptions.value = (await optionOdmBrand(customerId)).data || [];
};
const onCustomerChange = async (id?: string | number) => {
  form.value.brandId = undefined; form.value.brandName = undefined;
  const c = customerOptions.value.find((x) => x.customerId === id);
  form.value.customerName = c?.customerName;
  await loadBrands(id);
};
const onBrandChange = (id?: string | number) => {
  const b = brandOptions.value.find((x) => x.brandId === id);
  form.value.brandName = b?.brandName;
};
const onSalesCountryChange = (id?: string | number) => {
  const c = countryOptions.value.find((x) => x.countryId === id);
  form.value.salesCountryName = c?.countryName;
};
const handleAdd = async () => {
  form.value = { ...initForm }; hasTasks.value = false; brandOptions.value = [];
  dialog.visible = true; dialog.title = '新增ODM项目';
};
const handleUpdate = async (row: OdmProjectVO) => {
  const res = await getOdmProject(row.projectId);
  form.value = { ...initForm, ...res.data };
  hasTasks.value = !!res.data.hasTasks;
  await loadBrands(form.value.customerId);
  dialog.visible = true; dialog.title = '修改ODM项目';
};
const submitForm = () => {
  formRef.value?.validate(async (ok: boolean) => {
    if (!ok) return;
    const payload = { ...form.value } as any;
    delete payload.salesToCountry;
    if (payload.projectId) await updateOdmProject(payload); else await addOdmProject(payload);
    proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false;
    gridRef.value?.refresh();
  });
};
const handleDelete = async (row?: OdmProjectVO) => {
  const delIds = row?.projectId || ids.value;
  await proxy?.$modal.confirm('确认删除？'); await delOdmProject(delIds); proxy?.$modal.msgSuccess('删除成功');
  gridRef.value?.refresh();
};
const goDetail = (row: OdmProjectVO) => { router.push(odmNav.projectDetail(row.projectId)); };
const goTasks = (row: OdmProjectVO) => { router.push({ path: odmNav.taskList, query: { projectId: row.projectId } }); };
onMounted(async () => {
  customerOptions.value = (await optionOdmCustomer()).data || [];
  countryOptions.value = (await optionOdmCountry()).data || [];
  const customerId = queryText(route.query, 'customerId');
  const brandId = queryText(route.query, 'brandId');
  const salesCountryId = queryText(route.query, 'salesCountryId');
  if (customerId) {
    const customer = customerOptions.value.find(item => String(item.customerId) === customerId);
    const filter = idFilter('customerId', '客户', customerId);
    if (customer) {
      filter.displayValue = customer.customerName;
    }
    gridRef.value?.upsertExternalFilter(filter);
  }
  if (brandId) {
    gridRef.value?.upsertExternalFilter(idFilter('brandId', '品牌', brandId));
  }
  if (salesCountryId) {
    const country = countryOptions.value.find(item => String(item.countryId) === salesCountryId);
    const filter = idFilter('salesCountryId', '销售目的地', salesCountryId);
    if (country) {
      filter.displayValue = country.countryName;
    }
    gridRef.value?.upsertExternalFilter(filter);
  }
});
</script>

<style scoped>
.odm-grid-page__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.odm-grid-page__title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}
</style>
