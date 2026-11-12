<template>
  <div>
    <div class="mb-2 flex items-center gap-2">
      <el-button v-hasPermi="['odm:communication:add']" type="primary" plain icon="Plus" @click="openAdd">新增沟通</el-button>
      <el-date-picker v-model="dateRange" type="datetimerange" value-format="YYYY-MM-DD HH:mm:ss" start-placeholder="开始时间" end-placeholder="结束时间" @change="gridRef?.refresh()" />
    </div>
    <BizDataGrid ref="gridRef" :column-storage-key="'odm-communication-'+(objectType||'all')+'-'+(objectId||customerId||'all')" row-key="communicationId" :columns="columns" :data="rows" :total="total" :loading="loading" @query="loadList">
      <template #actions="{row}"><el-button v-hasPermi="['odm:communication:query']" link type="primary" @click="router.push('/odm/communication-detail/'+row.communicationId)">查看</el-button></template>
    </BizDataGrid>
    <el-dialog v-model="dialog" title="新增消息沟通" width="800px" append-to-body destroy-on-close>
      <OdmMessageRelationsForm v-model="relation" :lock-customer="!!customerId" />
      <el-form label-width="110px">
        <el-form-item label="联系人"><el-select v-model="form.contactId" clearable filterable><el-option v-for="c in contacts" :key="c.contactId" :label="c.contactName" :value="c.contactId" /></el-select></el-form-item>
        <el-form-item label="沟通方式"><el-select v-model="form.communicationType"><el-option v-for="o in types" :key="o.value" v-bind="o" /></el-select></el-form-item>
        <el-form-item label="沟通方向"><el-radio-group v-model="form.direction"><el-radio value="INBOUND">收到</el-radio><el-radio value="OUTBOUND">发出记录</el-radio></el-radio-group></el-form-item>
        <el-form-item label="沟通时间" required><el-date-picker v-model="form.occurredAt" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
        <el-form-item label="主题" required><el-input v-model="form.subject" maxlength="500" /></el-form-item>
        <el-form-item label="沟通内容" required><el-input v-model="form.content" type="textarea" :rows="5" /></el-form-item>
        <el-form-item label="沟通人员"><el-button @click="pickMode='participants';userRef?.open()">选择人员</el-button><span class="ml-2">{{participantNames}}</span></el-form-item>
        <el-form-item label="下一步计划"><el-input v-model="form.nextPlan" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="计划时间"><el-date-picker v-model="form.nextAt" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
        <el-form-item label="计划责任人"><el-button @click="pickMode='next';userRef?.open()">选择人员</el-button><span class="ml-2">{{nextName}}</span></el-form-item>
        <el-form-item label="附件"><fileUpload v-if="checkPermi(['odm:file:add'])" v-model="uploadIds" :limit="5" :file-size="20" /></el-form-item>
      </el-form>
      <template #footer><el-button type="primary" :loading="saving" @click="save">保存记录</el-button><el-button @click="dialog=false">取消</el-button></template>
    </el-dialog>
    <UserSelect ref="userRef" :multiple="pickMode==='participants'" @confirm-call-back="picked" />
  </div>
