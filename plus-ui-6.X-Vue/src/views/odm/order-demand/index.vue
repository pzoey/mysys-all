<template>
  <div class="p-2">
    <div class="odm-grid-page__head">
      <h2 class="odm-grid-page__title">订单需求</h2>
      <div>
        <el-button v-hasPermi="['odm:orderDemand:add']" type="primary" plain icon="Plus" @click="handleAdd">新增订单需求</el-button>
        <el-button v-hasPermi="['odm:orderDemand:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </div>
    </div>
    <BizDataGrid
      v-if="gridReady"
      ref="gridRef"
      column-storage-key="odm-order-demand"
      row-key="demandId"
      :show-keyword="false"
      :initial-filters="seedFilters"
      :columns="columns"
      :data="dataList"
      :loading="loading"
      :total="total"
      action-width="160"
      @query="loadList"
      @selection-change="onSel"
    >
      <template #task="{ row }">{{ row.taskCode }} / {{ row.taskName }}</template>
      <template #demandCode="{ row }">
        <el-button link type="primary" @click="goDetail(row)">{{ row.demandCode || row.demandId }}</el-button>
      </template>
      <template #actions="{ row }">
        <el-button v-hasPermi="['odm:orderDemand:query']" link type="primary" @click="goDetail(row)">详情</el-button>
        <el-button v-hasPermi="['odm:orderDemand:remove']" link type="primary" icon="Delete" :disabled="row.referenced" @click="handleDelete(row)" />
      </template>
    </BizDataGrid>
  </div>
</template>
<script setup lang="ts" name="OdmOrderDemand">
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type { BizGridColumn, GridFilterCondition, GridQueryState } from '@/components/BizDataGrid/types';
import { useGridRequest } from '@/hooks/table/useGridQuery';
import { odmNav } from '@/views/odm/objectNav';
import { optionOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { delOdmOrderDemand, listOdmOrderDemand } from '@/api/odm/orderDemand';
import type { OdmOrderDemandQuery, OdmOrderDemandVO } from '@/api/odm/orderDemand/types';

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
const sortFields = ['demandCode', 'poNum', 'orderDate', 'requestDeliveryDate', 'totalQty', 'totalAmount', 'currency'];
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
  { field: 'demandCode', title: '需求编号', minWidth: 150, sortable: true, filterable: true, filterType: 'text', operators: ['contains'], slot: 'demandCode' },
  { field: 'poNum', title: '客户PO', minWidth: 120, sortable: true, filterable: true, filterType: 'text', operators: ['contains'] },
  { field: 'orderDate', title: '下单日期', width: 120, align: 'center', sortable: true },
  { field: 'requestDeliveryDate', title: '交付日期', width: 120, align: 'center', sortable: true },
  { field: 'totalQty', title: '数量', width: 90, align: 'right', sortable: true },
  { field: 'totalAmount', title: '金额', width: 110, align: 'right', sortable: true },
  { field: 'currency', title: '币种', width: 80, align: 'center', sortable: true }
]);

const singleValue = (value: unknown) => (Array.isArray(value) ? undefined : value);
const toDemandQuery = (state: GridQueryState): OdmOrderDemandQuery => {
  const query: OdmOrderDemandQuery = { pageNum: state.pageNum, pageSize: state.pageSize };
  if (state.sort && sortFields.includes(state.sort.field)) {
    query.orderByColumn = state.sort.field;
    query.isAsc = state.sort.order;
  }
  state.filters.forEach(filter => {
    if (filter.field === 'taskId' && filter.operator === 'eq') {
      const value = singleValue(filter.value);
      if (value != null && value !== '') {
        query.taskId = value as string | number;
      }
    } else if (filter.field === 'demandCode' && filter.operator === 'contains') {
      query.demandCode = String(filter.value ?? '');
    } else if (filter.field === 'poNum' && filter.operator === 'contains') {
      query.poNum = String(filter.value ?? '');
    }
  });
  return query;
};

const { rows: dataList, total, loading, load } = useGridRequest<OdmOrderDemandVO>(async state => {
  const res = await listOdmOrderDemand(toDemandQuery(state));
  return { rows: res.data?.rows || [], total: res.data?.total || 0 };
});
const loadList = (state: GridQueryState) => {
  const task = state.filters.find(item => item.field === 'taskId');
  const value = task ? singleValue(task.value) : undefined;
  selectedTaskId.value = value == null || value === '' ? undefined : (value as string | number);
  load(state);
};
const onSel = (sel: OdmOrderDemandVO[]) => { ids.value = sel.map(item => item.demandId); multiple.value = !sel.length; };
const handleAdd = () => {
  const query: Record<string, string | number> = {};
  if (selectedTaskId.value != null) {
    query.taskId = selectedTaskId.value;
  }
  router.push({ path: odmNav.orderDemandDetail(0), query });
};
const goDetail = (row: OdmOrderDemandVO) => { router.push(odmNav.orderDemandDetail(row.demandId)); };
const handleDelete = async (row?: OdmOrderDemandVO) => {
  const delIds = row?.demandId || ids.value;
  await proxy?.$modal.confirm('确认删除该订单需求？已被跟进引用的不能删除。');
  await delOdmOrderDemand(delIds);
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
