<template>
  <div class="meta-layout-designer" :class="{ 'is-disabled': disabled }">
    <!-- list 列布局 -->
    <div v-if="isListMode">
      <el-alert class="mb-3" type="info" :closable="false" title="列表布局：点选字段组成表格列；上下调整顺序。" />
      <el-row :gutter="12">
        <el-col :span="8">
          <el-card shadow="hover">
            <template #header>可用字段</template>
            <div v-for="f in unusedListFields" :key="f.fieldCode" class="palette-item">
              <span>{{ f.fieldLabel || f.fieldCode }}</span>
              <el-tag size="small" type="info">{{ f.fieldCode }}</el-tag>
              <el-button link type="primary" :disabled="disabled" @click="addListColumn(f.fieldCode)">添加</el-button>
            </div>
            <el-empty v-if="!unusedListFields.length" description="字段均已加入列" :image-size="48" />
          </el-card>
        </el-col>
        <el-col :span="16">
          <el-card shadow="hover">
            <template #header>已选列</template>
            <div v-for="(code, index) in layout.columns || []" :key="code + '-' + index" class="palette-item">
              <span>{{ labelOf(code) }}</span>
              <el-tag size="small">{{ code }}</el-tag>
              <el-button link :disabled="disabled || index === 0" @click="moveListColumn(index, -1)">上移</el-button>
              <el-button link :disabled="disabled || index === (layout.columns || []).length - 1" @click="moveListColumn(index, 1)">下移</el-button>
              <el-button link type="danger" :disabled="disabled" @click="removeListColumn(index)">移除</el-button>
            </div>
            <el-empty v-if="!(layout.columns || []).length" description="点击左侧字段添加列" />
          </el-card>
        </el-col>
      </el-row>
    </div>
    <el-row v-else :gutter="12">
      <el-col :span="6">
        <el-card shadow="hover" class="palette-card">
          <template #header>字段库</template>
          <draggable
            :list="paletteFields"
            :group="{ name: 'fields', pull: 'clone', put: false }"
            :sort="false"
            :clone="cloneField"
            item-key="fieldCode"
            :disabled="disabled"
            class="palette-list"
          >
            <template #item="{ element }">
              <div class="palette-item" :class="{ used: usedFieldCodes.has(element.fieldCode) }">
                <el-icon><Rank /></el-icon>
                <span>{{ element.fieldLabel || element.fieldCode }}</span>
                <el-tag size="small" type="info">{{ element.fieldCode }}</el-tag>
              </div>
            </template>
          </draggable>
          <el-divider content-position="left">关联列表</el-divider>
          <draggable
            :list="paletteRelations"
            :group="{ name: 'blocks', pull: 'clone', put: false }"
            :sort="false"
            :clone="cloneRelationBlock"
            item-key="relationCode"
            :disabled="disabled"
            class="palette-list"
          >
            <template #item="{ element }">
              <div class="palette-item">
                <el-icon><Grid /></el-icon>
                <span>{{ element.relationCode }}</span>
                <el-tag size="small">{{ element.targetApiCode }}</el-tag>
              </div>
            </template>
          </draggable>
        </el-card>
      </el-col>
      <el-col :span="18">
        <el-row :gutter="10" class="mb-[10px]" align="middle">
          <el-col :span="1.5">
            <el-button type="primary" plain :disabled="disabled" @click="addBlock('tabs')">加区域(Tabs)</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button plain :disabled="disabled" @click="addBlock('form')">加区域(表单)</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button plain :disabled="disabled || !selectedBlock || selectedBlock.type === 'relatedList'" @click="addTab">加 Tab</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button plain :disabled="disabled || selection == null" @click="addGroup">加分组</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="danger" plain :disabled="disabled || !selection" @click="removeSelection">删除选中</el-button>
          </el-col>
          <el-col :span="1.5" v-if="enableMode">
            <el-tag type="warning" size="small">mode 扩展位已开（W1）</el-tag>
          </el-col>
        </el-row>
        <draggable v-model="layout.blocks" item-key="__key" handle=".block-handle" group="blocks" :disabled="disabled" @change="emitLayout">
          <template #item="{ element: block, index: bi }">
            <el-card shadow="hover" class="mb-[10px] block-card" :class="{ selected: selection?.kind === 'block' && selection.bi === bi }" @click.stop="selectBlock(Number(bi))">
              <template #header>
                <div class="flex items-center gap-2 flex-wrap">
                  <el-icon class="block-handle cursor-move"><Rank /></el-icon>
                  <el-tag size="small">{{ block.type || 'tabs' }}</el-tag>
                  <el-input v-model="block.title" size="small" style="width: 150px" :disabled="disabled" placeholder="区域标题" @change="emitLayout" />
                  <el-input v-model="block.code" size="small" style="width: 110px" :disabled="disabled" placeholder="code" @change="emitLayout" />
                  <template v-if="block.type === 'relatedList'">
                    <el-input v-model="block.apiCode" size="small" style="width: 110px" :disabled="disabled" placeholder="apiCode" @change="emitLayout" />
                    <el-input v-model="block.foreignField" size="small" style="width: 110px" :disabled="disabled" placeholder="foreignField" @change="emitLayout" />
                    <el-input v-model="block.localField" size="small" style="width: 110px" :disabled="disabled" placeholder="localField" @change="emitLayout" />
                    <el-checkbox v-model="block.inlineEdit" :disabled="disabled" @change="emitLayout">inlineEdit</el-checkbox>
                  </template>
                </div>
              </template>
              <template v-if="block.type !== 'relatedList'">
                <div v-if="(block.type || 'tabs') === 'tabs'">
                  <div class="mb-2 flex gap-2 flex-wrap">
                    <el-button
                      v-for="(tab, ti) in block.tabs || []"
                      :key="ti"
                      size="small"
                      :type="String(activeTabs[Number(bi)] ?? '0') === String(ti) ? 'primary' : 'default'"
                      @click.stop="activeTabs[Number(bi)] = String(ti)"
                    >{{ tab.title || tab.code || ('Tab' + (Number(ti) + 1)) }}</el-button>
                    <el-button size="small" :disabled="disabled" @click.stop="addTabAt(Number(bi))">+ Tab</el-button>
                  </div>
                  <template v-for="(tab, ti) in block.tabs || []" :key="ti">
                    <div v-show="String(activeTabs[Number(bi)] ?? '0') === String(ti)">
                      <div class="flex gap-2 mb-2 items-center">
                        <el-input v-model="tab.title" size="small" style="width: 140px" :disabled="disabled" placeholder="Tab 标题" @change="emitLayout" />
                        <el-input v-model="tab.code" size="small" style="width: 120px" :disabled="disabled" placeholder="code" @change="emitLayout" />
                        <el-button size="small" plain :disabled="disabled" @click="addGroupAt(Number(bi), Number(ti))">加分组</el-button>
                        <el-button size="small" type="danger" plain :disabled="disabled || (block.tabs || []).length <= 1" @click="removeTab(Number(bi), Number(ti))">删 Tab</el-button>
                      </div>
                      <div
                        v-for="(g, gi) in tab.groups || []"
                        :key="gi"
                        class="group-box mb-2"
                        :class="{ selected: isGroupSelected(Number(bi), Number(ti), Number(gi)) }"
                        @click.stop="selectGroup(Number(bi), Number(ti), Number(gi))"
                      >
                        <div class="flex gap-2 mb-2 items-center">
                          <el-input v-model="g.title" size="small" style="width: 140px" :disabled="disabled" placeholder="分组" @change="emitLayout" />
                          <el-input v-model="g.code" size="small" style="width: 110px" :disabled="disabled" placeholder="code" @change="emitLayout" />
                          <el-button link type="danger" :disabled="disabled" @click.stop="removeGroup(Number(bi), Number(ti), Number(gi))">删分组</el-button>
                        </div>
                        <GroupFieldList :group="g" :disabled="disabled" :enable-mode="enableMode" :label-of="labelOf" @changed="emitLayout" />
                      </div>
                    </div>
                  </template>
                </div>
                <div v-else>
                  <el-button size="small" class="mb-2" :disabled="disabled" @click="addGroupAt(Number(bi), -1)">加分组</el-button>
                  <div
                    v-for="(g, gi) in block.groups || []"
                    :key="gi"
                    class="group-box mb-2"
                    :class="{ selected: isGroupSelected(Number(bi), -1, Number(gi)) }"
                    @click.stop="selectGroup(Number(bi), -1, Number(gi))"
                  >
                    <div class="flex gap-2 mb-2 items-center">
                      <el-input v-model="g.title" size="small" style="width: 140px" :disabled="disabled" @change="emitLayout" />
                      <el-button link type="danger" :disabled="disabled" @click.stop="removeGroup(Number(bi), -1, Number(gi))">删分组</el-button>
                    </div>
                    <GroupFieldList :group="g" :disabled="disabled" :enable-mode="enableMode" :label-of="labelOf" @changed="emitLayout" />
                  </div>
                </div>
              </template>
              <el-alert v-else type="info" :closable="false" title="关联列表区块：运行时渲染 MetaRelatedList" />
            </el-card>
          </template>
        </draggable>
        <el-empty v-if="!(layout.blocks || []).length" description="点击「加区域」或拖入关联列表" />
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import type { MetaLayout, MetaLayoutBlock, MetaLayoutGroup } from '@/api/metabiz/types';
import { Grid, Rank } from '@element-plus/icons-vue';
import draggable from 'vuedraggable';
import GroupFieldList from './GroupFieldList.vue';

