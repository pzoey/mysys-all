<template>
  <div class="p-2">
    <div class="odm-grid-page__head">
      <h2 class="odm-grid-page__title">客户</h2>
      <div>
        <el-button v-hasPermi="['odm:customer:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        <el-button v-hasPermi="['odm:customer:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </div>
    </div>
    <BizDataGrid
      ref="gridRef"
      column-storage-key="odm-customer"
      row-key="customerId"
      :show-keyword="false"
      :columns="columns"
      :data="dataList"
      :loading="loading"
      :total="total"
      action-width="280"
      @query="loadList"
      @selection-change="onSel"
    >
      <template #status="{ row }">
        <el-tag :type="row.status === '0' ? 'success' : 'info'">{{ row.status === '0' ? '正常' : '停用' }}</el-tag>
      </template>
      <template #actions="{ row }">
        <el-button v-hasPermi="['odm:customer:query']" link type="primary" @click="router.push('/odm/customer-detail/'+row.customerId)">详情</el-button>
        <el-button v-hasPermi="[odmPerm.brandList]" link type="primary" @click="goBrands(row)">品牌</el-button>
        <el-button v-hasPermi="[odmPerm.projectList]" link type="primary" @click="goProjects(row)">项目</el-button>
        <el-button v-hasPermi="['odm:customer:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
        <el-button v-hasPermi="['odm:customer:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
      </template>
    </BizDataGrid>
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="720px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="客户代码" prop="customerCode"><el-input v-model="form.customerCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="客户名称" prop="customerName"><el-input v-model="form.customerName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="注册国家" prop="countryId">
            <el-select v-model="form.countryId" clearable filterable style="width:100%"><el-option v-for="c in countryOptions" :key="c.countryId" :label="c.countryName" :value="c.countryId" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="电话" prop="phone"><el-input v-model="form.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="币种" prop="currency"><el-input v-model="form.currency" placeholder="USD/CNY" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="地址" prop="address"><el-input v-model="form.address" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer><el-button type="primary" @click="submitForm">确定</el-button><el-button @click="dialog.visible=false">取消</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmCustomer">
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type { BizGridColumn, GridFilterCondition, GridQueryState } from '@/components/BizDataGrid/types';
import { useGridRequest } from '@/hooks/table/useGridQuery';
import { idFilter, odmNav, odmPerm, queryText } from '@/views/odm/objectNav';
import { optionOdmCountry } from '@/api/odm/country';
import type { OdmCountryVO } from '@/api/odm/country/types';
import { addOdmCustomer, delOdmCustomer, getOdmCustomer, listOdmCustomer, updateOdmCustomer } from '@/api/odm/customer';
import type { OdmCustomerForm, OdmCustomerQuery, OdmCustomerVO } from '@/api/odm/customer/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const router = useRouter();
const gridRef = ref<{ refresh: () => void; upsertExternalFilter: (condition: GridFilterCondition) => void }>();
const countryOptions = ref<OdmCountryVO[]>([]);
const ids = ref<Array<string | number>>([]);
const multiple = ref(true);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmCustomerForm = { customerCode: '', customerName: '', status: '0' };
const form = ref<OdmCustomerForm>({ ...initForm });
const rules = { customerCode: [{ required: true, message: '代码不能为空', trigger: 'blur' }], customerName: [{ required: true, message: '名称不能为空', trigger: 'blur' }] };
const statusOptions = [
  { label: '正常', value: '0' },
  { label: '停用', value: '1' }
];
const sortFields = ['customerCode', 'customerName', 'countryName', 'phone', 'currency', 'status'];
const columns = computed<BizGridColumn[]>(() => [
  { field: 'customerCode', title: '代码', minWidth: 110, sortable: true, filterable: true, filterType: 'text', operators: ['contains'] },
  { field: 'customerName', title: '名称', minWidth: 160, sortable: true, filterable: true, filterType: 'text', operators: ['contains'] },
  {
    field: 'countryName',
    title: '注册国',
    minWidth: 120,
    sortable: true,
    filterable: true,
    filterField: 'countryId',
    filterType: 'enum',
    multiple: false,
    options: countryOptions.value.map(item => ({ label: item.countryName, value: item.countryId }))
  },
  { field: 'phone', title: '电话', minWidth: 110, sortable: true },
  { field: 'currency', title: '币种', width: 90, align: 'center', sortable: true },
  { field: 'status', title: '状态', width: 110, align: 'center', sortable: true, filterable: true, filterType: 'enum', multiple: false, options: statusOptions, slot: 'status' }
]);

const singleValue = (value: unknown) => (Array.isArray(value) ? undefined : value);
const toCustomerQuery = (state: GridQueryState): OdmCustomerQuery => {
  const query: OdmCustomerQuery = { pageNum: state.pageNum, pageSize: state.pageSize };
  if (state.sort && sortFields.includes(state.sort.field)) {
    query.orderByColumn = state.sort.field;
    query.isAsc = state.sort.order;
  }
  state.filters.forEach(filter => {
    if (filter.field === 'customerId' && filter.operator === 'eq') {
      const value = singleValue(filter.value);
      if (value != null && value !== '') {
        query.customerId = value as string | number;
      }
    } else if (filter.field === 'customerCode' && filter.operator === 'contains') {
      query.customerCode = String(filter.value ?? '');
    } else if (filter.field === 'customerName' && filter.operator === 'contains') {
      query.customerName = String(filter.value ?? '');
    } else if (filter.field === 'countryId' && filter.operator === 'eq') {
      const value = singleValue(filter.value);
      if (value != null && value !== '') {
        query.countryId = value as string | number;
      }
    } else if (filter.field === 'status' && filter.operator === 'eq') {
      const value = singleValue(filter.value);
      if (value != null && value !== '') {
        query.status = String(value);
      }
    }
  });
  return query;
};

const { rows: dataList, total, loading, load } = useGridRequest<OdmCustomerVO>(async state => {
  const res = await listOdmCustomer(toCustomerQuery(state));
  return { rows: res.data?.rows || [], total: res.data?.total || 0 };
});
const loadList = (state: GridQueryState) => load(state);
const onSel = (sel: OdmCustomerVO[]) => { ids.value = sel.map(item => item.customerId); multiple.value = !sel.length; };
const handleAdd = () => { form.value = { ...initForm }; dialog.visible = true; dialog.title = '新增客户'; };
const handleUpdate = async (row: OdmCustomerVO) => { const res = await getOdmCustomer(row.customerId); form.value = { ...initForm, ...res.data }; dialog.visible = true; dialog.title = '修改客户'; };
const submitForm = () => { formRef.value?.validate(async (ok: boolean) => { if (!ok) return; if (form.value.customerId) await updateOdmCustomer(form.value); else await addOdmCustomer(form.value); proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; gridRef.value?.refresh(); }); };
const handleDelete = async (row?: OdmCustomerVO) => { const delIds = row?.customerId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmCustomer(delIds); proxy?.$modal.msgSuccess('删除成功'); gridRef.value?.refresh(); };
const goBrands = (row: OdmCustomerVO) => { router.push({ path: odmNav.brandList, query: { customerId: row.customerId } }); };
const goProjects = (row: OdmCustomerVO) => { router.push({ path: odmNav.projectList, query: { customerId: row.customerId } }); };
onMounted(async () => {
  countryOptions.value = (await optionOdmCountry()).data || [];
  const countryId = queryText(route.query, 'countryId');
  const customerId = queryText(route.query, 'customerId');
  if (countryId) {
    const country = countryOptions.value.find(item => String(item.countryId) === countryId);
    const filter = idFilter('countryId', '注册国', countryId);
    if (country) {
      filter.displayValue = country.countryName;
    }
    gridRef.value?.upsertExternalFilter(filter);
  }
  if (customerId) {
    gridRef.value?.upsertExternalFilter(idFilter('customerId', '客户', customerId));
  }
});
</script>

<style scoped>
.odm-grid-page__head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.odm-grid-page__title { margin: 0; font-size: 18px; font-weight: 600; }
</style>

