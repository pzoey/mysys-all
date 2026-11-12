<template>
 <div class="p-2" v-loading="loading">
  <el-card v-if="detail" class="mb-[10px]">
   <div class="flex items-center justify-between mb-3"><div class="flex items-center gap-2"><el-button icon="Back" @click="router.back()">返回</el-button><span class="text-lg font-semibold">{{detail.message.subject||'客户消息'}}</span></div><el-button @click="load">刷新</el-button></div>
   <el-descriptions :column="3" border><el-descriptions-item label="发件人">{{detail.message.sender}}</el-descriptions-item><el-descriptions-item label="渠道">{{detail.message.channel}}</el-descriptions-item><el-descriptions-item label="接收时间">{{detail.message.receivedAt}}</el-descriptions-item><el-descriptions-item label="客户">{{detail.message.customerName||detail.message.customerId||'待关联'}}</el-descriptions-item><el-descriptions-item label="处理人">{{detail.message.assigneeName||detail.message.assigneeId}}</el-descriptions-item><el-descriptions-item label="状态">{{detail.message.status}}</el-descriptions-item></el-descriptions>
   <div class="mt-3 flex gap-2 items-center">
    <el-select v-model="status" style="width:140px"><el-option label="待处理" value="NEW"/><el-option label="处理中" value="PROCESSING"/><el-option label="已处理" value="DONE"/><el-option label="忽略" value="IGNORED"/></el-select>
    <el-button v-hasPermi="['odm:customerMessage:edit']" :loading="saving" @click="saveStatus">更新状态</el-button>
    <el-button v-hasPermi="['odm:customerMessage:edit']" @click="userRef?.open()">分配处理人</el-button>
    <el-button v-hasPermi="['odm:customerMessage:link']" @click="relation={customerId:detail.message.customerId};linkDialog=true">关联业务</el-button>
    <el-button v-hasPermi="['odm:task:add']" @click="relation={customerId:detail.message.customerId};leadDialog=true">创建线索任务</el-button>
    <el-button @click="downloadRaw">下载原始邮件</el-button>
   </div>
  </el-card>
  <el-card v-if="detail"><el-tabs v-model="tab">
   <el-tab-pane label="消息正文" name="body"><div class="whitespace-pre-wrap break-words">{{detail.message.bodyText||'邮件无纯文本正文，可查看HTML原文或下载原始邮件。'}}</div><el-collapse class="mt-3"><el-collapse-item title="HTML原文（按文本显示）"><pre class="whitespace-pre-wrap break-words">{{detail.message.bodyHtml}}</pre></el-collapse-item></el-collapse><el-divider>参与人</el-divider><el-table :data="detail.participants" border><el-table-column prop="participantRole" label="角色"/><el-table-column prop="displayName" label="姓名"/><el-table-column prop="address" label="地址"/></el-table></el-tab-pane>
   <el-tab-pane label="邮件线程" name="thread"><el-table :data="detail.thread" border><el-table-column prop="receivedAt" label="时间"/><el-table-column prop="sender" label="发件人"/><el-table-column prop="subject" label="主题"/><el-table-column label="查看"><template #default="{row}"><el-button link @click="router.push('/odm/customer-message-detail/'+row.messageId)">消息详情</el-button></template></el-table-column></el-table></el-tab-pane>
   <el-tab-pane label="附件" name="files"><OdmFilePanel biz-type="message" :biz-id="detail.message.messageId" read-only /></el-tab-pane>
   <el-tab-pane label="关联客户及业务对象" name="relations"><el-table :data="detail.relations" border><el-table-column prop="objectType" label="对象类型"/><el-table-column prop="objectId" label="对象ID"/><el-table-column label="操作"><template #default="{row}"><el-button v-hasPermi="['odm:customerMessage:link']" link type="danger" @click="unlink(row.relationId)">解除</el-button></template></el-table-column></el-table></el-tab-pane>
   <el-tab-pane label="消息沟通" name="communications"><OdmCommunicationPanel v-if="tab==='communications'" :customer-id="detail.message.customerId" :message-id="detail.message.messageId" /></el-tab-pane>
   <el-tab-pane label="AI识别及处理结果" name="ai"><el-empty v-if="!detail.analyses.length" description="暂无识别结果"/><el-card v-for="a in detail.analyses" :key="a.analysisId" class="mb-3"><el-tag>{{a.state==='CONFIRMED'?'审批结果已归档':'建议，尚未确认为业务事实'}}</el-tag><h4>原始分析</h4><p class="whitespace-pre-wrap">{{a.summary}}</p><pre class="whitespace-pre-wrap">{{a.extractedRequirements}}</pre><pre class="whitespace-pre-wrap">{{a.suggestedRelations}}</pre><template v-if="a.state==='CONFIRMED'"><h4>审批确认结果</h4><p>{{a.approvalSource}} · {{a.approvalId}} · {{a.confirmedAt}} · {{a.confirmedDingUserId||a.confirmedBy}}</p><p class="whitespace-pre-wrap">{{a.confirmedSummary}}</p><pre class="whitespace-pre-wrap">{{a.confirmedRequirements}}</pre></template></el-card><el-divider>处理历史</el-divider><el-table :data="detail.processing" border><el-table-column prop="createTime" label="时间"/><el-table-column prop="action" label="操作"/><el-table-column prop="operatorId" label="系统人员"/><el-table-column prop="dingUserId" label="钉钉员工"/><el-table-column prop="detail" label="记录"/></el-table></el-tab-pane>
  </el-tabs></el-card>
  <el-empty v-else-if="!loading" description="消息不存在或无权访问" />
  <el-dialog v-model="linkDialog" title="关联客户与业务" width="620px" append-to-body destroy-on-close><OdmMessageRelationsForm v-model="relation" :lock-customer="!!detail?.message.customerId"/><template #footer><el-button type="primary" :loading="saving" @click="saveLink">关联</el-button></template></el-dialog>
  <el-dialog v-model="leadDialog" title="创建线索任务" width="620px" append-to-body destroy-on-close><OdmMessageRelationsForm v-model="relation" :lock-customer="!!detail?.message.customerId"/><el-form label-width="110px"><el-form-item label="产品名称"><el-input v-model="productName"/></el-form-item><el-form-item label="业务类型"><el-select v-model="businessType"><el-option label="全新品开发" value="1"/><el-option label="产品升级更新" value="2"/><el-option label="翻单任务" value="3"/></el-select></el-form-item><el-form-item label="需求"><el-input v-model="requirements" type="textarea" :rows="4"/></el-form-item></el-form><template #footer><el-button type="primary" :loading="saving" @click="lead">创建</el-button></template></el-dialog>
  <UserSelect ref="userRef" :multiple="false" @confirm-call-back="assign"/>
 </div>