type FieldLite = { fieldCode: string; fieldLabel?: string };
type RelLite = { relationCode: string; targetApiCode?: string; localField?: string; targetField?: string };

const props = withDefaults(
  defineProps<{
    modelValue: MetaLayout | null | undefined;
    fields?: FieldLite[];
    relations?: RelLite[];
    disabled?: boolean;
    enableMode?: boolean;
    /** form/detail 用 blocks；list 用 columns */
    viewType?: 'form' | 'detail' | 'list' | string;
  }>(),
  { fields: () => [], relations: () => [], disabled: false, enableMode: false, viewType: 'form' }
);
const emit = defineEmits<{ (e: 'update:modelValue', v: MetaLayout): void }>();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const layout = reactive<MetaLayout>({ version: 1, blocks: [], columns: [] });
const activeTabs = reactive<Record<number, string>>({});
const selection = ref<{ kind: 'block' | 'group'; bi: number; ti?: number; gi?: number } | null>(null);

const ensureKey = (obj: any, prefix: string, i: number) => {
  if (!obj.__key) obj.__key = `${prefix}_${i}_${Math.random().toString(36).slice(2, 7)}`;
};

const syncFromProps = () => {
  const src = props.modelValue && typeof props.modelValue === 'object' ? JSON.parse(JSON.stringify(props.modelValue)) : { version: 1, blocks: [], columns: [] };
  layout.version = src.version || 1;
  layout.blocks = Array.isArray(src.blocks) ? src.blocks : [];
  layout.columns = Array.isArray(src.columns) ? src.columns : [];
  (layout.blocks || []).forEach((b, i) => ensureKey(b, 'b', i));
};
watch(() => props.modelValue, syncFromProps, { immediate: true, deep: true });

