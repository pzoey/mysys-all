<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form ref="queryFormRef" :model="queryParams" :inline="true">
        <el-form-item label="编码" prop="groupCode">
          <el-input v-model="queryParams.groupCode" clearable placeholder="大类编码" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="名称" prop="groupName">
          <el-input v-model="queryParams.groupName" clearable placeholder="大类名称" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" clearable placeholder="状态" style="width: 120px">
            <el-option label="正常" value="0" />
            <el-option label="停用" value="1" />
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
        <el-row :gutter="10">
          <el-col :span="1.5">
            <el-button v-hasPermi="['base:featureGroup:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['base:featureGroup:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['base:featureGroup:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
          </el-col>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="编码" prop="groupCode" min-width="120" />
        <el-table-column label="名称" prop="groupName" min-width="160" show-overflow-tooltip />
        <el-table-column label="排序" prop="orderNum" width="80" align="center" />
        <el-table-column label="状态" prop="status" width="90" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.status === '0' ? 'success' : 'info'">{{ scope.row.status === '0' ? '正常' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="140" align="center" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['base:featureGroup:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)" />
            <el-button v-hasPermi="['base:featureGroup:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="560px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="大类编码" prop="groupCode">
          <el-input v-model="form.groupCode" placeholder="对应 ERP FEATURE_GROUP 编码" />
        </el-form-item>
        <el-form-item label="大类名称" prop="groupName">
          <el-input v-model="form.groupName" placeholder="请输入名称" />
        </el-form-item>
        <el-form-item label="排序" prop="orderNum">
          <el-input-number v-model="form.orderNum" :min="0" controls-position="right" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio value="0">正常</el-radio>
            <el-radio value="1">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="dialog.visible = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="BaseFeatureGroup">
import {
  addFeatureGroup,
  delFeatureGroup,
  getFeatureGroup,
  listFeatureGroup,
  updateFeatureGroup
} from '@/api/base/featureGroup';
import type { FeatureGroupForm, FeatureGroupQuery, FeatureGroupVO } from '@/api/base/featureGroup/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const loading = ref(true);
const total = ref(0);
const dataList = ref<FeatureGroupVO[]>([]);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const queryFormRef = ref<ElFormInstance>();
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });

const initForm: FeatureGroupForm = { groupCode: '', groupName: '', orderNum: 0, status: '0', remark: '' };
const form = ref<FeatureGroupForm>({ ...initForm });
const queryParams = ref<FeatureGroupQuery>({ pageNum: 1, pageSize: 10, groupCode: undefined, groupName: undefined, status: undefined });
const rules = {
  groupCode: [{ required: true, message: '大类编码不能为空', trigger: 'blur' }],
  groupName: [{ required: true, message: '大类名称不能为空', trigger: 'blur' }]
};

const getList = async () => {
  loading.value = true;
  const res = await listFeatureGroup(queryParams.value);
  dataList.value = res.data.rows;
  total.value = res.data.total;
  loading.value = false;
};
const handleQuery = () => { queryParams.value.pageNum = 1; getList(); };
const resetQuery = () => { queryFormRef.value?.resetFields(); handleQuery(); };
const handleSelectionChange = (selection: FeatureGroupVO[]) => {
  ids.value = selection.map((i) => i.groupId);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};
const resetForm = () => { form.value = { ...initForm }; formRef.value?.resetFields(); };
const handleAdd = () => { resetForm(); dialog.visible = true; dialog.title = '新增物料大类'; };
const handleUpdate = async (row?: FeatureGroupVO) => {
  resetForm();
  const id = row?.groupId || ids.value[0];
  const res = await getFeatureGroup(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = '修改物料大类';
};
const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    if (form.value.groupId) await updateFeatureGroup(form.value);
    else await addFeatureGroup(form.value);
    proxy?.$modal.msgSuccess('操作成功');
    dialog.visible = false;
    await getList();
  });
};
const handleDelete = async (row?: FeatureGroupVO) => {
  const delIds = row?.groupId || ids.value;
  await proxy?.$modal.confirm('确认删除选中的物料大类？');
  await delFeatureGroup(delIds);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};
onMounted(() => getList());
</script>
