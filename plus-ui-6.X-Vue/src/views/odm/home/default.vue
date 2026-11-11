<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="odm-home-head">
          <div>
            <h2>我的待办</h2>
            <p>只显示当前账号可以办理的流程任务。流程尚未发布时这里是空的。</p>
          </div>
          <el-button icon="Refresh" @click="loadList">刷新</el-button>
        </div>
      </template>
      <el-table v-loading="loading" border :data="taskList">
        <el-table-column label="业务编码" prop="businessCode" min-width="140" show-overflow-tooltip />
        <el-table-column label="业务标题" prop="businessTitle" min-width="180" show-overflow-tooltip />
        <el-table-column label="流程" prop="flowName" min-width="140" show-overflow-tooltip />
        <el-table-column label="当前节点" prop="nodeName" width="120" />
        <el-table-column label="状态" prop="flowStatus" width="110" align="center">
          <template #default="scope">
            <dict-tag :options="wf_business_status" :value="scope.row.flowStatus" />
          </template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" width="170" />
        <el-table-column label="操作" width="100" align="center">
          <template #default="scope">
            <el-button link type="primary" @click="openTask(scope.row)">办理</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无待办。流程未发布，或当前账号没有可办理任务。" />
        </template>
      </el-table>
      <pagination
        v-show="total > 0"
        v-model:page="query.pageNum"
        v-model:limit="query.pageSize"
        :total="total"
        @pagination="loadList"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts" name="OdmHomeDefault">
import { pageByTaskWait } from '@/api/workflow/task';
import type { FlowTaskVO, TaskQuery } from '@/api/workflow/task/types';
import workflowCommon from '@/api/workflow/workflowCommon';
import type { RouterJumpVo } from '@/api/workflow/workflowCommon/types';
import { useDict } from '@/utils/dict';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { wf_business_status } = toRefs<any>(useDict('wf_business_status'));
const loading = ref(false);
const taskList = ref<FlowTaskVO[]>([]);
const total = ref(0);
const query = ref<TaskQuery>({ pageNum: 1, pageSize: 10 });

const loadList = async () => {
  loading.value = true;
  try {
    const resp = await pageByTaskWait(query.value);
    taskList.value = resp.data?.rows || [];
    total.value = resp.data?.total || 0;
  } finally {
    loading.value = false;
  }
};

const openTask = (row: FlowTaskVO) => {
  if (!row.formPath) {
    proxy?.$modal.msgWarning('该待办没有表单路径');
    return;
  }
  const routerJumpVo: RouterJumpVo = {
    businessId: String(row.businessId ?? ''),
    instanceId: row.instanceId,
    taskId: row.id,
    type: 'approval',
    formCustom: row.formCustom,
    formPath: row.formPath
  };
  workflowCommon.routerJump(routerJumpVo);
};

onMounted(loadList);
</script>

<style scoped>
.odm-home-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.odm-home-head h2 {
  margin: 0;
  font-size: 18px;
}

.odm-home-head p {
  margin: 4px 0 0;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
</style>