const emitLayout = () => {
  const clean = JSON.parse(JSON.stringify(layout)) as MetaLayout;
  (clean.blocks || []).forEach((b: any) => delete b.__key);
  if (props.viewType === 'list') {
    clean.columns = Array.isArray(layout.columns) ? [...layout.columns] : [];
    delete (clean as any).blocks;
  }
  emit('update:modelValue', clean);
};

const paletteFields = computed(() => props.fields || []);
const paletteRelations = computed(() => props.relations || []);
const usedFieldCodes = computed(() => {
  const set = new Set<string>();
  for (const b of layout.blocks || []) {
    const groups = [...(b.groups || []), ...((b.tabs || []).flatMap((t) => t.groups || []))];
    for (const g of groups) for (const c of g.fields || []) set.add(c);
  }
  return set;
});
const labelOf = (code: string) => props.fields?.find((f) => f.fieldCode === code)?.fieldLabel || code;
const selectedBlock = computed(() => (selection.value ? layout.blocks?.[selection.value.bi] : null));
const isGroupSelected = (bi: number, ti: number, gi: number) =>
  selection.value?.kind === 'group' && selection.value.bi === bi && (selection.value.ti ?? -1) === ti && selection.value.gi === gi;
const selectBlock = (bi: number) => (selection.value = { kind: 'block', bi });
const selectGroup = (bi: number, ti: number, gi: number) => (selection.value = { kind: 'group', bi, ti, gi });

const cloneField = (f: FieldLite) => ({ fieldCode: f.fieldCode });
const cloneRelationBlock = (r: RelLite): MetaLayoutBlock => ({
  code: r.relationCode,
  title: r.relationCode,
  type: 'relatedList',
  apiCode: r.targetApiCode,
  foreignField: r.targetField,
  localField: r.localField,
  inlineEdit: true
});


const isListMode = computed(() => props.viewType === 'list');
const unusedListFields = computed(() => (props.fields || []).filter((f) => !(layout.columns || []).includes(f.fieldCode)));
const addListColumn = (code: string) => {
  if (!code || (layout.columns || []).includes(code)) return;
  layout.columns = [...(layout.columns || []), code];
  emitLayout();
};
const removeListColumn = async (idx: number) => {
  await proxy?.$modal.confirm('确认移除该列？');
  layout.columns?.splice(idx, 1);
  emitLayout();
};
const moveListColumn = (idx: number, dir: -1 | 1) => {
  const cols = layout.columns || [];
  const j = idx + dir;
  if (j < 0 || j >= cols.length) return;
  const tmp = cols[idx];
  cols[idx] = cols[j];
  cols[j] = tmp;
  layout.columns = [...cols];
  emitLayout();
};

