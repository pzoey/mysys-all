<template>
  <div class="p-2">
    <div class="odm-grid-page__head">
      <h2 class="odm-grid-page__title">销售商品</h2>
      <div>
        <el-button v-hasPermi="['odm:salesProduct:add']" type="primary" plain icon="Plus" @click="handleAdd">新增销售商品</el-button>
        <el-button v-hasPermi="['odm:salesProduct:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </div>
    </div>
    <BizDataGrid
      v-if="gridReady"
      ref="gridRef"
      column-storage-key="odm-sales-product"
      row-key="productId"
      :show-keyword="false"
      :initial-filters="seedFilters"
      :columns="columns"
      :data="dataList"
      :loading="loading"
      :total="total"
      action-width="220"
      @query="loadList"
      @selection-change="onSel"
    >
      <template #task="{ row }">{{ row.taskCode }} / {{ row.taskName }}</template>
      <template #productCode="{ row }">
        <el-button link type="primary" @click="goDetail(row)">{{ row.productCode || row.productId }}</el-button>
      </template>
      <template #isEffective="{ row }">
        <el-tag v-if="row.isEffective === '1'" type="success">有效</el-tag>
        <el-tag v-else type="info">历史</el-tag>
      </template>
      <template #actions="{ row }">
        <el-button v-hasPermi="['odm:salesProduct:query']" link type="primary" @click="goDetail(row)">详情</el-button>
        <el-button v-hasPermi="['odm:salesProduct:copy']" link type="primary" @click="handleCopy(row)">复制版本</el-button>
        <el-button v-hasPermi="['odm:salesProduct:remove']" link type="primary" icon="Delete" :disabled="row.isEffective === '1' || row.referenced" @click="handleDelete(row)" />
      </template>
    </BizDataGrid>
  </div>
