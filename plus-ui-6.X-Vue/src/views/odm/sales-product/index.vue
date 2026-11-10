<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="任务">
          <el-select v-model="queryParams.taskId" clearable filterable style="width: 240px">
            <el-option v-for="t in taskOptions" :key="t.taskId" :label="`${t.taskCode || t.taskId} / ${t.taskName}`" :value="t.taskId" />
          </el-select>
        </el-form-item>
        <el-form-item label="商品名称"><el-input v-model="queryParams.productName" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item label="有效版本">
          <el-select v-model="queryParams.isEffective" clearable style="width: 120px">
            <el-option label="有效" value="1" />
            <el-option label="历史" value="0" />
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
        <el-button v-hasPermi="['odm:salesProduct:add']" type="primary" plain icon="Plus" @click="handleAdd">新增销售商品</el-button>
        <el-button v-hasPermi="['odm:salesProduct:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </template>
      <el-table v-loading="loading" border :data="dataList" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="任务" min-width="160"><template #default="{ row }">{{ row.taskCode }} / {{ row.taskName }}</template></el-table-column>
        <el-table-column label="商品编号" prop="productCode" min-width="150">
          <template #default="{ row }"><el-button link type="primary" @click="goDetail(row)">{{ row.productCode || row.productId }}</el-button></template>
        </el-table-column>
        <el-table-column label="商品名称" prop="productName" min-width="150" show-overflow-tooltip />
        <el-table-column label="版本" prop="versionNo" width="70" align="center" />
        <el-table-column label="有效" width="80" align="center">
          <template #default="{ row }"><el-tag v-if="row.isEffective==='1'" type="success">有效</el-tag><el-tag v-else type="info">历史</el-tag></template>
        </el-table-column>
        <el-table-column label="销售单位" prop="salesUnit" width="90" align="center" />
        <el-table-column label="MOQ" prop="moq" width="90" align="right" />
        <el-table-column label="构成价" prop="composePrice" width="110" align="right" />
        <el-table-column label="币种" prop="currency" width="80" align="center" />
        <el-table-column label="操作" width="220" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="['odm:salesProduct:query']" link type="primary" @click="goDetail(row)">详情</el-button>
            <el-button v-hasPermi="['odm:salesProduct:copy']" link type="primary" @click="handleCopy(row)">复制版本</el-button>
            <el-button v-hasPermi="['odm:salesProduct:remove']" link type="primary" icon="Delete" :disabled="row.isEffective==='1' || row.referenced" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
  </div>
</template>
<script setup lang="ts" name="OdmSalesProduct">
import { optionOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { copyOdmSalesProduct, delOdmSalesProduct, listOdmSalesProduct } from '@/api/odm/salesProduct';
import type { OdmSalesProductQuery, OdmSalesProductVO } from '@/api/odm/salesProduct/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const router = useRouter();
const route = useRoute();
const loading = ref(true); const total = ref(0); const dataList = ref<OdmSalesProductVO[]>([]); const taskOptions = ref<OdmTaskVO[]>([]);
const ids = ref<Array<string | number>>([]); const multiple = ref(true);
const queryParams = reactive<OdmSalesProductQuery>({ pageNum: 1, pageSize: 10 });
const loadTasks = async () => { const res = await optionOdmTask(); taskOptions.value = res.data || []; };
const getList = async () => { loading.value = true; const res = await listOdmSalesProduct(queryParams); dataList.value = res.data.rows; total.value = res.data.total; loading.value = false; };
const handleQuery = () => { queryParams.pageNum = 1; getList(); };
const resetQuery = () => { queryParams.taskId = undefined; queryParams.productName = undefined; queryParams.isEffective = undefined; handleQuery(); };
const onSel = (sel: OdmSalesProductVO[]) => { ids.value = sel.map((i) => i.productId); multiple.value = !sel.length; };
const handleAdd = () => {
  const q: any = {};
  if (queryParams.taskId) q.taskId = queryParams.taskId;
  router.push({ path: '/odm/sales-product-detail/0', query: q });
};
const goDetail = (row: OdmSalesProductVO) => { router.push(`/odm/sales-product-detail/${row.productId}`); };
const handleCopy = async (row: OdmSalesProductVO) => {
  await proxy?.$modal.confirm('确认复制为新的有效版本？当前有效版本将变为历史版本。');
  const res = await copyOdmSalesProduct(row.productId);
  proxy?.$modal.msgSuccess('已复制为新版本');
  await getList();
  if (res.data?.productId) router.push(`/odm/sales-product-detail/${res.data.productId}`);
};
const handleDelete = async (row?: OdmSalesProductVO) => {
  const delIds = row?.productId || ids.value;
  await proxy?.$modal.confirm('确认删除？有效版本和已被引用的版本不能删除。');
  await delOdmSalesProduct(delIds);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};
onMounted(async () => {
  if (route.query.taskId) queryParams.taskId = route.query.taskId as any;
  await loadTasks();
  await getList();
});
</script>
