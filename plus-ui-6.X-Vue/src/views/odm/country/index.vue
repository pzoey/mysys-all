<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="编码"><el-input v-model="queryParams.countryCode" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="queryParams.countryName" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="() => { queryParams = { pageNum: 1, pageSize: 10 }; getList(); }">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <template #header>
        <el-button v-hasPermi="['odm:country:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        <el-button v-hasPermi="['odm:country:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </template>
      <el-table v-loading="loading" border :data="dataList" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="编码" prop="countryCode" min-width="100" />
        <el-table-column label="名称" prop="countryName" min-width="120" />
        <el-table-column label="英文名" prop="countryNameEn" min-width="120" />
        <el-table-column label="区号" prop="phoneCode" width="90" />
        <el-table-column label="排序" prop="orderNum" width="80" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }"><el-tag :type="row.status === '0' ? 'success' : 'info'">{{ row.status === '0' ? '正常' : '停用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="['odm:country:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
            <el-button v-hasPermi="['odm:country:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="560px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="编码" prop="countryCode"><el-input v-model="form.countryCode" /></el-form-item>
        <el-form-item label="名称" prop="countryName"><el-input v-model="form.countryName" /></el-form-item>
        <el-form-item label="英文名" prop="countryNameEn"><el-input v-model="form.countryNameEn" /></el-form-item>
        <el-form-item label="区号" prop="phoneCode"><el-input v-model="form.phoneCode" /></el-form-item>
        <el-form-item label="排序" prop="orderNum"><el-input-number v-model="form.orderNum" :min="0" /></el-form-item>
        <el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">确定</el-button>
        <el-button @click="dialog.visible = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmCountry">
import { addOdmCountry, delOdmCountry, getOdmCountry, listOdmCountry, updateOdmCountry } from '@/api/odm/country';
import type { OdmCountryForm, OdmCountryQuery, OdmCountryVO } from '@/api/odm/country/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const loading = ref(true); const total = ref(0); const dataList = ref<OdmCountryVO[]>([]);
const ids = ref<Array<string | number>>([]); const multiple = ref(true); const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmCountryForm = { countryCode: '', countryName: '', orderNum: 0, status: '0' };
const form = ref<OdmCountryForm>({ ...initForm });
let queryParams = reactive<OdmCountryQuery>({ pageNum: 1, pageSize: 10 });
const rules = { countryCode: [{ required: true, message: '编码不能为空', trigger: 'blur' }], countryName: [{ required: true, message: '名称不能为空', trigger: 'blur' }] };
const getList = async () => { loading.value = true; const res = await listOdmCountry(queryParams); dataList.value = res.data.rows; total.value = res.data.total; loading.value = false; };
const handleQuery = () => { queryParams.pageNum = 1; getList(); };
const onSel = (sel: OdmCountryVO[]) => { ids.value = sel.map((i) => i.countryId); multiple.value = !sel.length; };
const handleAdd = () => { form.value = { ...initForm }; dialog.visible = true; dialog.title = '新增国家'; };
const handleUpdate = async (row: OdmCountryVO) => { const res = await getOdmCountry(row.countryId); form.value = { ...initForm, ...res.data }; dialog.visible = true; dialog.title = '修改国家'; };
const submitForm = () => { formRef.value?.validate(async (ok: boolean) => { if (!ok) return; if (form.value.countryId) await updateOdmCountry(form.value); else await addOdmCountry(form.value); proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; await getList(); }); };
const handleDelete = async (row?: OdmCountryVO) => { const delIds = row?.countryId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmCountry(delIds); proxy?.$modal.msgSuccess('删除成功'); await getList(); };
onMounted(getList);
</script>
