<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form ref="queryFormRef" :model="queryParams" :inline="true">
        <el-form-item label="品号" prop="itemCode">
          <el-input v-model="queryParams.itemCode" clearable placeholder="品号编码" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="品名" prop="itemName">
          <el-input v-model="queryParams.itemName" clearable placeholder="品名" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="大类" prop="featureGroupId">
          <el-select v-model="queryParams.featureGroupId" clearable filterable placeholder="物料大类" style="width: 180px">
            <el-option v-for="g in groupOptions" :key="g.groupId" :label="g.groupName" :value="g.groupId" />
          </el-select>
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
            <el-button v-hasPermi="['base:item:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['base:item:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['base:item:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
          </el-col>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="主图" width="80" align="center">
          <template #default="scope">
            <image-preview v-if="scope.row.coverUrl" :src="scope.row.coverUrl" :width="40" :height="40" />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="品号" prop="itemCode" min-width="120" />
        <el-table-column label="品名" prop="itemName" min-width="160" show-overflow-tooltip />
        <el-table-column label="规格" prop="spec" min-width="120" show-overflow-tooltip />
        <el-table-column label="大类" prop="featureGroupName" min-width="120" show-overflow-tooltip />
        <el-table-column label="单位" prop="unit" width="80" align="center" />
        <el-table-column label="状态" prop="status" width="90" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.status === '0' ? 'success' : 'info'">{{ scope.row.status === '0' ? '正常' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['base:item:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)" />
            <el-button v-hasPermi="['base:item:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="760px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="品号编码" prop="itemCode">
              <el-input v-model="form.itemCode" placeholder="对应 ERP ITEM 编码" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品名" prop="itemName">
              <el-input v-model="form.itemName" placeholder="请输入品名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="物料大类" prop="featureGroupId">
              <el-select v-model="form.featureGroupId" clearable filterable placeholder="请选择大类" style="width: 100%">
                <el-option v-for="g in groupOptions" :key="g.groupId" :label="`${g.groupCode} / ${g.groupName}`" :value="g.groupId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单位" prop="unit">
              <el-input v-model="form.unit" placeholder="如 PCS / KG" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="规格" prop="spec">
              <el-input v-model="form.spec" placeholder="规格描述" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="简述" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="长(mm)" prop="lengthMm"><el-input v-model="form.lengthMm" /></el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="宽(mm)" prop="widthMm"><el-input v-model="form.widthMm" /></el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="高(mm)" prop="heightMm"><el-input v-model="form.heightMm" /></el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="重(kg)" prop="weightKg"><el-input v-model="form.weightKg" /></el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="主图/相册" prop="imageOssIds">
              <image-upload v-model="coverImages" :limit="8" />
              <div class="el-upload__tip">首张默认作为主图；写入 base_item.cover_oss_id 与 base_item_image</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio value="0">正常</el-radio>
                <el-radio value="1">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="dialog.visible = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="BaseItem">
import { addItem, delItem, getItem, listItem, updateItem } from '@/api/base/item';
import type { ItemForm, ItemQuery, ItemVO } from '@/api/base/item/types';
import { optionFeatureGroup } from '@/api/base/featureGroup';
import type { FeatureGroupVO } from '@/api/base/featureGroup/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const loading = ref(true);
const total = ref(0);
const dataList = ref<ItemVO[]>([]);
const groupOptions = ref<FeatureGroupVO[]>([]);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const queryFormRef = ref<ElFormInstance>();
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const coverImages = ref<string>('');

const initForm: ItemForm = {
  itemCode: '',
  itemName: '',
  status: '0',
  imageOssIds: []
};
const form = ref<ItemForm>({ ...initForm });
const queryParams = ref<ItemQuery>({ pageNum: 1, pageSize: 10 });
const rules = {
  itemCode: [{ required: true, message: '品号编码不能为空', trigger: 'blur' }],
  itemName: [{ required: true, message: '品名不能为空', trigger: 'blur' }]
};

const loadGroups = async () => {
  const res = await optionFeatureGroup();
  groupOptions.value = res.data || [];
};

const getList = async () => {
  loading.value = true;
  const res = await listItem(queryParams.value);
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
const handleSelectionChange = (selection: ItemVO[]) => {
  ids.value = selection.map((i) => i.itemId);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};
const resetForm = () => {
  form.value = { ...initForm, imageOssIds: [] };
  coverImages.value = '';
  formRef.value?.resetFields();
};
const handleAdd = () => {
  resetForm();
  dialog.visible = true;
  dialog.title = '新增品号';
};
const handleUpdate = async (row?: ItemVO) => {
  resetForm();
  const id = row?.itemId || ids.value[0];
  const res = await getItem(id);
  Object.assign(form.value, res.data);
  const imgs = (res.data.images || []).map((i) => i.ossId);
  if ((!imgs || imgs.length === 0) && res.data.coverOssId) {
    coverImages.value = String(res.data.coverOssId);
  } else {
    coverImages.value = imgs.join(',');
  }
  dialog.visible = true;
  dialog.title = '修改品号';
};
const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const ossIds = coverImages.value
      ? coverImages.value
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean)
      : [];
    form.value.imageOssIds = ossIds;
    form.value.coverOssId = ossIds.length ? ossIds[0] : undefined;
    if (form.value.itemId) await updateItem(form.value);
    else await addItem(form.value);
    proxy?.$modal.msgSuccess('操作成功');
    dialog.visible = false;
    await getList();
  });
};
const handleDelete = async (row?: ItemVO) => {
  const delIds = row?.itemId || ids.value;
  await proxy?.$modal.confirm('确认删除选中的品号？');
  await delItem(delIds);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

onMounted(async () => {
  await loadGroups();
  await getList();
});
</script>
