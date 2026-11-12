<template><div class="p-2" v-loading="loading"><el-card v-if="customer" class="mb-[10px]"><div class="flex gap-2 items-center mb-3"><el-button icon="Back" @click="router.back()">返回</el-button><span class="text-lg font-semibold">{{customer.customerName}}</span></div><el-descriptions :column="3" border><el-descriptions-item label="代码">{{customer.customerCode}}</el-descriptions-item><el-descriptions-item label="电话">{{customer.phone}}</el-descriptions-item><el-descriptions-item label="地址">{{customer.address}}</el-descriptions-item></el-descriptions></el-card><el-card v-if="customer"><el-tabs v-model="tab"><el-tab-pane v-if="checkPermi(['odm:communication:list'])" label="消息沟通" name="communication"><OdmCommunicationPanel :customer-id="customer.customerId" object-type="customer" :object-id="customer.customerId"/></el-tab-pane><el-tab-pane v-if="checkPermi(['odm:contact:list'])" label="客户联系人" name="contacts"><OdmContactPanel v-if="tab==='contacts'" :customer-id="customer.customerId"/></el-tab-pane></el-tabs></el-card><el-empty v-else-if="!loading" description="客户不存在或无权访问"/></div></template>
<script setup lang="ts" name="OdmCustomerDetail">
import {getOdmCustomer} from '@/api/odm/customer';
import type {OdmCustomerVO} from '@/api/odm/customer/types';
import OdmCommunicationPanel from '@/views/odm/components/OdmCommunicationPanel.vue';
import OdmContactPanel from '@/views/odm/components/OdmContactPanel.vue';
import {checkPermi} from '@/utils/permission';
const route=useRoute(),router=useRouter();const customer=ref<OdmCustomerVO>(),loading=ref(false),tab=ref('communication');
const load=async()=>{if(!route.path.startsWith('/odm/customer-detail/'))return;customer.value=undefined;loading.value=true;try{customer.value=(await getOdmCustomer(String(route.params.id))).data;}finally{loading.value=false;}};
watch(()=>route.params.id,load);onMounted(load);
</script>
