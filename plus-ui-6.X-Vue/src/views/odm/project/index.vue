<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="编号"><el-input v-model="queryParams.projectCode" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="queryParams.projectName" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item label="客户">
          <el-select v-model="queryParams.customerId" clearable filterable style="width: 180px" @change="handleQuery">
            <el-option v-for="c in customerOptions" :key="c.customerId" :label="c.customerName" :value="c.customerId" />
          </el-select>
        </el-form-item>
        <el-form-item label="管理状态">
          <el-select v-model="queryParams.manageStatus" clearable style="width: 140px">
            <el-option v-for="o in manageStatusOptions" :key="o.v" :label="o.l" :value="o.v" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <template #header>
        <el-button v-hasPermi="['odm:project:add']" type="primary" plain icon="Plus" @click="handleAdd">新增ODM项目</el-button>
        <el-button v-hasPermi="['odm:project:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </template>
      <el-table v-loading="loading" border :data="dataList" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="编号" prop="projectCode" min-width="120">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">{{ row.projectCode }}</el-button>
          </template>
        </el-table-column>
        <el-table-column label="名称" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column label="客户" prop="customerName" min-width="120" show-overflow-tooltip />
        <el-table-column label="品牌" prop="brandName" min-width="100" show-overflow-tooltip />
        <el-table-column label="销售目的地" prop="salesCountryName" min-width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ row.salesCountryName || row.salesToCountry || '-' }}</template>
        </el-table-column>
        <el-table-column label="阶段" prop="projectStage" width="90" align="center">
          <template #default="{ row }">{{ stageLabel(row.projectStage) }}</template>
        </el-table-column>
        <el-table-column label="管理状态" prop="manageStatus" width="100" align="center">
          <template #default="{ row }">{{ manageLabel(row.manageStatus) }}</template>
        </el-table-column>
        <el-table-column label="币种" prop="currency" width="80" align="center" />
        <el-table-column label="目标金额" prop="targetAmount" width="110" align="right" />
        <el-table-column label="操作" width="150" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="['odm:project:query']" link type="primary" @click="goDetail(row)">详情</el-button>
            <el-button v-hasPermi="['odm:project:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
            <el-button v-hasPermi="['odm:project:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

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
  </div>
</template>
<script setup lang="ts" name="OdmProject">
import { optionOdmBrand } from '@/api/odm/brand';
import type { OdmBrandVO } from '@/api/odm/brand/types';
import { optionOdmCountry } from '@/api/odm/country';
import type { OdmCountryVO } from '@/api/odm/country/types';
import { optionOdmCustomer } from '@/api/odm/customer';
import type { OdmCustomerVO } from '@/api/odm/customer/types';
import { addOdmProject, delOdmProject, getOdmProject, listOdmProject, updateOdmProject } from '@/api/odm/project';
import type { OdmProjectForm, OdmProjectQuery, OdmProjectVO } from '@/api/odm/project/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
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
const loading = ref(true); const total = ref(0); const dataList = ref<OdmProjectVO[]>([]);
const customerOptions = ref<OdmCustomerVO[]>([]); const brandOptions = ref<OdmBrandVO[]>([]); const countryOptions = ref<OdmCountryVO[]>([]);
const ids = ref<Array<string | number>>([]); const multiple = ref(true); const hasTasks = ref(false);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmProjectForm = { projectCode: '', projectName: '', projectStage: '1', manageStatus: '1', currency: 'USD', status: '0' };
const form = ref<OdmProjectForm & { salesToCountry?: string }>({ ...initForm });
const queryParams = reactive<OdmProjectQuery>({ pageNum: 1, pageSize: 10 });
const rules = { projectCode: [{ required: true, message: '编号不能为空', trigger: 'blur' }], projectName: [{ required: true, message: '名称不能为空', trigger: 'blur' }] };
const getList = async () => { loading.value = true; const res = await listOdmProject(queryParams); dataList.value = res.data.rows; total.value = res.data.total; loading.value = false; };
const handleQuery = () => { queryParams.pageNum = 1; getList(); };
const resetQuery = () => { queryParams.pageNum = 1; queryParams.pageSize = 10; queryParams.projectCode = undefined; queryParams.projectName = undefined; queryParams.customerId = undefined; queryParams.manageStatus = undefined; getList(); };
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
    proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; await getList();
  });
};
const handleDelete = async (row?: OdmProjectVO) => {
  const delIds = row?.projectId || ids.value;
  await proxy?.$modal.confirm('确认删除？'); await delOdmProject(delIds); proxy?.$modal.msgSuccess('删除成功'); await getList();
};
const goDetail = (row: OdmProjectVO) => { router.push(`/odm/project-detail/${row.projectId}`); };
onMounted(async () => {
  customerOptions.value = (await optionOdmCustomer()).data || [];
  countryOptions.value = (await optionOdmCountry()).data || [];
  await getList();
});
</script>
