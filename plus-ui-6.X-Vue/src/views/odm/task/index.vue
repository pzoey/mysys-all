<template>
  <div class="p-2">
    <div class="odm-grid-page__head">
      <div class="odm-grid-page__title-wrap">
        <h2 class="odm-grid-page__title">线索任务</h2>
        <el-checkbox :model-value="pendingPromote" @change="onPendingChange">待推进</el-checkbox>
      </div>
      <div>
        <el-button v-hasPermi="['odm:task:add']" type="primary" plain icon="Plus" @click="handleAdd">新增线索任务</el-button>
        <el-button v-hasPermi="['odm:task:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </div>
    </div>
    <BizDataGrid
      ref="gridRef"
      column-storage-key="odm-task"
      row-key="taskId"
      :show-keyword="false"
      :columns="columns"
      :data="dataList"
      :loading="loading"
      :total="total"
      action-width="200"
      @query="loadList"
      @selection-change="onSel"
    >
      <template #projectCode="{ row }">{{ row.projectCode }} / {{ row.projectName }}</template>
      <template #taskCode="{ row }">
        <el-button link type="primary" @click="goDetail(row)">{{ row.taskCode || row.taskId }}</el-button>
      </template>
      <template #taskSbu="{ row }"><dict-tag :options="sbu" :value="row.taskSbu" /></template>
      <template #taskType="{ row }">{{ typeLabel(row.taskType) }}</template>
      <template #businessStage="{ row }">{{ stageLabel(row.businessStage) }}</template>
      <template #manageStatus="{ row }">{{ manageLabel(row.manageStatus) }}</template>
      <template #overdue="{ row }">
        <span v-if="row.overdueDays != null && row.overdueDays > 0">{{ row.overdueDays }}天<span v-if="row.overdueFrozen">(冻)</span></span>
        <span v-else>-</span>
      </template>
      <template #actions="{ row }">
        <el-button v-hasPermi="[odmPerm.taskQuery]" link type="primary" @click="goDetail(row)">详情</el-button>
        <el-button v-hasPermi="[odmPerm.followList]" link type="primary" @click="goFollows(row)">跟进</el-button>
        <el-button v-hasPermi="['odm:task:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
        <el-button v-hasPermi="['odm:task:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
      </template>
    </BizDataGrid>
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="760px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="所属项目" prop="projectId"><el-select v-model="form.projectId" filterable style="width:100%"><el-option v-for="p in projectOptions" :key="p.projectId" :label="`${p.projectCode} / ${p.projectName}`" :value="p.projectId" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="任务编号" prop="taskCode"><el-input v-model="form.taskCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="任务名称" prop="taskName"><el-input v-model="form.taskName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="任务类型" prop="taskType"><el-select v-model="form.taskType" style="width:100%"><el-option v-for="o in taskTypeOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="业务阶段" prop="businessStage"><el-select v-model="form.businessStage" style="width:100%"><el-option v-for="o in stageOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="管理状态" prop="manageStatus"><el-select v-model="form.manageStatus" style="width:100%"><el-option v-for="o in manageStatusOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="SBU" prop="taskSbu">
            <el-select v-model="form.taskSbu" clearable filterable style="width:100%" placeholder="请选择SBU">
              <el-option v-for="d in sbu" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="目标数量" prop="targetQty"><el-input v-model="form.targetQty" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="目标单价" prop="targetPrice"><el-input v-model="form.targetPrice" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="确认价格" prop="confirmPrice"><el-input v-model="form.confirmPrice" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="预计下单" prop="planOrderDate"><el-date-picker v-model="form.planOrderDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="计划完成" prop="planCompleteDate"><el-date-picker v-model="form.planCompleteDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="币种" prop="currency"><el-select v-model="form.currency" style="width:100%"><el-option label="USD" value="USD" /><el-option label="CNY" value="CNY" /><el-option label="EUR" value="EUR" /></el-select></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="需求描述" prop="demandDesc"><el-input v-model="form.demandDesc" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="翻单调整" prop="adjustConfig"><el-input v-model="form.adjustConfig" placeholder="如：色号/文稿/外观（一期文本）" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer><el-button type="primary" @click="submitForm">确定</el-button><el-button @click="dialog.visible=false">取消</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmTask">
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type { BizGridColumn, GridFilterCondition, GridQueryState } from '@/components/BizDataGrid/types';
import { useGridRequest } from '@/hooks/table/useGridQuery';
import { idFilter, odmNav, odmPerm, queryText } from '@/views/odm/objectNav';
import { optionOdmProject } from '@/api/odm/project';
import type { OdmProjectVO } from '@/api/odm/project/types';
import { addOdmTask, delOdmTask, getOdmTask, listOdmTask, updateOdmTask } from '@/api/odm/task';
import type { OdmTaskForm, OdmTaskQuery, OdmTaskVO } from '@/api/odm/task/types';
import { useDict } from '@/utils/dict';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sbu } = toRefs<any>(useDict('sbu'));
const route = useRoute();
const router = useRouter();
const taskTypeOptions = [{ v: '1', l: '新产品开发' }, { v: '2', l: '产品升级更新' }, { v: '3', l: '翻单任务' }];
const stageOptions = [{ v: '1', l: '需求沟通' }, { v: '2', l: '方案' }, { v: '3', l: '打样' }, { v: '4', l: '报价' }, { v: '5', l: '下单' }, { v: '6', l: '生产' }, { v: '7', l: '完结' }];
const manageStatusOptions = [{ v: '1', l: '待启动' }, { v: '2', l: '进行中' }, { v: '3', l: '已暂停' }, { v: '4', l: '已完成' }, { v: '5', l: '已终止' }];
const typeLabel = (v?: string) => taskTypeOptions.find(item => item.v === v)?.l || v || '-';
const stageLabel = (v?: string) => stageOptions.find(item => item.v === v)?.l || v || '-';
const manageLabel = (v?: string) => manageStatusOptions.find(item => item.v === v)?.l || v || '-';
const toOptions = (items: Array<{ v: string; l: string }>) => items.map(item => ({ label: item.l, value: item.v }));
const sortFields = ['projectCode', 'customerName', 'brandName', 'taskCode', 'taskName', 'taskSbu', 'taskType', 'businessStage', 'manageStatus'];
const projectOptions = ref<OdmProjectVO[]>([]);
const gridRef = ref<{ refresh: () => void; upsertExternalFilter: (condition: GridFilterCondition) => void; removeExternalFilter: (field: string) => void }>();
const ids = ref<Array<string | number>>([]);
const multiple = ref(true);
const pendingPromote = ref(false);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmTaskForm = { taskName: '', taskType: '1', businessStage: '1', manageStatus: '1', currency: 'USD', status: '0' };
const form = ref<OdmTaskForm>({ ...initForm });
const rules = { projectId: [{ required: true, message: '项目不能为空', trigger: 'change' }], taskName: [{ required: true, message: '名称不能为空', trigger: 'blur' }] };
const columns = computed<BizGridColumn[]>(() => [
  {
    field: 'projectCode',
    title: '项目',
    minWidth: 160,
    sortable: true,
    filterable: true,
    filterField: 'projectId',
    filterType: 'enum',
    multiple: false,
    slot: 'projectCode',
    options: projectOptions.value.map(item => ({ label: `${item.projectCode} / ${item.projectName}`, value: item.projectId }))
  },
  { field: 'customerName', title: '客户', minWidth: 110, sortable: true },
  { field: 'brandName', title: '品牌', minWidth: 100, sortable: true },
  { field: 'taskCode', title: '任务编号', minWidth: 120, sortable: true, filterable: true, filterType: 'text', operators: ['contains'], slot: 'taskCode' },
  { field: 'taskName', title: '任务名称', minWidth: 150, sortable: true, filterable: true, filterType: 'text', operators: ['contains'] },
  { field: 'taskSbu', title: 'SBU', width: 110, align: 'center', sortable: true, slot: 'taskSbu' },
  { field: 'taskType', title: '类型', width: 130, align: 'center', sortable: true, filterable: true, filterType: 'enum', multiple: false, options: toOptions(taskTypeOptions), slot: 'taskType' },
  { field: 'businessStage', title: '阶段', width: 110, align: 'center', sortable: true, filterable: true, filterType: 'enum', multiple: false, options: toOptions(stageOptions), slot: 'businessStage' },
  { field: 'manageStatus', title: '管理状态', width: 120, align: 'center', sortable: true, filterable: true, filterType: 'enum', multiple: false, options: toOptions(manageStatusOptions), slot: 'manageStatus' },
  { field: 'overdue', title: '逾期', width: 90, align: 'center', slot: 'overdue' }
]);

