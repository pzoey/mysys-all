<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form ref="queryFormRef" :model="queryParams" :inline="true">
        <el-form-item label="父品号" prop="parentItemId">
          <el-select v-model="queryParams.parentItemId" clearable filterable placeholder="父品号" style="width: 220px">
            <el-option v-for="i in itemOptions" :key="i.itemId" :label="`${i.itemCode} / ${i.itemName}`" :value="i.itemId" />
          </el-select>
        </el-form-item>
        <el-form-item label="子件" prop="childItemId">
          <el-select v-model="queryParams.childItemId" clearable filterable placeholder="子件品号" style="width: 220px">
            <el-option v-for="i in itemOptions" :key="i.itemId" :label="`${i.itemCode} / ${i.itemName}`" :value="i.itemId" />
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
            <el-button v-hasPermi="['base:bom:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['base:bom:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['base:bom:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
          </el-col>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="父品号" min-width="160">
          <template #default="scope">{{ scope.row.parentItemCode }} / {{ scope.row.parentItemName }}</template>
        </el-table-column>
        <el-table-column label="子件" min-width="160">
          <template #default="scope">{{ scope.row.childItemCode }} / {{ scope.row.childItemName }}</template>
        </el-table-column>
        <el-table-column label="用量" prop="quantity" width="100" align="center" />
        <el-table-column label="单位" prop="unit" width="80" align="center" />
        <el-table-column label="排序" prop="orderNum" width="80" align="center" />
        <el-table-column label="状态" prop="status" width="90" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.status === '0' ? 'success' : 'info'">{{ scope.row.status === '0' ? '正常' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['base:bom:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)" />
            <el-button v-hasPermi="['base:bom:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="620px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="父品号" prop="parentItemId">
          <el-select v-model="form.parentItemId" filterable placeholder="请选择父品号" style="width: 100%">
            <el-option v-for="i in itemOptions" :key="i.itemId" :label="`${i.itemCode} / ${i.itemName}`" :value="i.itemId" />
          </el-select>
        </el-form-item>
        <el-form-item label="子件" prop="childItemId">
          <el-select v-model="form.childItemId" filterable placeholder="请选择子件" style="width: 100%">
            <el-option v-for="i in itemOptions" :key="i.itemId" :label="`${i.itemCode} / ${i.itemName}`" :value="i.itemId" />
          </el-select>
        </el-form-item>
        <el-form-item label="用量" prop="quantity">
          <el-input-number v-model="form.quantity" :min="0" :precision="6" :step="1" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="单位" prop="unit">
          <el-input v-model="form.unit" placeholder="用量单位" />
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

<script setup lang="ts" name="BaseBom">
import { addBom, delBom, getBom, listBom, updateBom } from '@/api/base/bom';
import type { BomForm, BomQuery, BomVO } from '@/api/base/bom/types';
import { optionItem } from '@/api/base/item';
import type { ItemVO } from '@/api/base/item/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const loading = ref(true);
const total = ref(0);
const dataList = ref<BomVO[]>([]);
const itemOptions = ref<ItemVO[]>([]);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const queryFormRef = ref<ElFormInstance>();
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });

const initForm: BomForm = { quantity: 1, orderNum: 0, status: '0' };
const form = ref<BomForm>({ ...initForm });
const queryParams = ref<BomQuery>({ pageNum: 1, pageSize: 10 });
const rules = {
  parentItemId: [{ required: true, message: '父品号不能为空', trigger: 'change' }],
  childItemId: [{ required: true, message: '子件不能为空', trigger: 'change' }],
  quantity: [{ required: true, message: '用量不能为空', trigger: 'blur' }]
};

const loadItems = async () => {
  const res = await optionItem();
  itemOptions.value = res.data || [];
};
const getList = async () => {
  loading.value = true;
  const res = await listBom(queryParams.value);
  dataList.value = res.data.rows;
  total.value = res.data.total;
  loading.value = false;
};
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};
const resetQuery = () => {
  queryFormRef.value?.resetFields();
  handleQuery();
};
const handleSelectionChange = (selection: BomVO[]) => {
  ids.value = selection.map((i) => i.bomId);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};
const resetForm = () => {
  form.value = { ...initForm };
  formRef.value?.resetFields();
};
const handleAdd = () => {
  resetForm();
  dialog.visible = true;
  dialog.title = '新增 BOM';
};
const handleUpdate = async (row?: BomVO) => {
  resetForm();
  const id = row?.bomId || ids.value[0];
  const res = await getBom(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = '修改 BOM';
};
const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    if (form.value.bomId) await updateBom(form.value);
    else await addBom(form.value);
    proxy?.$modal.msgSuccess('操作成功');
    dialog.visible = false;
    await getList();
  });
};
const handleDelete = async (row?: BomVO) => {
  const delIds = row?.bomId || ids.value;
  await proxy?.$modal.confirm('确认删除选中的 BOM 明细？');
  await delBom(delIds);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

onMounted(async () => {
  await loadItems();
  await getList();
});
</script>
