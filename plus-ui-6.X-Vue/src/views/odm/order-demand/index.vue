<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="任务">
          <el-select v-model="queryParams.taskId" clearable filterable style="width: 240px">
            <el-option v-for="t in taskOptions" :key="t.taskId" :label="`${t.taskCode || t.taskId} / ${t.taskName}`" :value="t.taskId" />
          </el-select>
        </el-form-item>
        <el-form-item label="客户PO"><el-input v-model="queryParams.poNum" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <template #header>
        <el-button v-hasPermi="['odm:orderDemand:add']" type="primary" plain icon="Plus" @click="handleAdd">新增订单需求</el-button>
        <el-button v-hasPermi="['odm:orderDemand:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </template>
      <el-table v-loading="loading" border :data="dataList" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="任务" min-width="160"><template #default="{ row }">{{ row.taskCode }} / {{ row.taskName }}</template></el-table-column>
        <el-table-column label="需求编号" prop="demandCode" min-width="150">
          <template #default="{ row }"><el-button link type="primary" @click="goDetail(row)">{{ row.demandCode || row.demandId }}</el-button></template>
        </el-table-column>
        <el-table-column label="客户PO" prop="poNum" min-width="120" show-overflow-tooltip />
        <el-table-column label="下单日期" prop="orderDate" width="110" align="center" />
        <el-table-column label="交付日期" prop="requestDeliveryDate" width="110" align="center" />
        <el-table-column label="数量" prop="totalQty" width="90" align="right" />
        <el-table-column label="金额" prop="totalAmount" width="110" align="right" />
        <el-table-column label="币种" prop="currency" width="80" align="center" />
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="['odm:orderDemand:query']" link type="primary" @click="goDetail(row)">详情</el-button>
            <el-button v-hasPermi="['odm:orderDemand:remove']" link type="primary" icon="Delete" :disabled="row.referenced" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
  </div>
</template>
<script setup lang="ts" name="OdmOrderDemand">
import { optionOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { delOdmOrderDemand, listOdmOrderDemand } from '@/api/odm/orderDemand';
import type { OdmOrderDemandQuery, OdmOrderDemandVO } from '@/api/odm/orderDemand/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const router = useRouter(); const route = useRoute();
const loading = ref(true); const total = ref(0); const dataList = ref<OdmOrderDemandVO[]>([]); const taskOptions = ref<OdmTaskVO[]>([]);
const ids = ref<Array<string | number>>([]); const multiple = ref(true);
const queryParams = reactive<OdmOrderDemandQuery>({ pageNum: 1, pageSize: 10 });
const loadTasks = async () => { const res = await optionOdmTask(); taskOptions.value = res.data || []; };
const getList = async () => { loading.value = true; const res = await listOdmOrderDemand(queryParams); dataList.value = res.data.rows; total.value = res.data.total; loading.value = false; };
const handleQuery = () => { queryParams.pageNum = 1; getList(); };
const resetQuery = () => { queryParams.taskId = undefined; queryParams.poNum = undefined; handleQuery(); };
const onSel = (sel: OdmOrderDemandVO[]) => { ids.value = sel.map((i) => i.demandId); multiple.value = !sel.length; };
const handleAdd = () => {
  const q: any = {};
  if (queryParams.taskId) q.taskId = queryParams.taskId;
  router.push({ path: '/odm/order-demand-detail/0', query: q });
};
const goDetail = (row: OdmOrderDemandVO) => { router.push(`/odm/order-demand-detail/${row.demandId}`); };
const handleDelete = async (row?: OdmOrderDemandVO) => {
  const delIds = row?.demandId || ids.value;
  await proxy?.$modal.confirm('确认删除该订单需求？已被跟进引用的不能删除。');
  await delOdmOrderDemand(delIds);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};
onMounted(async () => {
  if (route.query.taskId) queryParams.taskId = route.query.taskId as any;
  await loadTasks();
  await getList();
});
</script>