const singleValue = (value: unknown) => (Array.isArray(value) ? undefined : value);
const toTaskQuery = (state: GridQueryState): OdmTaskQuery => {
  const query: OdmTaskQuery = { pageNum: state.pageNum, pageSize: state.pageSize };
  if (state.sort && sortFields.includes(state.sort.field)) {
    query.orderByColumn = state.sort.field;
    query.isAsc = state.sort.order;
  }
  state.filters.forEach(filter => {
    const value = singleValue(filter.value);
    if (filter.field === 'pendingPromote' && (filter.value === true || filter.value === 'true')) {
      query.pendingPromote = true;
    } else if (filter.field === 'projectId' && filter.operator === 'eq' && value != null && value !== '') {
      query.projectId = value as string | number;
    } else if (filter.field === 'customerId' && filter.operator === 'eq' && value != null && value !== '') {
      query.customerId = value as string | number;
    } else if (filter.field === 'brandId' && filter.operator === 'eq' && value != null && value !== '') {
      query.brandId = value as string | number;
    } else if (filter.field === 'taskCode' && filter.operator === 'contains') {
      query.taskCode = String(filter.value ?? '');
    } else if (filter.field === 'taskName' && filter.operator === 'contains') {
      query.taskName = String(filter.value ?? '');
    } else if (filter.field === 'taskType' && filter.operator === 'eq' && value != null && value !== '') {
      query.taskType = String(value);
    } else if (filter.field === 'businessStage' && filter.operator === 'eq' && value != null && value !== '') {
      query.businessStage = String(value);
    } else if (filter.field === 'manageStatus' && filter.operator === 'eq' && value != null && value !== '') {
      query.manageStatus = String(value);
    }
  });
  return query;
};

