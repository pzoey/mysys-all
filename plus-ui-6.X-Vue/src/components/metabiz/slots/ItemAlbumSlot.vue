<template>
  <div class="item-album-slot">
    <image-upload v-model="inner" :limit="limit" :disabled="disabled" />
    <div v-if="previewUrls.length" class="mt-2 flex flex-wrap gap-2">
      <el-image
        v-for="(u, i) in previewUrls"
        :key="i"
        :src="u"
        :preview-src-list="previewUrls"
        :initial-index="i"
        fit="cover"
        class="w-16 h-16 rounded border"
        preview-teleported
      />
    </div>
    <div class="text-xs text-gray-400 mt-1">支持上传与点击预览；首图将作为主图。</div>
  </div>
</template>
<script setup lang="ts">
import { listByIds } from '@/api/system/oss';

const props = defineProps<{
  modelValue?: string | number[] | string[];
  limit?: number;
  disabled?: boolean;
}>();
const emit = defineEmits<{ (e: 'update:modelValue', v: string): void }>();
const limit = computed(() => props.limit ?? 8);
const previewUrls = ref<string[]>([]);

const inner = computed({
  get: () => {
    const v = props.modelValue;
    if (Array.isArray(v)) return v.join(',');
    return v == null ? '' : String(v);
  },
  set: (val: string) => emit('update:modelValue', val)
});

const refreshPreview = async () => {
  const raw = inner.value;
  if (!raw) {
    previewUrls.value = [];
    return;
  }
  try {
    const res = await listByIds(raw);
    previewUrls.value = (res.data || []).map((o: any) => o.url).filter(Boolean);
  } catch {
    previewUrls.value = [];
  }
};

watch(inner, refreshPreview, { immediate: true });
</script>
