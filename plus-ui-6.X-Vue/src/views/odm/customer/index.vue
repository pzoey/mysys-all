<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="代码"><el-input v-model="queryParams.customerCode" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="queryParams.customerName" clearable @keyup.enter="handleQuery" /></el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="() => { queryParams = { pageNum: 1, pageSize: 10 }; getList(); }">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <template #header>
        <el-button v-hasPermi="['odm:customer:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        <el-button v-hasPermi="['odm:customer:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">删除</el-button>
      </template>
      <el-table v-loading="loading" border :data="dataList" @selection-change="onSel">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column label="代码" prop="customerCode" min-width="110" />
        <el-table-column label="名称" prop="customerName" min-width="160" show-overflow-tooltip />
        <el-table-column label="注册国" prop="countryName" min-width="100" />
        <el-table-column label="电话" prop="phone" min-width="110" />
        <el-table-column label="币种" prop="currency" width="80" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }"><el-tag :type="row.status === '0' ? 'success' : 'info'">{{ row.status === '0' ? '正常' : '停用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-hasPermi="['odm:customer:edit']" link type="primary" icon="Edit" @click="handleUpdate(row)" />
            <el-button v-hasPermi="['odm:customer:remove']" link type="primary" icon="Delete" @click="handleDelete(row)" />
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="720px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="客户代码" prop="customerCode"><el-input v-model="form.customerCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="客户名称" prop="customerName"><el-input v-model="form.customerName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="注册国家" prop="countryId">
            <el-select v-model="form.countryId" clearable filterable style="width:100%"><el-option v-for="c in countryOptions" :key="c.countryId" :label="c.countryName" :value="c.countryId" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="电话" prop="phone"><el-input v-model="form.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="币种" prop="currency"><el-input v-model="form.currency" placeholder="USD/CNY" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="地址" prop="address"><el-input v-model="form.address" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer><el-button type="primary" @click="submitForm">确定</el-button><el-button @click="dialog.visible=false">取消</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts" name="OdmCustomer">
import { optionOdmCountry } from '@/api/odm/country';
import type { OdmCountryVO } from '@/api/odm/country/types';
import { addOdmCustomer, delOdmCustomer, getOdmCustomer, listOdmCustomer, updateOdmCustomer } from '@/api/odm/customer';
import type { OdmCustomerForm, OdmCustomerQuery, OdmCustomerVO } from '@/api/odm/customer/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const loading = ref(true); const total = ref(0); const dataList = ref<OdmCustomerVO[]>([]); const countryOptions = ref<OdmCountryVO[]>([]);
const ids = ref<Array<string | number>>([]); const multiple = ref(true); const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const initForm: OdmCustomerForm = { customerCode: '', customerName: '', status: '0' };
const form = ref<OdmCustomerForm>({ ...initForm });
let queryParams = reactive<OdmCustomerQuery>({ pageNum: 1, pageSize: 10 });
const rules = { customerCode: [{ required: true, message: '代码不能为空', trigger: 'blur' }], customerName: [{ required: true, message: '名称不能为空', trigger: 'blur' }] };
const getList = async () => { loading.value = true; const res = await listOdmCustomer(queryParams); dataList.value = res.data.rows; total.value = res.data.total; loading.value = false; };
const handleQuery = () => { queryParams.pageNum = 1; getList(); };
const onSel = (sel: OdmCustomerVO[]) => { ids.value = sel.map((i) => i.customerId); multiple.value = !sel.length; };
const handleAdd = () => { form.value = { ...initForm }; dialog.visible = true; dialog.title = '新增客户'; };
const handleUpdate = async (row: OdmCustomerVO) => { const res = await getOdmCustomer(row.customerId); form.value = { ...initForm, ...res.data }; dialog.visible = true; dialog.title = '修改客户'; };
const submitForm = () => { formRef.value?.validate(async (ok: boolean) => { if (!ok) return; if (form.value.customerId) await updateOdmCustomer(form.value); else await addOdmCustomer(form.value); proxy?.$modal.msgSuccess('操作成功'); dialog.visible = false; await getList(); }); };
const handleDelete = async (row?: OdmCustomerVO) => { const delIds = row?.customerId || ids.value; await proxy?.$modal.confirm('确认删除？'); await delOdmCustomer(delIds); proxy?.$modal.msgSuccess('删除成功'); await getList(); };
onMounted(async () => { countryOptions.value = (await optionOdmCountry()).data || []; await getList(); });
</script>
