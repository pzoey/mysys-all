<template>
  <el-image
    v-if="url"
    :src="url"
    :preview-src-list="[url]"
    fit="cover"
    class="w-10 h-10 rounded"
    preview-teleported
  />
  <span v-else>-</span>
</template>
<script setup lang="ts">
import { listByIds } from '@/api/system/oss';
const props = defineProps<{ ossId: string | number }>();
const url = ref('');
watch(
  () => props.ossId,
  async (id) => {
    if (!id) {
      url.value = '';
      return;
    }
    try {
      const res = await listByIds(id);
      url.value = res.data?.[0]?.url || '';
    } catch {
      url.value = '';
    }
  },
  { immediate: true }
);
</script>
