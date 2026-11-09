<template>
  <component :is="slotComp" v-if="slotComp" v-model="model" :disabled="readonly" />
  <MetaPicker
    v-else-if="field.widget === 'metaPicker'"
    v-model="model"
    :api-code="field.refApiCode!"
    :label-field="field.refLabelField"
    :disabled="readonly"
  />
  <el-input v-else-if="field.widget === 'textarea'" v-model="model" type="textarea" :rows="2" :disabled="readonly" />
  <el-input v-else-if="field.widget === 'number'" v-model="model" :disabled="readonly" />
  <el-radio-group v-else-if="field.widget === 'radio'" v-model="model" :disabled="readonly">
    <el-radio v-for="o in options" :key="o.v" :value="o.v">{{ o.l }}</el-radio>
  </el-radio-group>
  <el-date-picker
    v-else-if="field.widget === 'date'"
    v-model="model"
    type="date"
    value-format="YYYY-MM-DD"
    style="width: 100%"
    :disabled="readonly"
  />
  <el-input v-else v-model="model" :disabled="readonly" />
</template>
<script setup lang="ts">
import type { MetaField } from '@/api/metabiz/types';
import MetaPicker from './MetaPicker.vue';
import { resolveMetaSlot } from './slotRegistry';

const props = defineProps<{ field: MetaField; modelValue: any; readonly?: boolean }>();
const emit = defineEmits<{ (e: 'update:modelValue', v: any): void }>();
const model = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
});
const readonly = computed(() => !!props.readonly || !!props.field.readonly);
const slotComp = computed(() => resolveMetaSlot(props.field.widget));
const options = computed(() => {
  try {
    const ext = props.field.extJson ? JSON.parse(props.field.extJson) : {};
    return ext.options || [
      { l: '正常', v: '0' },
      { l: '停用', v: '1' }
    ];
  } catch {
    return [
      { l: '正常', v: '0' },
      { l: '停用', v: '1' }
    ];
  }
});
</script>
