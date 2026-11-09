<template>
  <MetaListPage v-if="apiCode" :key="apiCode" :api-code="apiCode" />
  <el-empty v-else description="菜单未配置 apiCode（query_param）" />
</template>
<script setup lang="ts" name="MetaBizRuntime">
import MetaListPage from '@/components/metabiz/MetaListPage.vue';

const route = useRoute();

/** 菜单 query_param 可能短暂抖动；统一成稳定字符串，避免 watch 连打 */
const apiCode = computed(() => {
  const q = route.query?.apiCode;
  if (typeof q === 'string') return q.trim();
  if (Array.isArray(q) && typeof q[0] === 'string') return q[0].trim();
  return '';
});
</script>