</template>
<script setup lang="ts" name="OdmCustomerMessageDetail">
import {getMessage,setStatus,linkMessage,unlinkMessage,createLead} from '@/api/odm/messageCenter';
import type {MessageDetail,Relation,Id} from '@/api/odm/messageCenter/types';
import OdmFilePanel from '@/views/odm/components/OdmFilePanel.vue';
import OdmMessageRelationsForm from '@/views/odm/components/OdmMessageRelationsForm.vue';
import OdmCommunicationPanel from '@/views/odm/components/OdmCommunicationPanel.vue';
import UserSelect from '@/components/UserSelect/index.vue';
const route=useRoute(),router=useRouter();const {proxy}=getCurrentInstance() as ComponentInternalInstance;
const detail=ref<MessageDetail>(),loading=ref(false),saving=ref(false),tab=ref('body'),status=ref('NEW'),linkDialog=ref(false),leadDialog=ref(false),relation=ref<Relation>({}),productName=ref(''),businessType=ref('1'),requirements=ref('');
const userRef=ref<InstanceType<typeof UserSelect>>();
const activePath=()=>String(route.path).startsWith('/odm/customer-message-detail/');
const load=async()=>{if(!activePath())return;detail.value=undefined;loading.value=true;try{const r=await getMessage(String(route.params.id));detail.value=r.data;status.value=r.data.message.status||'NEW';relation.value={customerId:r.data.message.customerId};}finally{loading.value=false;}};
watch(()=>route.params.id,()=>{if(activePath())load();});onMounted(load);
const saveStatus=async()=>{if(!detail.value)return;saving.value=true;try{await setStatus({messageId:detail.value.message.messageId,status:status.value});await load();}finally{saving.value=false;}};
const assign=async(users:Array<{userId:Id}>)=>{if(!detail.value||!users[0])return;await setStatus({messageId:detail.value.message.messageId,status:status.value,assigneeId:users[0].userId});await load();};
const saveLink=async()=>{if(!detail.value)return;saving.value=true;try{await linkMessage(detail.value.message.messageId,relation.value);linkDialog.value=false;await load();}finally{saving.value=false;}};
const unlink=async(id:Id)=>{if(!detail.value)return;await proxy?.$modal.confirm('确认解除该关联？');await unlinkMessage(detail.value.message.messageId,id);await load();};
const lead=async()=>{if(!detail.value)return;saving.value=true;try{const r=await createLead({messageId:detail.value.message.messageId,projectId:relation.value.projectId,productName:productName.value,businessType:businessType.value,requirements:requirements.value});leadDialog.value=false;await router.push('/odm/task-detail/'+r.data);}finally{saving.value=false;}};
const downloadRaw=()=>{const b64=detail.value?.message.rawContent;if(!b64)return;const bytes=Uint8Array.from(atob(b64),c=>c.charCodeAt(0));const url=URL.createObjectURL(new Blob([bytes],{type:'message/rfc822'}));const a=document.createElement('a');a.href=url;a.download='original.eml';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);};
</script>
