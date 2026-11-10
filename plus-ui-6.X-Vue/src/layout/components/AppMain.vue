<template>
  <section class="app-main">
    <router-view v-slot="{ Component, route: viewRoute }">
      <div class="app-view-root">
        <!-- KeepAlive 必须稳定挂载，不能再被 transition mode=out-in 整棵拆掉 -->
        <keep-alive :include="tagsViewStore.cachedViews" :max="TAGS_VIEW_MAX">
          <component
            :is="Component"
            v-if="Component && !viewRoute.meta.link && isCacheableRoute(viewRoute)"
            :key="resolveCacheKey(viewRoute)"
          />
        </keep-alive>
        <transition
          v-if="Component && !viewRoute.meta.link && !isCacheableRoute(viewRoute)"
          :enter-active-class="animate"
          mode="out-in"
        >
          <component :is="Component" :key="viewRoute.fullPath" />
        </transition>
      </div>
    </router-view>
    <iframe-toggle />
  </section>
</template>

<script setup name="AppMain" lang="ts">
import animateConfig from '@/animate';
import { useFullHeightTable } from '@/hooks/table/useFullHeightTable';
import { useSettingsStore } from '@/store/modules/settings';
import { useTagsViewStore } from '@/store/modules/tagsView';
import { isCacheableRoute, resolveCacheKey, TAGS_VIEW_MAX } from '@/utils/tagsViewCache';
import IframeToggle from './IframeToggle/index.vue';

const route = useRoute();
const tagsViewStore = useTagsViewStore();
useFullHeightTable();

// 随机动画集合
const animate = ref<string>('');
watch(
  () => useSettingsStore().animationEnable,
  (val: boolean) => {
    if (val) {
      animate.value = animateConfig.animateList[Math.floor(Math.random() * animateConfig.animateList.length)] as string;
    } else {
      animate.value = animateConfig.defaultAnimate as string;
    }
  },
  { immediate: true }
);

watchEffect(() => {
  addIframe();
});

function addIframe() {
  if (route.meta.link) {
    useTagsViewStore().addIframeView(route);
  }
}
</script>

<style lang="scss" scoped>
.app-main {
  min-height: 100vh;
  width: 100%;
  position: relative;
  overflow: hidden;
  padding: 12px;

  &:fullscreen,
  &:-webkit-full-screen,
  &:-moz-full-screen,
  &:-ms-fullscreen {
    background: var(--el-bg-color);
    overflow-y: auto;
  }
}

.app-view-root {
  width: 100%;
  min-height: inherit;
}

.app-main:not(.with-fixed-header) {
  min-height: calc(100vh - 64px);
}

.app-main.with-tags-view:not(.with-fixed-header) {
  min-height: calc(100vh - 105px);
}

.app-main.with-fixed-header {
  padding-top: 76px;
  min-height: calc(100vh - 76px);
}

.app-main.with-fixed-header.with-tags-view {
  min-height: calc(100vh - 111px);
  padding-top: 111px;
}
</style>
<style lang="scss">
// fix css style bug in open el-dialog
.el-popup-parent--hidden {
  .fixed-header {
    padding-right: 6px;
  }
}

::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background-color: var(--el-fill-color-lighter);
}

::-webkit-scrollbar-thumb {
  background-color: var(--el-text-color-placeholder);
  border-radius: 999px;
}
</style>
