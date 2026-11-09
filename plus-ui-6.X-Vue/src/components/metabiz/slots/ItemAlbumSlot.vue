<template>
  <image-upload v-model="inner" :limit="limit" />
</template>
<script setup lang="ts">
/**
 * 品号相册 slot：只关心 v-model（ossId 逗号串/数组），不感知 apiCode。
 */
const props = defineProps<{ modelValue?: string | number[] | string[]; limit?: number }>();
const emit = defineEmits<{ (e: 'update:modelValue', v: string): void }>();
const limit = computed(() => props.limit ?? 8);
const inner = computed({
  get: () => {
    const v = props.modelValue;
    if (Array.isArray(v)) return v.join(',');
    return v == null ? '' : String(v);
  },
  set: (val: string) => emit('update:modelValue', val)
});
</script>