</template>
<script setup lang="ts" name="OdmSalesProduct">
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type { BizGridColumn, GridFilterCondition, GridQueryState } from '@/components/BizDataGrid/types';
import { useGridRequest } from '@/hooks/table/useGridQuery';
import { odmNav } from '@/views/odm/objectNav';
import { optionOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { copyOdmSalesProduct, delOdmSalesProduct, listOdmSalesProduct } from '@/api/odm/salesProduct';
import type { OdmSalesProductQuery, OdmSalesProductVO } from '@/api/odm/salesProduct/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const router = useRouter();
const route = useRoute();
const gridRef = ref<{ refresh: () => void }>();
const taskOptions = ref<OdmTaskVO[]>([]);
const gridReady = ref(false);
const seedFilters = ref<GridFilterCondition[]>([]);
const selectedTaskId = ref<string | number>();
const ids = ref<Array<string | number>>([]);
const multiple = ref(true);
const effectiveOptions = [
  { label: '有效', value: '1' },
  { label: '历史', value: '0' }
];
const sortFields = ['productCode', 'productName', 'versionNo', 'isEffective', 'salesUnit', 'moq', 'composePrice', 'currency'];
const columns = computed<BizGridColumn[]>(() => [
  {
    field: 'task',
    title: '任务',
    minWidth: 160,
    filterable: true,
    filterField: 'taskId',
    filterType: 'enum',
    multiple: false,
    slot: 'task',
    options: taskOptions.value.map(item => ({ label: `${item.taskCode || item.taskId} / ${item.taskName}`, value: item.taskId }))
  },
  { field: 'productCode', title: '商品编号', minWidth: 150, sortable: true, filterable: true, filterType: 'text', operators: ['contains'], slot: 'productCode' },
  { field: 'productName', title: '商品名称', minWidth: 150, sortable: true, filterable: true, filterType: 'text', operators: ['contains'] },
  { field: 'versionNo', title: '版本', width: 80, align: 'center', sortable: true },
  { field: 'isEffective', title: '有效', width: 100, align: 'center', sortable: true, filterable: true, filterType: 'enum', multiple: false, options: effectiveOptions, slot: 'isEffective' },
  { field: 'salesUnit', title: '销售单位', width: 100, align: 'center', sortable: true },
  { field: 'moq', title: 'MOQ', width: 90, align: 'right', sortable: true },
  { field: 'composePrice', title: '构成价', width: 110, align: 'right', sortable: true },
  { field: 'currency', title: '币种', width: 80, align: 'center', sortable: true }
]);

const singleValue = (value: unknown) => (Array.isArray(value) ? undefined : value);
const toProductQuery = (state: GridQueryState): OdmSalesProductQuery => {
  const query: OdmSalesProductQuery = { pageNum: state.pageNum, pageSize: state.pageSize };
  if (state.sort && sortFields.includes(state.sort.field)) {
    query.orderByColumn = state.sort.field;
    query.isAsc = state.sort.order;
  }
  state.filters.forEach(filter => {
    const value = singleValue(filter.value);
    if (filter.field === 'taskId' && filter.operator === 'eq' && value != null && value !== '') {
      query.taskId = value as string | number;
    } else if (filter.field === 'productCode' && filter.operator === 'contains') {
      query.productCode = String(filter.value ?? '');
    } else if (filter.field === 'productName' && filter.operator === 'contains') {
      query.productName = String(filter.value ?? '');
    } else if (filter.field === 'isEffective' && filter.operator === 'eq' && value != null && value !== '') {
      query.isEffective = String(value);
    }
  });
  return query;
};

const { rows: dataList, total, loading, load } = useGridRequest<OdmSalesProductVO>(async state => {
  const res = await listOdmSalesProduct(toProductQuery(state));
  return { rows: res.data?.rows || [], total: res.data?.total || 0 };
});
const loadList = (state: GridQueryState) => {
  const task = state.filters.find(item => item.field === 'taskId');
  const value = task ? singleValue(task.value) : undefined;
  selectedTaskId.value = value == null || value === '' ? undefined : (value as string | number);
  load(state);
};
const onSel = (sel: OdmSalesProductVO[]) => { ids.value = sel.map(item => item.productId); multiple.value = !sel.length; };
const handleAdd = () => {
  const query: Record<string, string | number> = {};
  if (selectedTaskId.value != null) {
    query.taskId = selectedTaskId.value;
  }
  router.push({ path: odmNav.salesProductDetail(0), query });
};
const goDetail = (row: OdmSalesProductVO) => { router.push(odmNav.salesProductDetail(row.productId)); };
const handleCopy = async (row: OdmSalesProductVO) => {
  await proxy?.$modal.confirm('确认复制为新的有效版本？当前有效版本将变为历史版本。');
  const res = await copyOdmSalesProduct(row.productId);
  proxy?.$modal.msgSuccess('已复制为新版本');
  gridRef.value?.refresh();
  if (res.data?.productId) {
    router.push(odmNav.salesProductDetail(res.data.productId));
  }
};
const handleDelete = async (row?: OdmSalesProductVO) => {
  const delIds = row?.productId || ids.value;
  await proxy?.$modal.confirm('确认删除？有效版本和已被引用的版本不能删除。');
  await delOdmSalesProduct(delIds);
  proxy?.$modal.msgSuccess('删除成功');
  gridRef.value?.refresh();
};
const taskLabel = (id: string) => {
  const task = taskOptions.value.find(item => String(item.taskId) === id);
  return task ? `${task.taskCode || task.taskId} / ${task.taskName}` : id;
};
onMounted(async () => {
  try {
    taskOptions.value = (await optionOdmTask()).data || [];
  } finally {
    const raw = route.query.taskId;
    const taskId = Array.isArray(raw) ? raw[0] : raw;
    if (taskId) {
      seedFilters.value = [{ id: 'taskId', field: 'taskId', fieldLabel: '任务', operator: 'eq', value: String(taskId), displayValue: taskLabel(String(taskId)) }];
      selectedTaskId.value = String(taskId);
    }
    gridReady.value = true;
  }
});
</script>

<style scoped>
.odm-grid-page__head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.odm-grid-page__title { margin: 0; font-size: 18px; font-weight: 600; }
</style>
