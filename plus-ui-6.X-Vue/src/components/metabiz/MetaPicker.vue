<template>
  <div class="meta-picker">
    <el-input v-model="display" readonly :placeholder="placeholder || '请选择'" :disabled="disabled" @click="!disabled && open()">
      <template #append>
        <el-button icon="Search" @click="open" />
        <el-button icon="Close" @click="clear" />
      </template>
    </el-input>
    <el-dialog v-model="visible" :title="title || '选择'" width="780px" append-to-body destroy-on-close>
      <el-form :inline="true" class="mb-2">
        <el-form-item v-for="f in searchFields" :key="f.fieldCode" :label="f.fieldLabel">
          <el-input v-model="search[f.fieldCode]" clearable @keyup.enter="load" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="load">搜索</el-button>
        </el-form-item>
      </el-form>
      <el-table :data="rows" border highlight-current-row @row-dblclick="pick" @current-change="(r:any)=>current=r">
        <el-table-column v-for="f in listFields" :key="f.fieldCode" :prop="f.fieldCode" :label="f.fieldLabel" min-width="120" show-overflow-tooltip />
      </el-table>
      <pagination v-show="total>0" v-model:page="pageNum" v-model:limit="pageSize" :total="total" @pagination="load" />
      <template #footer>
        <el-button type="primary" @click="confirm">确定</el-button>
        <el-button @click="visible=false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { getMetaRow, queryMeta } from '@/api/metabiz';
import { getMetaCached } from '@/api/metabiz/metaCache';
import type { MetaDef, MetaField } from '@/api/metabiz/types';
const props = defineProps<{
  modelValue?: string | number | null;
  apiCode: string;
  labelField?: string;
  placeholder?: string;
  title?: string;
  disabled?: boolean;
}>();
const emit = defineEmits<{ (e: 'update:modelValue', v: any): void; (e: 'change', row: any): void }>();
const visible = ref(false);
const display = ref('');
const rows = ref<any[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const search = reactive<Record<string, any>>({});
const current = ref<any>();
const meta = ref<MetaDef>();
const searchFields = computed(() => (meta.value?.fields || []).filter((f) => f.searchable).slice(0, 3));
const listFields = computed(() => (meta.value?.fields || []).filter((f) => f.listShow).slice(0, 5));
const labelKey = computed(() => props.labelField || meta.value?.fields?.find((f) => f.listShow && f.fieldCode !== meta.value?.pkField)?.fieldCode || 'name');

const open = async () => {
  if (!meta.value) {
    meta.value = await getMetaCached(props.apiCode);
  }
  visible.value = true;
  await load();
};
const load = async () => {
  const filters = Object.entries(search)
    .filter(([, v]) => v !== undefined && v !== null && String(v) !== '')
    .map(([field, value]) => ({ field, op: 'like', value }));
  const res = await queryMeta(props.apiCode, { filters, pageNum: pageNum.value, pageSize: pageSize.value }); // repeatSubmit already off
  rows.value = res.data.rows || [];
  total.value = res.data.total || 0;
};
const pick = (row: any) => { current.value = row; confirm(); };
const confirm = () => {
  if (!current.value || !meta.value) return;
  const id = current.value[meta.value.pkField];
  emit('update:modelValue', id);
  display.value = String(current.value[labelKey.value] ?? id);
  emit('change', current.value);
  visible.value = false;
};
const clear = () => { emit('update:modelValue', undefined); display.value = ''; };
const syncDisplay = async () => {
  if (props.modelValue == null || props.modelValue === '') { display.value = ''; return; }
  try {
    const res = await getMetaRow(props.apiCode, props.modelValue);
    display.value = String(res.data?.[labelKey.value] ?? props.modelValue);
  } catch {
    display.value = String(props.modelValue);
  }
};
watch(() => props.modelValue, syncDisplay, { immediate: true });
watch(() => props.apiCode, async () => { meta.value = undefined; await syncDisplay(); });
</script>
