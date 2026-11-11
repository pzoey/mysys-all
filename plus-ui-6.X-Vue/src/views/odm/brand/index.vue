<template>
  <div class="p-2">
    <div class="odm-grid-page__head">
      <h2 class="odm-grid-page__title">品牌</h2>
      <div>
        <el-button v-hasPermi="['odm:brand:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        <el-button v-hasPermi="['odm:brand:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </div>
    </div>
    <BizDataGrid
      ref="gridRef"
      column-storage-key="odm-brand"
      row-key="brandId"
      :show-keyword="false"
      :columns="columns"
      :data="dataList"
      :loading="loading"
      :total="total"
      action-width="200"
      @query="loadList"
      @selection-change="onSel"
    >
      <template #status="{ row }">
        <el-tag :type="row.status === '0' ? 'success' : 'info'">{{ row.status === '0' ? '正常' : '停用' }}</el-tag>
      </template>
      <template #customer="{ row }">
        <el-button v-if="row.customerId" v-hasPermi="[odmPerm.customerList]" link type="primary" @click="goCustomer(row)">{{ row.customerName || row.customerId }}</el-button>
        <span v-else>{{ row.customerName || '-' }}</span>
      </template>
      <template #actions="{ row }">
        <el-button v-hasPermi="[odmPerm.projectList]" link type="primary" @click="goProjects(row)">项目</el-button>
        <el-button v-hasPermi="['odm:brand:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
        <el-button v-hasPermi="['odm:brand:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
      </template>
    </BizDataGrid>
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="640px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属客户" prop="customerId">
          <el-select v-model="form.customerId" filterable style="width:100%"><el-option v-for="c in customerOptions" :key="c.customerId" :label="c.customerName" :value="c.customerId" /></el-select>
        </el-form-item>
        <el-form-item label="品牌编码" prop="brandCode"><el-input v-model="form.brandCode" /></el-form-item>
        <el-form-item label="品牌名称" prop="brandName"><el-input v-model="form.brandName" /></el-form-item>
        <el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer><el-button type="primary" @click="submitForm">确定</el-button><el-button @click="dialog.visible=false">取消</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmBrand">
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type { BizGridColumn, GridFilterCondition, GridQueryState } from '@/components/BizDataGrid/types';
import { useGridRequest } from '@/hooks/table/useGridQuery';
import { idFilter, odmNav, odmPerm, queryText } from '@/views/odm/objectNav';
import { optionOdmCustomer } from '@/api/odm/customer';
import type { OdmCustomerVO } from '@/api/odm/customer/types';
import { addOdmBrand, delOdmBrand, getOdmBrand, listOdmBrand, updateOdmBrand } from '@/api/odm/brand';
import type { OdmBrandForm, OdmBrandQuery, OdmBrandVO } from '@/api/odm/brand/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const router = useRouter();
const gridRef = ref<{ refresh: () => void; upsertExternalFilter: (condition: GridFilterCondition) => void }>();
const customerOptions = ref<OdmCustomerVO[]>([]);
const ids = ref<Array<string | number>>([]);
const multiple = ref(true);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmBrandForm = { customerId: undefined, brandCode: '', brandName: '', status: '0' };
const form = ref<OdmBrandForm>({ ...initForm });
const rules = {
  customerId: [{ required: true, message: '客户不能为空', trigger: 'change' }],
  brandCode: [{ required: true, message: '编码不能为空', trigger: 'blur' }],
  brandName: [{ required: true, message: '名称不能为空', trigger: 'blur' }]
};
const statusOptions = [
  { label: '正常', value: '0' },
  { label: '停用', value: '1' }
];
const columns = computed<BizGridColumn[]>(() => [
  {
    field: 'customerName',
    title: '客户',
    minWidth: 140,
    filterable: true,
    filterField: 'customerId',
    filterType: 'enum',
    multiple: false,
    options: customerOptions.value.map(item => ({ label: item.customerName, value: item.customerId })),
    slot: 'customer'
  },
  { field: 'brandCode', title: '编码', minWidth: 110, sortable: true, filterable: true, filterType: 'text', operators: ['contains'] },
  { field: 'brandName', title: '名称', minWidth: 140, sortable: true, filterable: true, filterType: 'text', operators: ['contains'] },
  { field: 'status', title: '状态', width: 110, align: 'center', sortable: true, filterable: true, filterType: 'enum', multiple: false, options: statusOptions, slot: 'status' }
]);

const singleValue = (value: unknown) => (Array.isArray(value) ? undefined : value);

const toBrandQuery = (state: GridQueryState): OdmBrandQuery => {
  const query: OdmBrandQuery = { pageNum: state.pageNum, pageSize: state.pageSize };
  if (state.sort && ['brandCode', 'brandName', 'status'].includes(state.sort.field)) {
    query.orderByColumn = state.sort.field;
    query.isAsc = state.sort.order;
  }
  state.filters.forEach(filter => {
    if (filter.operator !== 'contains' && filter.operator !== 'eq') {
      return;
    }
    if (filter.field === 'brandCode' && filter.operator === 'contains') {
      query.brandCode = String(filter.value ?? '');
    } else if (filter.field === 'brandName' && filter.operator === 'contains') {
      query.brandName = String(filter.value ?? '');
    } else if (filter.field === 'brandId' && filter.operator === 'eq') {
      const value = singleValue(filter.value);
      if (value != null && value !== '') {
        query.brandId = value as string | number;
      }
    } else if (filter.field === 'customerId' && filter.operator === 'eq') {
      const value = singleValue(filter.value);
      if (value != null && value !== '') {
        query.customerId = value as string | number;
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

const { rows: dataList, total, loading, load } = useGridRequest<OdmBrandVO>(async state => {
  const res = await listOdmBrand(toBrandQuery(state));
  return { rows: res.data?.rows || [], total: res.data?.total || 0 };
});
const loadList = (state: GridQueryState) => load(state);
const onSel = (sel: OdmBrandVO[]) => { ids.value = sel.map(item => item.brandId); multiple.value = !sel.length; };
const handleAdd = () => { form.value = { ...initForm }; dialog.visible = true; dialog.title = '新增品牌'; };
const handleUpdate = async (row: OdmBrandVO) => { const res = await getOdmBrand(row.brandId); form.value = { ...initForm, ...res.data }; dialog.visible = true; dialog.title = '修改品牌'; };
const submitForm = () => { formRef.value?.validate(async (ok: boolean) => { if (!ok) return; if (form.value.brandId) await updateOdmBrand(form.value); else await addOdmBrand(form.value); proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; gridRef.value?.refresh(); }); };
const handleDelete = async (row?: OdmBrandVO) => { const delIds = row?.brandId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmBrand(delIds); proxy?.$modal.msgSuccess('删除成功'); gridRef.value?.refresh(); };
const goCustomer = (row: OdmBrandVO) => { router.push({ path: odmNav.customerList, query: { customerId: row.customerId } }); };
const goProjects = (row: OdmBrandVO) => { router.push({ path: odmNav.projectList, query: { brandId: row.brandId, customerId: row.customerId } }); };
onMounted(async () => {
  customerOptions.value = (await optionOdmCustomer()).data || [];
  const customerId = queryText(route.query, 'customerId');
  const brandId = queryText(route.query, 'brandId');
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
});
</script>

<style scoped>
.odm-grid-page__head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.odm-grid-page__title { margin: 0; font-size: 18px; font-weight: 600; }
</style>
