<template>
  <div class="p-2">
    <div class="odm-grid-page__head">
      <h2 class="odm-grid-page__title">国家</h2>
      <div>
        <el-button v-hasPermi="['odm:country:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        <el-button v-hasPermi="['odm:country:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </div>
    </div>
    <BizDataGrid
      ref="gridRef"
      column-storage-key="odm-country"
      keyword-placeholder="搜索编码、名称、英文名"
      row-key="countryId"
      :columns="columns"
      :data="dataList"
      :loading="loading"
      :total="total"
      action-width="180"
      @query="loadList"
      @selection-change="onSel"
    >
      <template #status="{ row }">
        <el-tag :type="row.status === '0' ? 'success' : 'info'">{{ row.status === '0' ? '正常' : '停用' }}</el-tag>
      </template>
      <template #actions="{ row }">
        <el-button v-hasPermi="[odmPerm.customerList]" link type="primary" @click="goCustomers(row)">客户</el-button>
        <el-button v-hasPermi="['odm:country:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
        <el-button v-hasPermi="['odm:country:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
      </template>
    </BizDataGrid>
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="560px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="编码" prop="countryCode"><el-input v-model="form.countryCode" /></el-form-item>
        <el-form-item label="名称" prop="countryName"><el-input v-model="form.countryName" /></el-form-item>
        <el-form-item label="英文名" prop="countryNameEn"><el-input v-model="form.countryNameEn" /></el-form-item>
        <el-form-item label="区号" prop="phoneCode"><el-input v-model="form.phoneCode" /></el-form-item>
        <el-form-item label="排序" prop="orderNum"><el-input-number v-model="form.orderNum" :min="0" /></el-form-item>
        <el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">确定</el-button>
        <el-button @click="dialog.visible = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmCountry">
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type { BizGridColumn, GridFilterCondition, GridQueryState } from '@/components/BizDataGrid/types';
import { useGridRequest } from '@/hooks/table/useGridQuery';
import { idFilter, odmNav, odmPerm, queryText } from '@/views/odm/objectNav';
import { addOdmCountry, delOdmCountry, getOdmCountry, listOdmCountry, updateOdmCountry } from '@/api/odm/country';
import type { OdmCountryForm, OdmCountryQuery, OdmCountryVO } from '@/api/odm/country/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const router = useRouter();
const gridRef = ref<{ refresh: () => void; upsertExternalFilter: (condition: GridFilterCondition) => void }>();
const ids = ref<Array<string | number>>([]);
const multiple = ref(true);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmCountryForm = { countryCode: '', countryName: '', orderNum: 0, status: '0' };
const form = ref<OdmCountryForm>({ ...initForm });
const rules = { countryCode: [{ required: true, message: '编码不能为空', trigger: 'blur' }], countryName: [{ required: true, message: '名称不能为空', trigger: 'blur' }] };
const statusOptions = [
  { label: '正常', value: '0' },
  { label: '停用', value: '1' }
];
const columns = computed<BizGridColumn[]>(() => [
  { field: 'countryCode', title: '编码', minWidth: 120, sortable: true, filterable: true, filterType: 'text', operators: ['contains', 'eq'] },
  { field: 'countryName', title: '名称', minWidth: 140, sortable: true, filterable: true, filterType: 'text', operators: ['contains', 'eq'] },
  { field: 'countryNameEn', title: '英文名', minWidth: 140, sortable: true },
  { field: 'phoneCode', title: '区号', width: 100 },
  { field: 'orderNum', title: '排序', width: 90, align: 'center', sortable: true },
  { field: 'status', title: '状态', width: 110, align: 'center', sortable: true, filterable: true, filterType: 'enum', options: statusOptions, slot: 'status' }
]);

const toCountryQuery = (state: GridQueryState): OdmCountryQuery => {
  const query: OdmCountryQuery = {
    pageNum: state.pageNum,
    pageSize: state.pageSize,
    keyword: state.keyword
  };
  if (state.sort) {
    query.orderByColumn = state.sort.field;
    query.isAsc = state.sort.order;
  }
  state.filters.forEach(filter => {
    if (filter.field === 'countryCode') {
      query.countryCode = String(filter.value ?? '');
      query.countryCodeMatch = filter.operator === 'eq' ? 'eq' : 'like';
    } else if (filter.field === 'countryName') {
      query.countryName = String(filter.value ?? '');
      query.countryNameMatch = filter.operator === 'eq' ? 'eq' : 'like';
    } else if (filter.field === 'countryId' && filter.operator === 'eq' && filter.value != null && filter.value !== '') {
      query.countryId = filter.value as string | number;
    } else if (filter.field === 'status') {
      const values = Array.isArray(filter.value) ? filter.value : [filter.value];
      query.statuses = values.map(item => String(item)).filter(Boolean).join(',');
    }
  });
  return query;
};

const { rows: dataList, total, loading, load } = useGridRequest<OdmCountryVO>(async state => {
  const res = await listOdmCountry(toCountryQuery(state));
  return { rows: res.data?.rows || [], total: res.data?.total || 0 };
});
const loadList = (state: GridQueryState) => load(state);
const onSel = (sel: OdmCountryVO[]) => { ids.value = sel.map((i) => i.countryId); multiple.value = !sel.length; };
const handleAdd = () => { form.value = { ...initForm }; dialog.visible = true; dialog.title = '新增国家'; };
const handleUpdate = async (row: OdmCountryVO) => { const res = await getOdmCountry(row.countryId); form.value = { ...initForm, ...res.data }; dialog.visible = true; dialog.title = '修改国家'; };
const submitForm = () => { formRef.value?.validate(async (ok: boolean) => { if (!ok) return; if (form.value.countryId) await updateOdmCountry(form.value); else await addOdmCountry(form.value); proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; gridRef.value?.refresh(); }); };
const handleDelete = async (row?: OdmCountryVO) => { const delIds = row?.countryId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmCountry(delIds); proxy?.$modal.msgSuccess('删除成功'); gridRef.value?.refresh(); };
const goCustomers = (row: OdmCountryVO) => { router.push({ path: odmNav.customerList, query: { countryId: row.countryId } }); };
onMounted(() => {
  const countryId = queryText(route.query, 'countryId');
  if (countryId) {
    gridRef.value?.upsertExternalFilter(idFilter('countryId', '国家', countryId));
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
