<template>
  <MetaListPage v-if="apiCode" :api-code="apiCode" />
  <div v-else class="p-2"><el-empty description="菜单未配置 apiCode（query_param）" /></div>
</template>
<script setup lang="ts" name="MetaBizRuntime">
import MetaListPage from '@/components/metabiz/MetaListPage.vue';

/**
 * keep-alive 下不可在 deactivate 期间跟着全局 route.query 变：
 * 切标签时路由先切走，本页尚未 inactivated 就会把 apiCode 冲成别的/空，
 * 进而 v-if 拆掉 MetaListPage，缓存里只剩空白。
 * 做法：仅在 mount / activated 时从当前 route 快照 apiCode；空值不覆盖已有快照。
 */
const route = useRoute();
const apiCode = ref('');

const readApiCode = () => {
  const q = route.query?.apiCode;
  if (typeof q === 'string') return q.trim();
  if (Array.isArray(q) && typeof q[0] === 'string') return q[0].trim();
  return '';
};

const syncApiCode = () => {
  const next = readApiCode();
  if (next) {
    apiCode.value = next;
    return;
  }
  // 切页瞬间 query 可能为空：保留原快照，避免把已渲染列表拆掉
};

onMounted(syncApiCode);
onActivated(syncApiCode);
</script>