const { rows: dataList, total, loading, load } = useGridRequest<OdmTaskVO>(async state => {
  const res = await listOdmTask(toTaskQuery(state));
  return { rows: res.data?.rows || [], total: res.data?.total || 0 };
});
const loadList = (state: GridQueryState) => {
  pendingPromote.value = state.filters.some(item => item.field === 'pendingPromote' && (item.value === true || item.value === 'true'));
  load(state);
};
const onPendingChange = (value: string | number | boolean) => {
  const checked = value === true;
  pendingPromote.value = checked;
  if (checked) {
    gridRef.value?.upsertExternalFilter({ id: 'pendingPromote', field: 'pendingPromote', fieldLabel: '范围', operator: 'eq', value: true, displayValue: '待推进' });
    return;
  }
  gridRef.value?.removeExternalFilter('pendingPromote');
};
const onSel = (sel: OdmTaskVO[]) => { ids.value = sel.map(item => item.taskId); multiple.value = !sel.length; };
const handleAdd = () => { form.value = { ...initForm }; dialog.visible = true; dialog.title = '新增线索任务'; };
const handleUpdate = async (row: OdmTaskVO) => { const res = await getOdmTask(row.taskId); form.value = { ...initForm, ...res.data }; dialog.visible = true; dialog.title = '修改线索任务'; };
const submitForm = () => { formRef.value?.validate(async (ok: boolean) => { if (!ok) return; if (form.value.taskId) await updateOdmTask(form.value); else await addOdmTask(form.value); proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; gridRef.value?.refresh(); }); };
const handleDelete = async (row?: OdmTaskVO) => { const delIds = row?.taskId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmTask(delIds); proxy?.$modal.msgSuccess('删除成功'); gridRef.value?.refresh(); };
const goDetail = (row: OdmTaskVO) => { router.push(odmNav.taskDetail(row.taskId)); };
const goFollows = (row: OdmTaskVO) => { router.push({ path: odmNav.followList, query: { taskId: row.taskId } }); };
onMounted(async () => {
  projectOptions.value = (await optionOdmProject()).data || [];
  const projectId = queryText(route.query, 'projectId');
  const customerId = queryText(route.query, 'customerId');
  const brandId = queryText(route.query, 'brandId');
  if (projectId) {
    const project = projectOptions.value.find(item => String(item.projectId) === projectId);
    const filter = idFilter('projectId', '项目', projectId);
    if (project) {
      filter.displayValue = `${project.projectCode} / ${project.projectName}`;
    }
    gridRef.value?.upsertExternalFilter(filter);
  }
  if (customerId) {
    gridRef.value?.upsertExternalFilter(idFilter('customerId', '客户', customerId));
  }
  if (brandId) {
    gridRef.value?.upsertExternalFilter(idFilter('brandId', '品牌', brandId));
  }
  if (route.query.openAdd === '1') {
    form.value = { ...initForm, projectId: projectId || undefined };
    dialog.visible = true;
    dialog.title = '新增线索任务';
  }
});
</script>

<style scoped>
.odm-grid-page__head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 12px; }
.odm-grid-page__title-wrap { display: flex; align-items: center; gap: 16px; }
.odm-grid-page__title { margin: 0; font-size: 18px; font-weight: 600; }
</style>
