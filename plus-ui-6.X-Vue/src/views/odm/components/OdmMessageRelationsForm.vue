<template>
  <el-form label-width="110px">
    <el-form-item label="客户"><el-select v-model="model.customerId" filterable :disabled="lockCustomer" @change="changeCustomer"><el-option v-for="o in customers" :key="o.customerId" :label="o.customerName" :value="o.customerId" /></el-select></el-form-item>
    <el-form-item label="品牌"><el-select v-model="model.brandId" clearable filterable @change="model.projectId=undefined;model.leadTaskId=undefined"><el-option v-for="o in filteredBrands" :key="o.brandId" :label="o.brandName" :value="o.brandId" /></el-select></el-form-item>
    <el-form-item label="项目"><el-select v-model="model.projectId" clearable filterable @change="model.leadTaskId=undefined"><el-option v-for="o in filteredProjects" :key="o.projectId" :label="o.projectName" :value="o.projectId" /></el-select></el-form-item>
    <el-form-item label="线索任务"><el-select v-model="model.leadTaskId" clearable filterable><el-option v-for="o in filteredTasks" :key="o.taskId" :label="o.taskName" :value="o.taskId" /></el-select></el-form-item>
  </el-form>
</template>
<script setup lang="ts">
import { optionOdmCustomer } from '@/api/odm/customer';
import { optionOdmBrand } from '@/api/odm/brand';
import { optionOdmProject } from '@/api/odm/project';
import { optionOdmTask } from '@/api/odm/task';
import type { OdmCustomerVO } from '@/api/odm/customer/types';
import type { OdmBrandVO } from '@/api/odm/brand/types';
import type { OdmProjectVO } from '@/api/odm/project/types';
import type { OdmTaskVO } from '@/api/odm/task/types';
import type { Relation } from '@/api/odm/messageCenter/types';
import { checkPermi } from '@/utils/permission';
defineProps<{lockCustomer?: boolean}>();
const model=defineModel<Relation>({required:true});
const customers=ref<OdmCustomerVO[]>([]),brands=ref<OdmBrandVO[]>([]),projects=ref<OdmProjectVO[]>([]),tasks=ref<OdmTaskVO[]>([]);
const same=(a:unknown,b:unknown)=>a!=null && b!=null && String(a)===String(b);
const filteredBrands=computed(()=>brands.value.filter(o=>same(o.customerId,model.value.customerId)));
const filteredProjects=computed(()=>projects.value.filter(o=>same(o.customerId,model.value.customerId)&&(!model.value.brandId||same(o.brandId,model.value.brandId))));
const filteredTasks=computed(()=>tasks.value.filter(o=>same(o.customerId,model.value.customerId)&&(!model.value.projectId||same(o.projectId,model.value.projectId))&&(!model.value.brandId||same(o.brandId,model.value.brandId))));
const changeCustomer=()=>{model.value.brandId=undefined;model.value.projectId=undefined;model.value.leadTaskId=undefined;};
onMounted(async()=>{
 await Promise.all([
 checkPermi(['odm:customer:list'])?optionOdmCustomer().then(r=>{customers.value=r.data||[];}):Promise.resolve(),
 checkPermi(['odm:brand:list'])?optionOdmBrand().then(r=>{brands.value=r.data||[];}):Promise.resolve(),
 checkPermi(['odm:project:list'])?optionOdmProject().then(r=>{projects.value=r.data||[];}):Promise.resolve(),
 checkPermi(['odm:task:list'])?optionOdmTask().then(r=>{tasks.value=r.data||[];}):Promise.resolve()
 ]);
});
</script>
