<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="任务">
          <el-select v-model="queryParams.taskId" clearable filterable style="width: 240px">
            <el-option v-for="t in taskOptions" :key="t.taskId" :label="`${t.taskCode || t.taskId} / ${t.taskName}`" :value="t.taskId" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="queryParams.followType" clearable style="width: 160px">
            <el-option v-for="o in followTypeOptions" :key="o.v" :label="o.l" :value="o.v" />
          </el-select>
        </el-form-item>
        <el-form-item label="执行状态">
          <el-select v-model="queryParams.execStatus" clearable style="width: 140px">
            <el-option v-for="o in execOptions" :key="o.v" :label="o.l" :value="o.v" />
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
        <el-button v-hasPermi="['odm:follow:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        <el-button v-hasPermi="['odm:follow:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </template>
      <el-table v-loading="loading" border :data="dataList" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="任务" min-width="150"><template #default="{ row }">{{ row.taskCode }} / {{ row.taskName }}</template></el-table-column>
        <el-table-column label="标题" prop="followTitle" min-width="160" show-overflow-tooltip />
        <el-table-column label="类型" width="120" align="center"><template #default="{ row }">{{ followTypeLabel(row.followType) }}</template></el-table-column>
        <el-table-column label="执行状态" width="100" align="center"><template #default="{ row }">{{ execLabel(row.execStatus) }}</template></el-table-column>
        <el-table-column label="期望完成" prop="planCompleteDate" width="110" align="center" />
        <el-table-column label="报价" prop="finalPrice" width="100" align="right" />
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="['odm:follow:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
            <el-button v-hasPermi="['odm:follow:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="780px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="所属任务" prop="taskId"><el-select v-model="form.taskId" filterable style="width:100%"><el-option v-for="t in taskOptions" :key="t.taskId" :label="`${t.taskCode || t.taskId} / ${t.taskName}`" :value="t.taskId" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="跟进编号" prop="followCode"><el-input v-model="form.followCode" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="跟进标题" prop="followTitle"><el-input v-model="form.followTitle" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="跟进类型" prop="followType"><el-select v-model="form.followType" style="width:100%"><el-option v-for="o in followTypeOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="执行状态" prop="execStatus"><el-select v-model="form.execStatus" style="width:100%"><el-option v-for="o in execOptions" :key="o.v" :label="o.l" :value="o.v" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="期望完成" prop="planCompleteDate"><el-date-picker v-model="form.planCompleteDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="实际完成" prop="completeDate"><el-date-picker v-model="form.completeDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="预计数量" prop="preOrderQty"><el-input v-model="form.preOrderQty" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="本次报价" prop="finalPrice"><el-input v-model="form.finalPrice" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="PO号" prop="orderPoNum"><el-input v-model="form.orderPoNum" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="请求说明" prop="requestNote"><el-input v-model="form.requestNote" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="回复说明" prop="responseNote"><el-input v-model="form.responseNote" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="验收说明" prop="confirmNote"><el-input v-model="form.confirmNote" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer><el-button type="primary" @click="submitForm">确定</el-button><el-button @click="dialog.visible=false">取消</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmFollow">
import { optionOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { addOdmFollow, delOdmFollow, getOdmFollow, listOdmFollow, updateOdmFollow } from '@/api/odm/follow';
import type { OdmFollowForm, OdmFollowQuery, OdmFollowVO } from '@/api/odm/follow/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const followTypeOptions = [{ v: '1', l: '方案设计' }, { v: '2', l: '产品报价' }, { v: '3', l: '产品打样' }, { v: '4', l: '订单需求评审' }];
const execOptions = [{ v: '1', l: '待执行' }, { v: '2', l: '执行中' }, { v: '3', l: '待验收' }, { v: '4', l: '验收中' }, { v: '5', l: '已完成' }];
const followTypeLabel = (v?: string) => followTypeOptions.find((o) => o.v === v)?.l || v || '-';
const execLabel = (v?: string) => execOptions.find((o) => o.v === v)?.l || v || '-';
const loading = ref(true); const total = ref(0); const dataList = ref<OdmFollowVO[]>([]); const taskOptions = ref<OdmTaskVO[]>([]);
const ids = ref<Array<string | number>>([]); const multiple = ref(true); const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmFollowForm = { followTitle: '', followType: '1', execStatus: '1', status: '0' };
const form = ref<OdmFollowForm>({ ...initForm });
const queryParams = reactive<OdmFollowQuery>({ pageNum: 1, pageSize: 10 });
const rules = { taskId: [{ required: true, message: '任务不能为空', trigger: 'change' }], followTitle: [{ required: true, message: '标题不能为空', trigger: 'blur' }] };
const loadTasks = async () => { const res = await optionOdmTask(); taskOptions.value = res.data || []; };
const getList = async () => { loading.value = true; const res = await listOdmFollow(queryParams); dataList.value = res.data.rows; total.value = res.data.total; loading.value = false; };
const handleQuery = () => { queryParams.pageNum = 1; getList(); };
const resetQuery = () => { queryParams.taskId = undefined; queryParams.followType = undefined; queryParams.execStatus = undefined; handleQuery(); };
const onSel = (sel: OdmFollowVO[]) => { ids.value = sel.map((i) => i.followId); multiple.value = !sel.length; };
const handleAdd = () => { form.value = { ...initForm }; dialog.visible = true; dialog.title = '新增任务跟进'; };
const handleUpdate = async (row: OdmFollowVO) => { const res = await getOdmFollow(row.followId); form.value = { ...initForm, ...res.data }; dialog.visible = true; dialog.title = '修改任务跟进'; };
const submitForm = () => { formRef.value?.validate(async (ok: boolean) => { if (!ok) return; if (form.value.followId) await updateOdmFollow(form.value); else await addOdmFollow(form.value); proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; await getList(); }); };
const handleDelete = async (row?: OdmFollowVO) => { const delIds = row?.followId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmFollow(delIds); proxy?.$modal.msgSuccess('删除成功'); await getList(); };
onMounted(async () => { await loadTasks(); await getList(); });
</script>
