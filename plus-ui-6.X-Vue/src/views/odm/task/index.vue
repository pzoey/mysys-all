<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="项目">
          <el-select v-model="queryParams.projectId" clearable filterable style="width: 220px">
            <el-option v-for="p in projectOptions" :key="p.projectId" :label="`${p.projectCode} / ${p.projectName}`" :value="p.projectId" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务名"><el-input v-model="queryParams.taskName" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="queryParams.taskType" clearable style="width: 140px">
            <el-option v-for="o in taskTypeOptions" :key="o.v" :label="o.l" :value="o.v" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="queryParams.pendingPromote" @change="handleQuery">待推进</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <template #header>
        <el-button v-hasPermi="['odm:task:add']" type="primary" plain icon="Plus" @click="handleAdd">新增线索任务</el-button>
        <el-button v-hasPermi="['odm:task:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </template>
      <el-table v-loading="loading" border :data="dataList" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="项目" min-width="160"><template #default="{ row }">{{ row.projectCode }} / {{ row.projectName }}</template></el-table-column>
        <el-table-column label="客户" prop="customerName" min-width="110" show-overflow-tooltip />
        <el-table-column label="品牌" prop="brandName" min-width="100" show-overflow-tooltip />
        <el-table-column label="任务编号" prop="taskCode" min-width="110">
          <template #default="{ row }"><el-button link type="primary" @click="goDetail(row)">{{ row.taskCode || row.taskId }}</el-button></template>
        </el-table-column>
        <el-table-column label="任务名称" prop="taskName" min-width="150" show-overflow-tooltip />
        <el-table-column label="SBU" prop="taskSbu" width="100" align="center">
          <template #default="{ row }"><dict-tag :options="sbu" :value="row.taskSbu" /></template>
        </el-table-column>
        <el-table-column label="类型" width="110" align="center"><template #default="{ row }">{{ typeLabel(row.taskType) }}</template></el-table-column>
        <el-table-column label="阶段" width="100" align="center"><template #default="{ row }">{{ stageLabel(row.businessStage) }}</template></el-table-column>
        <el-table-column label="管理状态" width="100" align="center"><template #default="{ row }">{{ manageLabel(row.manageStatus) }}</template></el-table-column>
        <el-table-column label="逾期" width="90" align="center">
          <template #default="{ row }">
            <span v-if="row.overdueDays != null && row.overdueDays > 0">{{ row.overdueDays }}天<span v-if="row.overdueFrozen">(冻)</span></span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="['odm:task:query']" link type="primary" @click="goDetail(row)">详情</el-button>
            <el-button v-hasPermi="['odm:task:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
            <el-button v-hasPermi="['odm:task:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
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
import { optionOdmProject } from '@/api/odm/project';
import type { OdmProjectVO } from '@/api/odm/project/types';
import { addOdmTask, delOdmTask, getOdmTask, listOdmTask, updateOdmTask } from '@/api/odm/task';
import type { OdmTaskForm, OdmTaskQuery, OdmTaskVO } from '@/api/odm/task/types';
import { useDict } from '@/utils/dict';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { sbu } = toRefs<any>(useDict('sbu'));
const router = useRouter();
const taskTypeOptions = [{ v: '1', l: '新产品开发' }, { v: '2', l: '产品升级更新' }, { v: '3', l: '翻单任务' }];
const stageOptions = [{ v: '1', l: '需求沟通' }, { v: '2', l: '方案' }, { v: '3', l: '打样' }, { v: '4', l: '报价' }, { v: '5', l: '下单' }, { v: '6', l: '生产' }, { v: '7', l: '完结' }];
const manageStatusOptions = [{ v: '1', l: '待启动' }, { v: '2', l: '进行中' }, { v: '3', l: '已暂停' }, { v: '4', l: '已完成' }, { v: '5', l: '已终止' }];
const typeLabel = (v?: string) => taskTypeOptions.find((o) => o.v === v)?.l || v || '-';
const stageLabel = (v?: string) => stageOptions.find((o) => o.v === v)?.l || v || '-';
const manageLabel = (v?: string) => manageStatusOptions.find((o) => o.v === v)?.l || v || '-';
const loading = ref(true); const total = ref(0); const dataList = ref<OdmTaskVO[]>([]); const projectOptions = ref<OdmProjectVO[]>([]);
const ids = ref<Array<string | number>>([]); const multiple = ref(true); const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmTaskForm = { taskName: '', taskType: '1', businessStage: '1', manageStatus: '1', currency: 'USD', status: '0' };
const form = ref<OdmTaskForm>({ ...initForm });
const queryParams = reactive<OdmTaskQuery>({ pageNum: 1, pageSize: 10, pendingPromote: false });
const rules = { projectId: [{ required: true, message: '项目不能为空', trigger: 'change' }], taskName: [{ required: true, message: '名称不能为空', trigger: 'blur' }] };
const loadProjects = async () => { const res = await optionOdmProject(); projectOptions.value = res.data || []; };
const getList = async () => { loading.value = true; const res = await listOdmTask(queryParams); dataList.value = res.data.rows; total.value = res.data.total; loading.value = false; };
const handleQuery = () => { queryParams.pageNum = 1; getList(); };
const resetQuery = () => { queryParams.projectId = undefined; queryParams.taskName = undefined; queryParams.taskType = undefined; queryParams.pendingPromote = false; handleQuery(); };
const onSel = (sel: OdmTaskVO[]) => { ids.value = sel.map((i) => i.taskId); multiple.value = !sel.length; };
const handleAdd = () => { form.value = { ...initForm }; dialog.visible = true; dialog.title = '新增线索任务'; };
const handleUpdate = async (row: OdmTaskVO) => { const res = await getOdmTask(row.taskId); form.value = { ...initForm, ...res.data }; dialog.visible = true; dialog.title = '修改线索任务'; };
const submitForm = () => { formRef.value?.validate(async (ok: boolean) => { if (!ok) return; if (form.value.taskId) await updateOdmTask(form.value); else await addOdmTask(form.value); proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; await getList(); }); };
const handleDelete = async (row?: OdmTaskVO) => { const delIds = row?.taskId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmTask(delIds); proxy?.$modal.msgSuccess('删除成功'); await getList(); };
const goDetail = (row: OdmTaskVO) => { router.push(`/odm/task-detail/${row.taskId}`); };
onMounted(async () => { await loadProjects(); await getList(); });
</script>
