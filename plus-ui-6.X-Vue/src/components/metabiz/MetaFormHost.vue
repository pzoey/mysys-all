<template>
  <el-dialog
    v-model="visible"
    :title="title"
    width="760px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
    @closed="emit('closed')"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <MetaFormLayout :meta="meta" :form="form" :pk-value="form[meta.pkField]" />
    </el-form>
    <template #footer>
      <el-button type="primary" @click="submit">确 定</el-button>
      <el-button @click="visible = false">取 消</el-button>
    </template>
  </el-dialog>
</template>
<script setup lang="ts">
import type { MetaDef } from '@/api/metabiz/types';
import { createMetaRow, getMetaRow, updateMetaRow } from '@/api/metabiz';
import MetaFormLayout from './MetaFormLayout.vue';

const props = defineProps<{ meta: MetaDef; title?: string }>();
const emit = defineEmits<{ (e: 'success'): void; (e: 'closed'): void }>();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const visible = ref(false);
const formRef = ref<ElFormInstance>();
const form = ref<Record<string, any>>({});

const formFields = computed(() => (props.meta.fields || []).filter((f) => f.formShow));
const rules = computed(() => {
  const r: Record<string, any> = {};
  for (const f of formFields.value) {
    if (f.required && !f.readonly) {
      r[f.fieldCode] = [{ required: true, message: f.fieldLabel + '不能为空', trigger: 'blur' }];
    }
  }
  return r;
});

const openCreate = () => {
  const init: Record<string, any> = {};
  for (const f of formFields.value) if (f.defaultValue != null) init[f.fieldCode] = f.defaultValue;
  form.value = init;
  visible.value = true;
};

const openEdit = async (id: string | number) => {
  const res = await getMetaRow(props.meta.apiCode, id);
  form.value = { ...(res.data || {}) };
  if (Array.isArray(form.value.imageOssIds)) form.value.imageOssIds = form.value.imageOssIds.join(',');
  visible.value = true;
};

const submit = () => {
  formRef.value?.validate(async (ok: boolean) => {
    if (!ok) return;
    const payload = { ...form.value };
    if (typeof payload.imageOssIds === 'string') {
      payload.imageOssIds = payload.imageOssIds
        .split(',')
        .map((s: string) => s.trim())
        .filter(Boolean);
    }
    // 只读字段不提交（后端也会裁剪）
    for (const f of props.meta.fields || []) {
      if (f.readonly && f.fieldCode !== props.meta.pkField) delete payload[f.fieldCode];
    }
    const pk = props.meta.pkField;
    if (payload[pk]) await updateMetaRow(props.meta.apiCode, payload);
    else await createMetaRow(props.meta.apiCode, payload);
    proxy?.$modal.msgSuccess('操作成功');
    visible.value = false;
    emit('success');
  });
};

defineExpose({ openCreate, openEdit });
</script>
