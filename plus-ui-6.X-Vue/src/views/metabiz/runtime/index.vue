<template>
  <MetaListPage v-if="apiCode" :api-code="apiCode" />
  <el-empty v-else description="菜单未配置 apiCode（query_param）" />
</template>
<script setup lang="ts" name="MetaBizRuntime">
import MetaListPage from '@/components/metabiz/MetaListPage.vue';
const route = useRoute();
const apiCode = computed(() => {
  const q = route.query?.apiCode;
  return typeof q === 'string' && q ? q : '';
});
</script>
