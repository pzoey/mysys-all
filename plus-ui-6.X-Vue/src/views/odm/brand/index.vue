<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="客户">
          <el-select v-model="queryParams.customerId" clearable filterable style="width: 180px" @change="handleQuery">
            <el-option v-for="c in customerOptions" :key="c.customerId" :label="c.customerName" :value="c.customerId" />
          </el-select>
        </el-form-item>
        <el-form-item label="编码"><el-input v-model="queryParams.brandCode" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="queryParams.brandName" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <template #header>
        <el-button v-hasPermi="['odm:brand:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        <el-button v-hasPermi="['odm:brand:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </template>
      <el-table v-loading="loading" border :data="dataList" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="客户" prop="customerName" min-width="140" show-overflow-tooltip />
        <el-table-column label="编码" prop="brandCode" min-width="110" />
        <el-table-column label="名称" prop="brandName" min-width="140" show-overflow-tooltip />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }"><el-tag :type="row.status === '0' ? 'success' : 'info'">{{ row.status === '0' ? '正常' : '停用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="['odm:brand:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
            <el-button v-hasPermi="['odm:brand:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="640px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属客户" prop="customerId">
          <el-select v-model="form.customerId" filterable style="width:100%"><el-option v-for="c in customerOptions" :key="c.customerId" :label="c.customerName" :value="c.customerId" /></el-select>
        </el-form-item>
        <el-form-item label="品牌编码" prop="brandCode"><el-input v-model="form.brandCode" /></el-form-item>
        <el-form-item label="品牌名称" prop="brandName"><el-input v-model="form.brandName" /></el-form-item>
        <el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer><el-button type="primary" @click="submitForm">确定</el-button><el-button @click="dialog.visible=false">取消</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmBrand">
import { optionOdmCustomer } from '@/api/odm/customer';
import type { OdmCustomerVO } from '@/api/odm/customer/types';
import { addOdmBrand, delOdmBrand, getOdmBrand, listOdmBrand, updateOdmBrand } from '@/api/odm/brand';
import type { OdmBrandForm, OdmBrandQuery, OdmBrandVO } from '@/api/odm/brand/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const loading = ref(true); const total = ref(0); const dataList = ref<OdmBrandVO[]>([]); const customerOptions = ref<OdmCustomerVO[]>([]);
const ids = ref<Array<string | number>>([]); const multiple = ref(true); const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmBrandForm = { customerId: undefined, brandCode: '', brandName: '', status: '0' };
const form = ref<OdmBrandForm>({ ...initForm });
let queryParams = reactive<OdmBrandQuery>({ pageNum: 1, pageSize: 10 });
const rules = {
  customerId: [{ required: true, message: '客户不能为空', trigger: 'change' }],
  brandCode: [{ required: true, message: '编码不能为空', trigger: 'blur' }],
  brandName: [{ required: true, message: '名称不能为空', trigger: 'blur' }]
};
const getList = async () => { loading.value = true; const res = await listOdmBrand(queryParams); dataList.value = res.data.rows; total.value = res.data.total; loading.value = false; };
const handleQuery = () => { queryParams.pageNum = 1; getList(); };
const resetQuery = () => { queryParams.pageNum = 1; queryParams.pageSize = 10; queryParams.customerId = undefined; queryParams.brandCode = undefined; queryParams.brandName = undefined; getList(); };
const onSel = (sel: OdmBrandVO[]) => { ids.value = sel.map((i) => i.brandId); multiple.value = !sel.length; };
const handleAdd = () => { form.value = { ...initForm }; dialog.visible = true; dialog.title = '新增品牌'; };
const handleUpdate = async (row: OdmBrandVO) => { const res = await getOdmBrand(row.brandId); form.value = { ...initForm, ...res.data }; dialog.visible = true; dialog.title = '修改品牌'; };
const submitForm = () => { formRef.value?.validate(async (ok: boolean) => { if (!ok) return; if (form.value.brandId) await updateOdmBrand(form.value); else await addOdmBrand(form.value); proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; await getList(); }); };
const handleDelete = async (row?: OdmBrandVO) => { const delIds = row?.brandId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmBrand(delIds); proxy?.$modal.msgSuccess('删除成功'); await getList(); };
onMounted(async () => { customerOptions.value = (await optionOdmCustomer()).data || []; await getList(); });
</script>
