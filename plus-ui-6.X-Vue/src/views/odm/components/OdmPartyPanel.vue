<template>
  <div>
    <el-alert v-if="bizType === 'follow'" type="info" :closable="false" class="mb-2" title="下表为干系关系，添加人员不会改派流程。当前主责以跟进详情显示的流程所属人为准。" />
    <div class="mb-2 flex items-center gap-2">
      <el-button v-hasPermi="['odm:party:edit']" type="primary" size="small" @click="openCollab">编辑协同人</el-button>
      <el-button v-hasPermi="['odm:party:add']" size="small" @click="openAdd">添加干系人</el-button>
      <el-button size="small" icon="Refresh" @click="load">刷新</el-button>
    </div>
    <el-table border :data="rows" v-loading="loading" size="small">
      <el-table-column label="角色" width="120" align="center">
        <template #default="{ row }">{{ roleLabel(row.roleType) }}</template>
      </el-table-column>
      <el-table-column label="用户" min-width="160">
        <template #default="{ row }">{{ row.userName || row.userId }}</template>
      </el-table-column>
      <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip />
      <el-table-column label="操作" width="90" align="center">
        <template #default="{ row }">
          <el-button v-if="row.roleType==='collaborator'" v-hasPermi="['odm:party:remove']" link type="danger" @click="removeOne(row)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="addVisible" title="添加干系人" width="480px" append-to-body destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="角色">
          <el-select v-model="addForm.roleType" style="width:100%">
            <el-option v-for="o in roleOptions" :key="o.v" :label="o.l" :value="o.v" />
          </el-select>
        </el-form-item>
        <el-form-item label="用户">
          <el-button type="primary" @click="openUser(false)">选择用户</el-button>
          <span class="ml-2">{{ addForm.userName || (addForm.userId ? 'ID:'+addForm.userId : '未选') }}</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitAdd">确定</el-button>
        <el-button @click="addVisible=false">取消</el-button>
      </template>
    </el-dialog>

    <UserSelect ref="userSelectRef" :multiple="userMultiple" @confirm-call-back="onUserPicked" />
  </div>
</template>
<script setup lang="ts">
import UserSelect from '@/components/UserSelect/index.vue';
import { addOdmParty, delOdmParty, listOdmParty, replaceOdmCollaborators, type OdmBizPartyVO } from '@/api/odm/party';
const props = defineProps<{ bizType: string; bizId: string | number }>();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const roleOptions = [
  { v: 'initiator', l: '发起人' }, { v: 'owner', l: '主责' }, { v: 'executor', l: '执行' },
  { v: 'collaborator', l: '协同' }, { v: 'acceptor', l: '验收' }
];
const roleLabel = (v?: string) => roleOptions.find(o => o.v === v)?.l || v || '-';
const loading = ref(false);
const rows = ref<OdmBizPartyVO[]>([]);
const addVisible = ref(false);
const addForm = reactive<{ roleType: string; userId?: string | number; userName?: string }>({ roleType: 'collaborator' });
const userSelectRef = ref<InstanceType<typeof UserSelect>>();
const userMultiple = ref(false);
const pickingMode = ref<'add' | 'collab'>('add');

const load = async () => {
  if (!props.bizId) return;
  loading.value = true;
  try { rows.value = (await listOdmParty(props.bizType, props.bizId)).data || []; }
  finally { loading.value = false; }
};
const openAdd = () => { addForm.roleType = 'collaborator'; addForm.userId = undefined; addForm.userName = undefined; addVisible.value = true; };
const openCollab = () => { pickingMode.value = 'collab'; userMultiple.value = true; userSelectRef.value?.open(); };
const openUser = (multi: boolean) => { pickingMode.value = 'add'; userMultiple.value = multi; userSelectRef.value?.open(); };
const onUserPicked = async (list: any[]) => {
  const users = list || [];
  if (pickingMode.value === 'collab') {
    const ids = users.map(u => u.userId);
    await replaceOdmCollaborators(props.bizType, props.bizId, ids);
    proxy?.$modal.msgSuccess('协同人已更新');
    await load();
    return;
  }
  if (users[0]) { addForm.userId = users[0].userId; addForm.userName = users[0].nickName || users[0].userName; }
};
const submitAdd = async () => {
  if (!addForm.userId) { proxy?.$modal.msgError('请选择用户'); return; }
  await addOdmParty({ bizType: props.bizType, bizId: props.bizId, roleType: addForm.roleType, userId: addForm.userId });
  proxy?.$modal.msgSuccess('已添加');
  addVisible.value = false;
  await load();
};
const removeOne = async (row: OdmBizPartyVO) => {
  await proxy?.$modal.confirm('确认移除该协同人？');
  await delOdmParty(row.partyId!);
  proxy?.$modal.msgSuccess('已移除');
  await load();
};
watch(() => [props.bizType, props.bizId], () => load(), { immediate: true });
</script>
