<template><div class="p-2"><div class="flex items-center justify-between mb-3"><h2 class="text-lg">消息渠道账户</h2><el-button v-hasPermi="['odm:messageAccount:edit']" type="primary" plain @click="open()">新增账户</el-button></div>
 <BizDataGrid ref="gridRef" column-storage-key="odm-message-account" row-key="accountId" :columns="columns" :data="rows" :total="rows.length" :loading="loading" :show-keyword="false" @query="load">
  <template #enabled="{row}">{{row.enabled?'启用':'停用'}}</template>
  <template #actions="{row}"><el-button v-hasPermi="['odm:messageAccount:edit']" link @click="open(row)">修改</el-button><el-button v-hasPermi="['odm:messageAccount:sync']" link :loading="String(syncing)===String(row.accountId)" @click="sync(row.accountId)">同步</el-button><el-button link @click="logs(row.accountId)">同步记录</el-button></template>
 </BizDataGrid>
 <el-dialog v-model="dialog" title="邮件账户配置" width="700px" append-to-body destroy-on-close><el-form label-width="130px"><el-form-item label="名称"><el-input v-model="form.accountName" maxlength="100"/></el-form-item><el-form-item label="IMAPS主机"><el-input v-model="form.host"/></el-form-item><el-form-item label="端口"><el-input-number v-model="form.port" :min="1" :max="65535"/></el-form-item><el-form-item label="邮箱用户名"><el-input v-model="form.username"/></el-form-item><el-form-item label="凭据环境变量名"><el-input v-model="form.credentialRef" placeholder="ODM_MAIL_账户名；填写变量名，不填写密码"/></el-form-item><el-form-item label="文件夹"><el-input v-model="form.folderName"/></el-form-item><el-form-item label="消息处理人"><el-button @click="userRef?.open()">选择人员</el-button><span class="ml-2">{{ownerName||form.ownerUserId}}</span></el-form-item><el-form-item label="启用"><el-switch v-model="form.enabled"/></el-form-item></el-form><template #footer><el-button type="primary" :loading="saving" @click="save">保存</el-button></template></el-dialog>
 <el-dialog v-model="logDialog" title="同步记录" width="900px" append-to-body><el-table :data="syncLogs" border><el-table-column prop="startedAt" label="开始时间"/><el-table-column prop="syncStatus" label="状态"/><el-table-column prop="receivedCount" label="新增"/><el-table-column prop="duplicateCount" label="重复"/><el-table-column prop="failedCount" label="失败"/><el-table-column prop="errorCode" label="错误摘要"/></el-table></el-dialog>
 <UserSelect ref="userRef" :multiple="false" @confirm-call-back="picked"/>
</div></template>
<script setup lang="ts" name="OdmMessageAccount">
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type {BizGridColumn} from '@/components/BizDataGrid/types';
import UserSelect from '@/components/UserSelect/index.vue';
import {listAccounts,saveAccount,syncAccount,getSyncLog} from '@/api/odm/messageCenter';
import type {Id,MessageAccount,AccountForm,MessageSync} from '@/api/odm/messageCenter/types';
const {proxy}=getCurrentInstance() as ComponentInternalInstance;const gridRef=ref<{refresh:()=>void}>(),userRef=ref<InstanceType<typeof UserSelect>>();
const rows=ref<MessageAccount[]>([]),syncLogs=ref<MessageSync[]>([]),loading=ref(false),saving=ref(false),dialog=ref(false),logDialog=ref(false),syncing=ref<Id>(),ownerName=ref('');
const blank=():AccountForm=>({accountName:'',channel:'EMAIL',host:'',port:993,username:'',credentialRef:'',folderName:'INBOX',enabled:false});const form=ref<AccountForm>(blank());
const columns:BizGridColumn[]=[{field:'accountName',title:'账户',minWidth:170},{field:'channel',title:'渠道',width:100},{field:'username',title:'邮箱',minWidth:220},{field:'host',title:'服务器',minWidth:170},{field:'enabled',title:'状态',width:100,slot:'enabled'}];
const load=async()=>{loading.value=true;try{rows.value=(await listAccounts()).data||[];}finally{loading.value=false;}};
const open=(row?:MessageAccount)=>{form.value=row?{accountId:row.accountId,accountName:row.accountName||'',channel:row.channel||'EMAIL',host:row.host||'',port:row.port||993,username:row.username||'',credentialRef:'',folderName:row.folderName||'INBOX',ownerUserId:row.ownerUserId,enabled:row.enabled||false}:blank();ownerName.value='';dialog.value=true;};
const picked=(users:Array<{userId:Id;nickName?:string;userName?:string}>)=>{form.value.ownerUserId=users[0]?.userId;ownerName.value=users[0]?.nickName||users[0]?.userName||'';};
const save=async()=>{saving.value=true;try{await saveAccount({...form.value});dialog.value=false;await load();}finally{saving.value=false;}};
const sync=async(id:Id)=>{syncing.value=id;try{const r=await syncAccount(id);if(r.data.syncStatus==='SUCCESS')proxy?.$modal.msgSuccess('同步完成');else proxy?.$modal.msgError('同步失败：'+r.data.errorCode);await logs(id);}finally{syncing.value=undefined;}};
const logs=async(id:Id)=>{syncLogs.value=(await getSyncLog(id)).data||[];logDialog.value=true;};
</script>
