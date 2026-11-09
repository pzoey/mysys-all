<template>
  <el-dialog v-model="visible" :title="title" width="780px" append-to-body destroy-on-close @closed="emit('closed')">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-row :gutter="12">
        <el-col v-for="f in formFields" :key="f.fieldCode" :span="spanOf(f)">
          <el-form-item :label="f.fieldLabel" :prop="f.fieldCode">
            <component :is="slotOf(f)" v-if="slotOf(f)" v-model="form[f.fieldCode]" />
            <MetaPicker v-else-if="f.widget === 'metaPicker'" v-model="form[f.fieldCode]" :api-code="f.refApiCode!" :label-field="f.refLabelField" />
            <el-input v-else-if="f.widget === 'textarea'" v-model="form[f.fieldCode]" type="textarea" :rows="2" />
            <el-input v-else-if="f.widget === 'number'" v-model="form[f.fieldCode]" />
            <el-radio-group v-else-if="f.widget === 'radio'" v-model="form[f.fieldCode]">
              <el-radio v-for="o in optionsOf(f)" :key="o.v" :value="o.v">{{ o.l }}</el-radio>
            </el-radio-group>
            <el-date-picker v-else-if="f.widget === 'date'" v-model="form[f.fieldCode]" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            <el-input v-else v-model="form[f.fieldCode]" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <template #footer>
      <el-button type="primary" @click="submit">确定</el-button>
      <el-button @click="visible=false">取消</el-button>
    </template>
  </el-dialog>
</template>
<script setup lang="ts">
import type { MetaDef, MetaField } from '@/api/metabiz/types';
import { createMetaRow, getMetaRow, updateMetaRow } from '@/api/metabiz';
import MetaPicker from './MetaPicker.vue';
import { resolveMetaSlot } from './slotRegistry';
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
    if (f.required) r[f.fieldCode] = [{ required: true, message: f.fieldLabel + '不能为空', trigger: 'blur' }];
  }
  return r;
});
const spanOf = (f: MetaField) => (f.widget === 'textarea' || (f.widget || '').startsWith('slot:') ? 24 : 12);
const slotOf = (f: MetaField) => resolveMetaSlot(f.widget);
const optionsOf = (f: MetaField) => {
  try {
    const ext = f.extJson ? JSON.parse(f.extJson) : {};
    return ext.options || [{ l: '正常', v: '0' }, { l: '停用', v: '1' }];
  } catch { return [{ l: '正常', v: '0' }, { l: '停用', v: '1' }]; }
};
const openCreate = () => {
  const init: Record<string, any> = {};
  for (const f of formFields.value) if (f.defaultValue != null) init[f.fieldCode] = f.defaultValue;
  form.value = init;
  visible.value = true;
};
const openEdit = async (id: string | number) => {
  const res = await getMetaRow(props.meta.apiCode, id);
  form.value = { ...(res.data || {}) };
  // album: array -> comma string for ImageUpload
  if (Array.isArray(form.value.imageOssIds)) form.value.imageOssIds = form.value.imageOssIds.join(',');
  visible.value = true;
};
const submit = () => {
  formRef.value?.validate(async (ok: boolean) => {
    if (!ok) return;
    const payload = { ...form.value };
    if (typeof payload.imageOssIds === 'string') {
      payload.imageOssIds = payload.imageOssIds.split(',').map((s: string) => s.trim()).filter(Boolean);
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
