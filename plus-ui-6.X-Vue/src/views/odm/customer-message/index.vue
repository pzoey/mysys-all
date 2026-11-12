<template>
  <div class="p-2">
    <div class="odm-grid-page__head"><h2 class="odm-grid-page__title">客户消息</h2><el-date-picker v-model="dateRange" type="datetimerange" value-format="YYYY-MM-DD HH:mm:ss" start-placeholder="接收开始" end-placeholder="接收结束" @change="gridRef?.refresh()" /><el-button icon="Refresh" @click="gridRef?.refresh()">刷新</el-button></div>
    <BizDataGrid ref="gridRef" column-storage-key="odm-customer-message" row-key="messageId" :columns="columns" :data="dataList" :loading="loading" :total="total" @query="loadList">
      <template #actions="{row}"><el-button v-hasPermi="['odm:customerMessage:query']" link type="primary" @click="open(row.messageId)">查看</el-button></template>
    </BizDataGrid>
  </div>
</template>
<script setup lang="ts" name="OdmCustomerMessage">
import BizDataGrid from '@/components/BizDataGrid/index.vue';
import type { BizGridColumn,GridQueryState } from '@/components/BizDataGrid/types';
import { useGridRequest } from '@/hooks/table/useGridQuery';
import { listMessages } from '@/api/odm/messageCenter';
import { optionOdmCustomer } from '@/api/odm/customer';
import type { CustomerMessage,Query,Id } from '@/api/odm/messageCenter/types';
import { checkPermi } from '@/utils/permission';
const router=useRouter();
const gridRef=ref<{refresh:()=>void}>();
const dateRange=ref<string[]>([]);
const customers=ref<{label:string;value:Id}[]>([]);
const columns=computed<BizGridColumn[]>(()=>[
 {field:'receivedAt',title:'接收时间',minWidth:170},
 {field:'channel',title:'渠道',width:110,filterable:true,filterType:'enum',multiple:false,options:[{label:'邮件',value:'EMAIL'},{label:'钉钉',value:'DINGTALK'},{label:'官网表单',value:'FORM'}]},
 {field:'sender',title:'发件人',minWidth:170},
 {field:'customerName',filterField:'customerId',title:'客户',minWidth:150,filterable:true,filterType:'enum',multiple:false,options:customers.value},
 {field:'subject',title:'主题',minWidth:260},
 {field:'status',title:'状态',width:130,filterable:true,filterType:'enum',multiple:false,options:[{label:'待处理',value:'NEW'},{label:'处理中',value:'PROCESSING'},{label:'已处理',value:'DONE'},{label:'忽略',value:'IGNORED'}]},
 {field:'projectNames',title:'关联项目',minWidth:150},
 {field:'leadTaskNames',title:'关联线索任务',minWidth:160},
 {field:'assigneeName',title:'处理人',width:150}
]);
const toQuery=(s:GridQueryState):Query=>{
 const q:Query={pageNum:s.pageNum,pageSize:s.pageSize,keyword:s.keyword,startTime:dateRange.value?.[0],endTime:dateRange.value?.[1]};
 for(const f of s.filters){if(['customerId','channel','status'].includes(f.field)&&f.operator==='eq')Object.assign(q,{[f.field]:f.value});}
 return q;
};
const {rows:dataList,total,loading,load}=useGridRequest<CustomerMessage>(async s=>{const r=await listMessages(toQuery(s));return {rows:r.data?.rows||[],total:r.data?.total||0};});
const loadList=(s:GridQueryState)=>load(s);
const open=(id:Id)=>router.push('/odm/customer-message-detail/'+id);
onMounted(async()=>{if(checkPermi(['odm:customer:list']))customers.value=((await optionOdmCustomer()).data||[]).map(c=>({label:c.customerName,value:c.customerId}));});
</script>
<style scoped>.odm-grid-page__head{display:flex;justify-content:space-between;align-items:center;margin-bottom:12px}.odm-grid-page__title{font-size:18px;font-weight:600;margin:0}</style>
