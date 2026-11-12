<template>
  <div>
    <div class="mb-2 flex items-center gap-2">
      <fileUpload v-if="!readOnly" v-hasPermi="['odm:file:add']" v-model="uploadIds" :limit="5" :file-size="20" @update:model-value="onUploaded" />
      <el-button size="small" icon="Refresh" @click="load">刷新</el-button>
    </div>
    <el-table border :data="rows" v-loading="loading" size="small">
      <el-table-column label="文件名" min-width="220" show-overflow-tooltip>
        <template #default="{ row }"><a v-if="row.url && /^https?:/.test(row.url)" :href="row.url" target="_blank" rel="noopener noreferrer">{{ row.fileNameSnapshot || row.ossId }}</a><span v-else>{{ row.fileNameSnapshot || row.ossId }}</span></template>
      </el-table-column>
      <el-table-column label="OSS ID" prop="ossId" width="160" />
      <el-table-column label="操作" width="100" align="center">
        <template #default="{ row }">
          <el-button v-if="!readOnly" v-hasPermi="['odm:file:remove']" link type="danger" @click="removeOne(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>
<script setup lang="ts">
import { addOdmFile, delOdmFile, listOdmFile, type OdmBizFileVO } from '@/api/odm/file';
const props = defineProps<{ bizType: string; bizId: string | number; readOnly?: boolean }>();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const loading = ref(false);
const rows = ref<OdmBizFileVO[]>([]);
const uploadIds = ref('');
const known = ref<Set<string>>(new Set());

const load = async () => {
  if (!props.bizId) return;
  loading.value = true;
  try {
    rows.value = (await listOdmFile(props.bizType, props.bizId)).data || [];
    known.value = new Set(rows.value.map(r => String(r.ossId)));
  } finally { loading.value = false; }
};
const onUploaded = async (val: string) => {
  const ids = String(val || '').split(',').map(s => s.trim()).filter(Boolean);
  for (const id of ids) {
    if (known.value.has(id)) continue;
    await addOdmFile({ bizType: props.bizType, bizId: props.bizId, ossId: id });
    known.value.add(id);
  }
  uploadIds.value = '';
  await load();
  proxy?.$modal.msgSuccess('附件已关联');
};
const removeOne = async (row: OdmBizFileVO) => {
  await proxy?.$modal.confirm('确认删除附件关联？');
  await delOdmFile(row.fileId!);
  proxy?.$modal.msgSuccess('已删除');
  await load();
};
watch(() => [props.bizType, props.bizId], () => load(), { immediate: true });
</script>