</template>
<script setup lang="ts">
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type { BizGridColumn,GridQueryState } from '@/components/BizDataGrid/types';
import { useGridRequest } from '@/hooks/table/useGridQuery';
import UserSelect from '@/components/UserSelect/index.vue';
import OdmMessageRelationsForm from './OdmMessageRelationsForm.vue';
import { optionOdmCustomer } from '@/api/odm/customer';
import { listCommunications,addCommunication,listContacts } from '@/api/odm/messageCenter';
import type { Id,CustomerCommunication,CustomerContact,CommunicationForm,Relation,Query } from '@/api/odm/messageCenter/types';
import { checkPermi } from '@/utils/permission';
const props=defineProps<{customerId?:Id;objectType?:string;objectId?:Id;messageId?:Id}>();
const router=useRouter();const {proxy}=getCurrentInstance() as ComponentInternalInstance;
const gridRef=ref<{refresh:()=>void}>();const userRef=ref<InstanceType<typeof UserSelect>>();
const dateRange=ref<string[]>([]),contacts=ref<CustomerContact[]>([]),relation=ref<Relation>({});
const dialog=ref(false),saving=ref(false),uploadIds=ref(''),participantNames=ref(''),nextName=ref(''),pickMode=ref('participants');
const types=[{label:'邮件',value:'EMAIL'},{label:'钉钉',value:'DINGTALK'},{label:'电话',value:'PHONE'},{label:'会议',value:'MEETING'},{label:'其他',value:'OTHER'}];
const form=ref<CommunicationForm>({requestKey:'',communicationType:'EMAIL',direction:'INBOUND',occurredAt:'',subject:'',content:''});
const customerOptions=ref<{label:string;value:Id}[]>([]),contactOptions=ref<{label:string;value:Id}[]>([]);
const columns=computed<BizGridColumn[]>(()=>[{field:'occurredAt',title:'沟通时间',minWidth:170},{field:'communicationCode',title:'编号',minWidth:180},{field:'communicationType',title:'方式',width:110,filterable:true,filterType:'enum',multiple:false,options:types},{field:'direction',title:'方向',width:110},{field:'subject',title:'主题',minWidth:240},{field:'customerName',filterField:'customerId',title:'客户',width:150,filterable:!props.customerId,filterType:'enum',multiple:false,options:customerOptions.value},{field:'contactName',filterField:'contactId',title:'联系人',width:150,filterable:true,filterType:'enum',multiple:false,options:contactOptions.value},{field:'nextPlan',title:'下一步',minWidth:180}]);
const {rows,total,loading,load}=useGridRequest<CustomerCommunication>(async state=>{
 if(!checkPermi(['odm:communication:list']))return {rows:[],total:0};
 const q:Query={pageNum:state.pageNum,pageSize:state.pageSize,keyword:state.keyword,customerId:props.customerId,objectType:props.objectType,objectId:props.objectId,messageId:props.messageId,startTime:dateRange.value?.[0],endTime:dateRange.value?.[1]};
 for(const f of state.filters){if(f.field==='communicationType'&&f.operator==='eq')q.channel=String(f.value);if(['customerId','contactId'].includes(f.field)&&f.operator==='eq')Object.assign(q,{[f.field]:f.value});}
 if(q.customerId&&checkPermi(['odm:contact:list']))contactOptions.value=((await listContacts(q.customerId)).data||[]).map(c=>({label:c.contactName||String(c.contactId),value:c.contactId}));else contactOptions.value=[];
 const r=await listCommunications(q);return {rows:r.data?.rows||[],total:r.data?.total||0};
});
const loadList=(s:GridQueryState)=>load(s);
onMounted(async()=>{if(checkPermi(['odm:customer:list']))customerOptions.value=((await optionOdmCustomer()).data||[]).map(c=>({label:c.customerName,value:c.customerId}));});
watch(()=>[props.customerId,props.objectType,props.objectId,props.messageId],()=>gridRef.value?.refresh());
watch(()=>relation.value.customerId,async id=>{form.value.contactId=undefined;contacts.value=[];if(id&&checkPermi(['odm:contact:list']))contacts.value=(await listContacts(id)).data||[];});
const openAdd=()=>{
 relation.value={customerId:props.customerId,...(props.objectType==='project'?{projectId:props.objectId}:{}),...(props.objectType==='task'?{leadTaskId:props.objectId}:{})};
 form.value={requestKey:crypto.randomUUID(),customerId:props.customerId,communicationType:'EMAIL',direction:'INBOUND',occurredAt:'',subject:'',content:''};
 uploadIds.value='';participantNames.value='';nextName.value='';dialog.value=true;
};
const picked=(users:Array<{userId:Id;nickName?:string;userName?:string}>)=>{if(pickMode.value==='next'){form.value.nextOwnerId=users[0]?.userId;nextName.value=users[0]?.nickName||users[0]?.userName||'';}else{form.value.participantUserIds=users.map(x=>x.userId).join(',');participantNames.value=users.map(x=>x.nickName||x.userName).join('、');}};
const save=async()=>{
 if(!relation.value.customerId||!form.value.subject.trim()||!form.value.content.trim()||!form.value.occurredAt){proxy?.$modal.msgError('请填写客户、时间、主题及内容');return;}
 saving.value=true;
 try{await addCommunication({...form.value,customerId:relation.value.customerId,relatedObjects:[{...relation.value}],messageIds:props.messageId?[props.messageId]:[],attachments:uploadIds.value.split(',').filter(Boolean)});dialog.value=false;proxy?.$modal.msgSuccess('沟通已记录');gridRef.value?.refresh();}finally{saving.value=false;}
};
</script>
