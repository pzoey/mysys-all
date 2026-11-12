<template>
 <div><el-button v-hasPermi="['odm:contact:add']" type="primary" plain class="mb-2" @click="form={customerId,contactName:'',status:'ACTIVE'};dialog=true">新增联系人</el-button>
  <el-table :data="rows" border v-loading="loading"><el-table-column prop="contactName" label="姓名"/><el-table-column prop="email" label="邮箱"/><el-table-column prop="phone" label="电话"/><el-table-column prop="position" label="职务"/><el-table-column prop="status" label="状态"/><el-table-column label="操作"><template #default="{row}"><el-button v-hasPermi="['odm:contact:edit']" link @click="form={contactId:row.contactId,customerId,contactName:row.contactName,email:row.email,phone:row.phone,position:row.position,status:row.status};dialog=true">修改</el-button></template></el-table-column></el-table>
  <el-dialog v-model="dialog" title="客户联系人" width="600px" append-to-body destroy-on-close><el-form label-width="100px"><el-form-item label="姓名" required><el-input v-model="form.contactName" maxlength="100"/></el-form-item><el-form-item label="邮箱"><el-input v-model="form.email" maxlength="254"/></el-form-item><el-form-item label="电话"><el-input v-model="form.phone" maxlength="50"/></el-form-item><el-form-item label="职务"><el-input v-model="form.position" maxlength="100"/></el-form-item><el-form-item label="状态"><el-select v-model="form.status"><el-option label="正常" value="ACTIVE"/><el-option label="停用" value="INACTIVE"/></el-select></el-form-item></el-form><template #footer><el-button type="primary" :loading="saving" @click="save">保存</el-button></template></el-dialog>
 </div>
</template>
<script setup lang="ts">
import {listContacts,saveContact} from '@/api/odm/messageCenter';
import type {Id,CustomerContact} from '@/api/odm/messageCenter/types';
const props=defineProps<{customerId:Id}>();const {proxy}=getCurrentInstance() as ComponentInternalInstance;
const rows=ref<CustomerContact[]>([]),loading=ref(false),dialog=ref(false),saving=ref(false),form=ref<Partial<CustomerContact>>({});
const load=async()=>{rows.value=[];loading.value=true;try{rows.value=(await listContacts(props.customerId)).data||[];}finally{loading.value=false;}};
const save=async()=>{if(!form.value.contactName?.trim()){proxy?.$modal.msgError('请填写姓名');return;}saving.value=true;try{await saveContact({...form.value,customerId:props.customerId});dialog.value=false;await load();}finally{saving.value=false;}};
watch(()=>props.customerId,load,{immediate:true});
</script>
