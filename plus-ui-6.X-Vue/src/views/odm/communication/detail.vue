<template>
 <div class="p-2" v-loading="loading">
  <el-card v-if="detail" class="mb-[10px]"><div class="flex items-center gap-2 mb-3"><el-button icon="Back" @click="router.back()">返回</el-button><span class="text-lg font-semibold">{{detail.communication.subject}}</span></div>
   <el-descriptions :column="3" border><el-descriptions-item label="编号">{{detail.communication.communicationCode}}</el-descriptions-item><el-descriptions-item label="时间">{{detail.communication.occurredAt}}</el-descriptions-item><el-descriptions-item label="方式/方向">{{detail.communication.communicationType}} / {{detail.communication.direction}}</el-descriptions-item><el-descriptions-item label="客户">{{detail.communication.customerName||detail.communication.customerId}}</el-descriptions-item><el-descriptions-item label="联系人">{{detail.communication.contactName||detail.communication.contactId}}</el-descriptions-item><el-descriptions-item label="沟通人员">{{detail.communication.participantUserIds}}</el-descriptions-item></el-descriptions>
  </el-card>
  <el-card v-if="detail"><el-tabs v-model="tab">
   <el-tab-pane label="沟通内容" name="content"><div class="whitespace-pre-wrap">{{detail.communication.content}}</div><el-divider>下一步沟通计划</el-divider><p>{{detail.communication.nextPlan}}</p><p>{{detail.communication.nextAt}} · {{detail.communication.nextOwnerId}}</p></el-tab-pane>
   <el-tab-pane label="原始消息" name="messages"><el-table :data="detail.messages" border><el-table-column prop="receivedAt" label="时间"/><el-table-column prop="subject" label="主题"/><el-table-column label="查看"><template #default="{row}"><el-button link @click="router.push('/odm/customer-message-detail/'+row.messageId)">原文</el-button></template></el-table-column></el-table></el-tab-pane>
   <el-tab-pane label="业务关联" name="relations"><el-table :data="detail.relations" border><el-table-column prop="objectType" label="业务类型"/><el-table-column prop="objectId" label="业务ID"/></el-table></el-tab-pane>
   <el-tab-pane label="附件" name="files"><OdmFilePanel biz-type="communication" :biz-id="detail.communication.communicationId" /></el-tab-pane>
  </el-tabs></el-card>
  <el-empty v-else-if="!loading" description="记录不存在或无权访问" />
 </div>
</template>
<script setup lang="ts" name="OdmCommunicationDetail">
import { getCommunication } from '@/api/odm/messageCenter';
import type { CommunicationDetail } from '@/api/odm/messageCenter/types';
import OdmFilePanel from '@/views/odm/components/OdmFilePanel.vue';
const route=useRoute(),router=useRouter();const boundPath=route.path;
const detail=ref<CommunicationDetail>(),loading=ref(false),tab=ref('content');
const load=async()=>{if(route.path!==boundPath)return;detail.value=undefined;loading.value=true;try{detail.value=(await getCommunication(String(route.params.id))).data;}finally{loading.value=false;}};
onMounted(load);onActivated(load);
</script>