const addBlock = (type: 'tabs' | 'form') => {
  const n = (layout.blocks?.length || 0) + 1;
  const block: MetaLayoutBlock =
    type === 'tabs'
      ? { code: `block_${n}`, title: '主区域', type: 'tabs', tabs: [{ code: 'tab1', title: '页签1', groups: [{ code: 'g1', title: '分组1', fields: [], fieldSpans: {} }] }] }
      : { code: `block_${n}`, title: '表单区', type: 'form', groups: [{ code: 'g1', title: '分组1', fields: [], fieldSpans: {} }] };
  ensureKey(block, 'b', n);
  layout.blocks = layout.blocks || [];
  layout.blocks.push(block);
  activeTabs[layout.blocks.length - 1] = '0';
  emitLayout();
};
const addTab = () => {
  if (selection.value) addTabAt(selection.value.bi);
};
const addTabAt = (bi: number) => {
  const b = layout.blocks?.[bi];
  if (!b || b.type === 'relatedList') return;
  b.type = 'tabs';
  b.tabs = b.tabs || [];
  const ti = b.tabs.length;
  b.tabs.push({ code: `tab${ti + 1}`, title: `页签${ti + 1}`, groups: [{ code: 'g1', title: '分组1', fields: [], fieldSpans: {} }] });
  activeTabs[bi] = String(ti);
  emitLayout();
};
const removeTab = async (bi: number, ti: number) => {
  await proxy?.$modal.confirm('确认删除该 Tab？');
  layout.blocks?.[bi]?.tabs?.splice(ti, 1);
  activeTabs[bi] = '0';
  emitLayout();
};
const addGroup = () => {
  const s = selection.value;
  if (!s) return;
  if (s.kind === 'group') addGroupAt(s.bi, s.ti ?? -1);
  else {
    const b = layout.blocks?.[s.bi];
    if (!b) return;
    if ((b.type || 'tabs') === 'tabs') addGroupAt(s.bi, Number(activeTabs[s.bi] || 0));
    else addGroupAt(s.bi, -1);
  }
};
const addGroupAt = (bi: number, ti: number) => {
  const b = layout.blocks?.[bi];
  if (!b) return;
  const g: MetaLayoutGroup = { code: `g_${Date.now().toString(36)}`, title: '新分组', fields: [], fieldSpans: {} };
  if (ti >= 0) {
    b.tabs = b.tabs || [];
    const tab = b.tabs[ti];
    if (!tab) return;
    tab.groups = tab.groups || [];
    tab.groups.push(g);
  } else {
    b.groups = b.groups || [];
    b.groups.push(g);
  }
  emitLayout();
};
const removeGroup = async (bi: number, ti: number, gi: number, skipConfirm = false) => {
  if (!skipConfirm) await proxy?.$modal.confirm('确认删除该分组？');
  const b = layout.blocks?.[bi];
  if (!b) return;
  if (ti >= 0) b.tabs?.[ti]?.groups?.splice(gi, 1);
  else b.groups?.splice(gi, 1);
  selection.value = null;
  emitLayout();
};
const removeSelection = async () => {
  const s = selection.value;
  if (!s) return;
  if (s.kind === 'block') {
    await proxy?.$modal.confirm('确认删除选中区域？');
    layout.blocks?.splice(s.bi, 1);
    selection.value = null;
    emitLayout();
  } else {
    await removeGroup(s.bi, s.ti ?? -1, s.gi!);
  }
};
</script>

<style scoped>
.palette-card { max-height: 70vh; overflow: auto; }
.palette-list { min-height: 40px; }
.palette-item {
  display: flex; align-items: center; gap: 6px; padding: 6px 8px; margin-bottom: 6px;
  border: 1px dashed var(--el-border-color); border-radius: 4px; background: var(--el-fill-color-blank); cursor: grab;
}
.palette-item.used { opacity: 0.55; }
.block-card.selected, .group-box.selected { outline: 1px solid var(--el-color-primary); }
.group-box { border: 1px solid var(--el-border-color-lighter); border-radius: 6px; padding: 8px; background: var(--el-fill-color-lighter); }
.cursor-move { cursor: move; }
.is-disabled { opacity: 0.9; }
</style>
