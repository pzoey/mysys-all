<template>
  <div class="p-2">
    <el-row :gutter="12">
      <el-col :span="5">
        <el-card shadow="hover" class="metabiz-object-card">
          <template #header>
            <div class="flex justify-between items-center">
              <span>元对象</span>
              <el-button link type="primary" icon="Refresh" @click="loadObjects" />
            </div>
          </template>
          <el-menu :default-active="activeApi" @select="onSelectObject">
            <el-menu-item v-for="o in objects" :key="o.apiCode" :index="o.apiCode">
              <span>{{ o.objectName || o.apiCode }}</span>
              <el-tag size="small" class="ml-2" type="info">{{ o.apiCode }}</el-tag>
            </el-menu-item>
          </el-menu>
          <el-empty v-if="!objects.length" description="暂无对象" />
        </el-card>
      </el-col>

      <el-col :span="19">
        <el-card v-if="activeApi" shadow="hover" v-loading="loading">
          <template #header>
            <el-row :gutter="10" align="middle">
              <el-col :span="10">
                <strong>{{ bundle?.object?.objectName || activeApi }}</strong>
                <el-tag v-if="bundle?.version" size="small" class="ml-2">v{{ bundle.version.versionNo }} / {{ bundle.version.publishStatus }}</el-tag>
              </el-col>
              <el-col :span="14">
                <el-row :gutter="10" justify="end">
                  <el-col :span="1.5">
                    <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain icon="DocumentAdd" @click="doEnsureDraft">确保草稿</el-button>
                  </el-col>
                  <el-col :span="1.5">
                    <el-button v-hasPermi="['metabiz:admin:edit']" type="success" plain icon="Select" :disabled="!isDraft" @click="doSave">保存草稿</el-button>
                  </el-col>
                  <el-col :span="1.5">
                    <el-button v-hasPermi="['metabiz:admin:publish']" type="warning" plain icon="Upload" :disabled="!isDraft" @click="doPublish">发布</el-button>
                  </el-col>
                  <el-col :span="1.5">
                    <el-button icon="Refresh" @click="loadDraft">刷新</el-button>
                  </el-col>
                </el-row>
              </el-col>
            </el-row>
          </template>

          <el-alert class="mb-3" type="info" :closable="false" title="已发布不可直改：确保草稿 → 编辑保存 → 发布。多布局随版本走；每类型有且仅一个默认（is_default）。" />

          <el-tabs v-model="tab">
            <el-tab-pane label="对象" name="object">
              <el-form v-if="bundle?.object" label-width="100px" class="max-w-3xl">
                <el-form-item label="apiCode"><el-input :model-value="bundle.object.apiCode" disabled /></el-form-item>
                <el-form-item label="名称"><el-input v-model="bundle.object.objectName" :disabled="!isDraft" /></el-form-item>
                <el-form-item label="表名"><el-input v-model="bundle.object.tableName" :disabled="!isDraft" /></el-form-item>
                <el-form-item label="主键列"><el-input v-model="bundle.object.pkColumn" :disabled="!isDraft" /></el-form-item>
                <el-form-item label="逻辑删除列"><el-input v-model="bundle.object.logicDeleteColumn" :disabled="!isDraft" /></el-form-item>
                <el-form-item label="记录范围">
                  <el-select v-model="bundle.object.recordScope" clearable :disabled="!isDraft" style="width: 240px">
                    <el-option label="全部" value="all" />
                    <el-option label="本人" value="self" />
                    <el-option label="本部门" value="dept" />
                  </el-select>
                </el-form-item>
                <el-form-item label="recordHandlers"><el-input v-model="bundle.object.recordHandlers" :disabled="!isDraft" placeholder="逗号分隔 handlerKey" /></el-form-item>
                <el-form-item label="备注"><el-input v-model="bundle.object.remark" type="textarea" :rows="2" :disabled="!isDraft" /></el-form-item>
              </el-form>
            </el-tab-pane>

            <el-tab-pane label="字段" name="fields">
              <el-row :gutter="10" class="mb-[10px]" align="middle">
                <el-col :span="1.5">
                  <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain icon="Plus" :disabled="!isDraft" @click="addField">新增字段</el-button>
                </el-col>
                <el-col :span="12">
                  <span class="text-sm text-gray-500">拖拽左侧手柄调整顺序，松手后写回 orderNum</span>
                </el-col>
              </el-row>
              <draggable v-model="bundle.fields" item-key="fieldCode" handle=".field-drag" :disabled="!isDraft" @end="reseqFields">
                <template #item="{ element: row, index }">
                  <div class="field-row">
                    <el-icon class="field-drag" :class="{ disabled: !isDraft }"><Rank /></el-icon>
                    <el-input v-model="row.fieldCode" size="small" style="width: 110px" :disabled="!isDraft" placeholder="编码" />
                    <el-input v-model="row.columnName" size="small" style="width: 110px" :disabled="!isDraft" placeholder="列名" />
                    <el-input v-model="row.fieldLabel" size="small" style="width: 110px" :disabled="!isDraft" placeholder="标题" />
                    <el-select v-model="row.dataType" size="small" style="width: 100px" :disabled="!isDraft">
                      <el-option v-for="t in dataTypes" :key="t" :label="t" :value="t" />
                    </el-select>
                    <el-select v-model="row.widget" size="small" style="width: 110px" :disabled="!isDraft">
                      <el-option v-for="t in widgets" :key="t" :label="t" :value="t" />
                    </el-select>
                    <el-input v-model="row.refApiCode" size="small" style="width: 110px" :disabled="!isDraft" placeholder="refApi" />
                    <el-checkbox v-model="row.listShow" true-value="1" false-value="0" :disabled="!isDraft">列表</el-checkbox>
                    <el-checkbox v-model="row.formShow" true-value="1" false-value="0" :disabled="!isDraft">表单</el-checkbox>
                    <el-checkbox v-model="row.virtualFlag" true-value="1" false-value="0" :disabled="!isDraft">虚拟</el-checkbox>
                    <el-tag size="small" type="info">#{{ row.orderNum }}</el-tag>
                    <el-button link type="primary" icon="Delete" :disabled="!isDraft" @click="removeField(index)" />
                  </div>
                </template>
              </draggable>
            </el-tab-pane>

            <el-tab-pane label="布局" name="layout">
              <el-row :gutter="10" class="mb-[10px]" align="middle">
                <el-col :span="1.5">
                  <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain icon="Plus" :disabled="!isDraft" @click="openAddView">新增布局</el-button>
                </el-col>
                <el-col :span="1.5">
                  <el-button v-hasPermi="['metabiz:admin:edit']" plain :disabled="!isDraft" @click="ensureDefaultViews">补齐默认三套</el-button>
                </el-col>
                <el-col :span="1.5">
                  <el-switch v-model="showLayoutJson" active-text="高级 JSON" />
                </el-col>
              </el-row>
              <el-table :data="bundle?.views || []" border class="mb-[10px]">
                <el-table-column label="viewCode" min-width="140">
                  <template #default="{ row }">
                    <el-input v-model="row.viewCode" size="small" :disabled="!isDraft" />
                  </template>
                </el-table-column>
                <el-table-column label="类型" width="130">
                  <template #default="{ row }">
                    <el-select v-model="row.viewType" size="small" :disabled="!isDraft" style="width: 100%">
                      <el-option label="列表 list" value="list" />
                      <el-option label="表单 form" value="form" />
                      <el-option label="详情 detail" value="detail" />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="默认" width="100" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="row.isDefault === '1' || row.isDefault === true" type="success" size="small">默认</el-tag>
                    <el-button v-else link type="primary" :disabled="!isDraft" @click="setDefaultView(row)">设为默认</el-button>
                  </template>
                </el-table-column>
                <el-table-column label="备注" min-width="140">
                  <template #default="{ row }"><el-input v-model="row.remark" size="small" :disabled="!isDraft" /></template>
                </el-table-column>
                <el-table-column label="操作" width="200" align="center" fixed="right">
                  <template #default="{ $index }">
                    <el-button link type="primary" @click="openLayoutEditor($index)">设计</el-button>
                    <el-button link type="primary" icon="Delete" :disabled="!isDraft" @click="removeView($index)" />
                  </template>
                </el-table-column>
              </el-table>

              <el-divider content-position="left">角色分配（同一角色同一类型仅一套；未分配走默认）</el-divider>
              <el-row :gutter="10" class="mb-[10px]">
                <el-col :span="1.5">
                  <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain icon="Plus" :disabled="!isDraft" @click="addAssign">新增分配</el-button>
                </el-col>
              </el-row>
              <el-table :data="bundle?.viewAssigns || []" border class="mb-[10px]">
                <el-table-column label="角色" min-width="180">
                  <template #default="{ row }">
                    <el-select v-model="row.roleId" filterable clearable size="small" :disabled="!isDraft" style="width: 100%" placeholder="选择角色">
                      <el-option v-for="r in roleOptions" :key="r.roleId" :label="`${r.roleName} (${r.roleId})`" :value="r.roleId" />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="类型" width="130">
                  <template #default="{ row }">
                    <el-select v-model="row.viewType" size="small" :disabled="!isDraft" style="width: 100%" @change="row.viewCode = ''">
                      <el-option label="list" value="list" />
                      <el-option label="form" value="form" />
                      <el-option label="detail" value="detail" />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="视图" min-width="160">
                  <template #default="{ row }">
                    <el-select v-model="row.viewCode" size="small" :disabled="!isDraft" style="width: 100%" placeholder="viewCode">
                      <el-option v-for="v in viewsOfType(row.viewType)" :key="v.viewCode" :label="v.viewCode" :value="v.viewCode" />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="90" align="center" fixed="right">
                  <template #default="{ $index }">
                    <el-button link type="primary" icon="Delete" :disabled="!isDraft" @click="removeAssign($index)" />
                  </template>
                </el-table-column>
              </el-table>

              <el-drawer v-model="layoutDrawer" :title="layoutDrawerTitle" size="80%" destroy-on-close>
                <MetaLayoutDesigner
                  v-if="currentEditView"
                  v-model="currentLayout"
                  :fields="layoutFields"
                  :relations="bundle?.relations || []"
                  :disabled="!isDraft"
                  :enable-mode="false"
                  :view-type="currentEditView.viewType || 'form'"
                />
                <el-input
                  v-if="showLayoutJson && currentEditView"
                  v-model="currentEditView.layoutJson"
                  class="mt-3"
                  type="textarea"
                  :rows="10"
                  :disabled="!isDraft"
                  placeholder="layout_json"
                />
              </el-drawer>
            </el-tab-pane>

            <el-tab-pane label="关联" name="relations">
              <el-row :gutter="10" class="mb-[10px]">
                <el-col :span="1.5">
                  <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain icon="Plus" :disabled="!isDraft" @click="addRelation">新增关联</el-button>
                </el-col>
              </el-row>
              <el-table :data="bundle?.relations || []" border>
                <el-table-column label="编码" min-width="120"><template #default="{ row }"><el-input v-model="row.relationCode" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="目标api" min-width="120"><template #default="{ row }"><el-input v-model="row.targetApiCode" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="类型" width="120"><template #default="{ row }"><el-input v-model="row.relationType" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="本字段" min-width="110"><template #default="{ row }"><el-input v-model="row.localField" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="目标字段" min-width="110"><template #default="{ row }"><el-input v-model="row.targetField" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="操作" width="90" align="center" fixed="right">
                  <template #default="{ $index }">
                    <el-button link type="primary" icon="Delete" :disabled="!isDraft" @click="removeRelation($index)" />
                  </template>
                </el-table-column>
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="动作" name="actions">
              <el-row :gutter="10" class="mb-[10px]">
                <el-col :span="1.5">
                  <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain icon="Plus" :disabled="!isDraft" @click="addAction">新增动作</el-button>
                </el-col>
              </el-row>
              <el-table :data="bundle?.actions || []" border>
                <el-table-column label="编码" min-width="120"><template #default="{ row }"><el-input v-model="row.actionCode" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="名称" min-width="120"><template #default="{ row }"><el-input v-model="row.actionName" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="类型" width="120"><template #default="{ row }"><el-input v-model="row.actionType" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="handler" min-width="140"><template #default="{ row }"><el-input v-model="row.handlerKey" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="extJson" min-width="180"><template #default="{ row }"><el-input v-model="row.extJson" size="small" :disabled="!isDraft" placeholder='{"flowCode":"xxx"}' /></template></el-table-column>
                <el-table-column label="权限后缀" min-width="120"><template #default="{ row }"><el-input v-model="row.permSuffix" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="操作" width="90" align="center" fixed="right">
                  <template #default="{ $index }">
                    <el-button link type="primary" icon="Delete" :disabled="!isDraft" @click="removeAction($index)" />
                  </template>
                </el-table-column>
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="版本历史" name="history">
              <el-table :data="versions" border>
                <el-table-column label="版本号" prop="versionNo" width="90" />
                <el-table-column label="状态" prop="publishStatus" width="110" />
                <el-table-column label="基于" prop="basedOnVersionId" min-width="140" />
                <el-table-column label="发布时间" prop="publishedAt" min-width="160" />
                <el-table-column label="备注" prop="remark" min-width="160" show-overflow-tooltip />
                <el-table-column label="操作" width="160" align="center" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="previewVersion(row.versionId)">查看</el-button>
                    <el-button v-hasPermi="['metabiz:admin:publish']" link type="warning" :disabled="row.publishStatus === 'draft'" @click="doRollback(row.versionId)">回滚</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-tab-pane>
          </el-tabs>
        </el-card>
        <el-empty v-else description="请选择左侧对象" />
      </el-col>
    </el-row>

    <el-dialog v-model="addViewDialog.visible" title="新增布局" width="480px" append-to-body destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="viewCode"><el-input v-model="addViewDialog.viewCode" placeholder="唯一编码" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="addViewDialog.viewType">
            <el-radio value="list">列表</el-radio>
            <el-radio value="form">表单</el-radio>
            <el-radio value="detail">详情</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设为默认"><el-switch v-model="addViewDialog.asDefault" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="confirmAddView">确定</el-button>
        <el-button @click="addViewDialog.visible = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="MetaBizDesigner">
import type { MetaLayout } from '@/api/metabiz/types';
import {
  ensureMetaDraft,
  listMetaObjects,
  listMetaVersions,
  loadMetaDraft,
  loadMetaVersion,
  publishMeta,
  rollbackMeta,
  saveMetaDraft
} from '@/api/metabiz/admin';
import MetaLayoutDesigner from '@/components/metabiz/designer/MetaLayoutDesigner.vue';
import { listRole } from '@/api/system/role';
import { Rank } from '@element-plus/icons-vue';
import draggable from 'vuedraggable';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const objects = ref<any[]>([]);
const activeApi = ref('');
const bundle = ref<any>(null);
const versions = ref<any[]>([]);
const loading = ref(false);
const tab = ref('object');
const showLayoutJson = ref(false);
const layoutDrawer = ref(false);
const editViewIndex = ref<number>(-1);
const roleOptions = ref<any[]>([]);
const dataTypes = ['string', 'long', 'int', 'decimal', 'bool', 'date', 'datetime', 'text', 'json'];
const widgets = ['input', 'textarea', 'number', 'select', 'dict', 'date', 'datetime', 'metaPicker', 'switch'];
const addViewDialog = reactive({ visible: false, viewCode: '', viewType: 'form', asDefault: false });

const isDraft = computed(() => bundle.value?.version?.publishStatus === 'draft');
const layoutFields = computed(() =>
  (bundle.value?.fields || []).map((f: any) => ({ fieldCode: f.fieldCode, fieldLabel: f.fieldLabel }))
);
const currentEditView = computed(() => {
  if (editViewIndex.value < 0 || !bundle.value?.views?.length) return null;
  return bundle.value.views[editViewIndex.value] || null;
});
const layoutDrawerTitle = computed(() => {
  const v = currentEditView.value;
  if (!v) return '布局设计';
  return `布局设计 · ${v.viewCode} (${v.viewType})`;
});

const parseLayout = (raw?: string, viewType?: string): MetaLayout => {
  const empty = viewType === 'list' ? { version: 1, columns: [] as string[] } : { version: 1, blocks: [] };
  if (!raw) return empty;
  try {
    const o = JSON.parse(raw);
    if (o && typeof o === 'object') return o;
  } catch {
    /* ignore */
  }
  return empty;
};

const currentLayout = computed<MetaLayout>({
  get: () => parseLayout(currentEditView.value?.layoutJson, currentEditView.value?.viewType),
  set: (v) => {
    if (!currentEditView.value) return;
    const vt = currentEditView.value.viewType;
    const payload = vt === 'list' ? { version: 1, columns: v?.columns || [] } : v || { version: 1, blocks: [] };
    currentEditView.value.layoutJson = JSON.stringify(payload, null, 2);
  }
});

const viewsOfType = (vt: string) => (bundle.value?.views || []).filter((v: any) => v.viewType === vt);
const normalizeDefaultFlags = () => {
  if (!bundle.value?.views) return;
  for (const v of bundle.value.views) {
    if (v.isDefault === true) v.isDefault = '1';
    if (v.isDefault === false || v.isDefault == null || v.isDefault === '') v.isDefault = '0';
  }
  if (!bundle.value.viewAssigns) bundle.value.viewAssigns = [];
};

const loadObjects = async () => {
  const res = await listMetaObjects();
  objects.value = res.data || [];
};
const onSelectObject = async (apiCode: string) => {
  activeApi.value = apiCode;
  tab.value = 'object';
  await loadDraft();
};
const loadDraft = async () => {
  if (!activeApi.value) return;
  loading.value = true;
  try {
    const [d, v] = await Promise.all([loadMetaDraft(activeApi.value), listMetaVersions(activeApi.value)]);
    bundle.value = d.data;
    versions.value = v.data || [];
    normalizeDefaultFlags();
  } finally {
    loading.value = false;
  }
};
const doEnsureDraft = async () => {
  await ensureMetaDraft(activeApi.value);
  proxy?.$modal.msgSuccess('草稿已就绪');
  await loadDraft();
};
const doSave = async () => {
  reseqFields();
  normalizeDefaultFlags();
  await saveMetaDraft(activeApi.value, bundle.value);
  proxy?.$modal.msgSuccess('草稿已保存');
  await loadDraft();
};
const doPublish = async () => {
  await proxy?.$modal.confirm('确认发布当前草稿？发布校验含布局字段引用与默认布局唯一性。');
  await publishMeta(activeApi.value);
  proxy?.$modal.msgSuccess('已发布');
  await loadDraft();
};
const doRollback = async (versionId: number | string) => {
  await proxy?.$modal.confirm('确认回滚到该历史版本？将新建一版并发布，当前草稿会被归档。');
  await rollbackMeta(activeApi.value, versionId);
  proxy?.$modal.msgSuccess('已回滚并发布');
  await loadDraft();
};
const previewVersion = async (versionId: number | string) => {
  loading.value = true;
  try {
    const res = await loadMetaVersion(activeApi.value, versionId);
    bundle.value = res.data;
    normalizeDefaultFlags();
    tab.value = 'layout';
  } finally {
    loading.value = false;
  }
};
const reseqFields = () => {
  if (!bundle.value?.fields) return;
  bundle.value.fields.forEach((f: any, i: number) => {
    f.orderNum = (i + 1) * 10;
  });
};
const removeField = async (index: number) => {
  await proxy?.$modal.confirm('确认删除该字段？');
  bundle.value.fields.splice(index, 1);
  reseqFields();
};
const removeRelation = async (index: number) => {
  await proxy?.$modal.confirm('确认删除该关联？');
  bundle.value.relations.splice(index, 1);
};
const removeAction = async (index: number) => {
  await proxy?.$modal.confirm('确认删除该动作？');
  bundle.value.actions.splice(index, 1);
};
const removeView = async (index: number) => {
  await proxy?.$modal.confirm('确认删除该视图？');
  const removed = bundle.value.views[index];
  bundle.value.views.splice(index, 1);
  if (removed && (removed.isDefault === '1' || removed.isDefault === true)) {
    const peer = bundle.value.views.find((v: any) => v.viewType === removed.viewType);
    if (peer) peer.isDefault = '1';
  }
  if (bundle.value.viewAssigns?.length) {
    bundle.value.viewAssigns = bundle.value.viewAssigns.filter((a: any) => a.viewCode !== removed?.viewCode);
  }
  if (editViewIndex.value === index) {
    layoutDrawer.value = false;
    editViewIndex.value = -1;
  }
};
const addField = () => {
  bundle.value.fields = bundle.value.fields || [];
  bundle.value.fields.push({
    fieldCode: '',
    columnName: '',
    fieldLabel: '',
    dataType: 'string',
    widget: 'input',
    listShow: '1',
    formShow: '1',
    virtualFlag: '0',
    requiredFlag: '0',
    searchable: '0',
    sortable: '0',
    orderNum: (bundle.value.fields.length + 1) * 10
  });
};
const addRelation = () => {
  bundle.value.relations = bundle.value.relations || [];
  bundle.value.relations.push({ relationCode: '', targetApiCode: '', relationType: 'ref', localField: '', targetField: '', orderNum: bundle.value.relations.length });
};
const addAction = () => {
  bundle.value.actions = bundle.value.actions || [];
  bundle.value.actions.push({ actionCode: '', actionName: '', actionType: 'button', handlerKey: '', permSuffix: '', extJson: '', orderNum: bundle.value.actions.length });
};

const defaultFormLayout = () =>
  JSON.stringify(
    {
      version: 1,
      blocks: [
        {
          code: 'main',
          title: '主区域',
          type: 'tabs',
          tabs: [{ code: 'base', title: '基础', groups: [{ code: 'g1', title: '分组1', fields: [], fieldSpans: {} }] }]
        }
      ]
    },
    null,
    2
  );
const defaultListLayout = () => JSON.stringify({ version: 1, columns: [] }, null, 2);

const openAddView = () => {
  addViewDialog.viewCode = `custom_${Date.now().toString(36).slice(-4)}`;
  addViewDialog.viewType = 'form';
  addViewDialog.asDefault = false;
  addViewDialog.visible = true;
};
const confirmAddView = () => {
  bundle.value.views = bundle.value.views || [];
  const code = (addViewDialog.viewCode || '').trim();
  if (!code) {
    proxy?.$modal.msgError('viewCode 不能为空');
    return;
  }
  if (bundle.value.views.some((v: any) => v.viewCode === code)) {
    proxy?.$modal.msgError('viewCode 已存在');
    return;
  }
  const vt = addViewDialog.viewType;
  if (addViewDialog.asDefault) {
    for (const v of bundle.value.views) if (v.viewType === vt) v.isDefault = '0';
  }
  const hasDefault = bundle.value.views.some((v: any) => v.viewType === vt && v.isDefault === '1');
  bundle.value.views.push({
    viewCode: code,
    viewType: vt,
    isDefault: addViewDialog.asDefault || !hasDefault ? '1' : '0',
    remark: '',
    layoutJson: vt === 'list' ? defaultListLayout() : defaultFormLayout()
  });
  addViewDialog.visible = false;
  openLayoutEditor(bundle.value.views.length - 1);
};
const ensureDefaultViews = () => {
  bundle.value.views = bundle.value.views || [];
  const ensure = (code: string, type: string, layout: string) => {
    let v = bundle.value.views.find((x: any) => x.viewCode === code);
    if (!v) {
      const hasDefault = bundle.value.views.some((x: any) => x.viewType === type && (x.isDefault === '1' || x.isDefault === true));
      v = { viewCode: code, viewType: type, isDefault: hasDefault ? '0' : '1', remark: '默认' + type, layoutJson: layout };
      bundle.value.views.push(v);
    } else if (!v.layoutJson) {
      v.layoutJson = layout;
    }
    if (!bundle.value.views.some((x: any) => x.viewType === type && x.isDefault === '1')) {
      v.isDefault = '1';
    }
  };
  const form =
    bundle.value.views.find((x: any) => x.viewType === 'form' && x.isDefault === '1') ||
    bundle.value.views.find((x: any) => x.viewCode === 'defaultForm');
  ensure('defaultList', 'list', defaultListLayout());
  ensure('defaultForm', 'form', form?.layoutJson || defaultFormLayout());
  ensure('defaultDetail', 'detail', form?.layoutJson || defaultFormLayout());
  normalizeDefaultFlags();
  proxy?.$modal.msgSuccess('已补齐 defaultList / defaultForm / defaultDetail');
};
const setDefaultView = (row: any) => {
  for (const v of bundle.value.views || []) {
    if (v.viewType === row.viewType) v.isDefault = '0';
  }
  row.isDefault = '1';
};
const openLayoutEditor = (index: number) => {
  editViewIndex.value = index;
  layoutDrawer.value = true;
};
const addAssign = () => {
  bundle.value.viewAssigns = bundle.value.viewAssigns || [];
  bundle.value.viewAssigns.push({ roleId: undefined, viewType: 'list', viewCode: '' });
};
const removeAssign = async (index: number) => {
  await proxy?.$modal.confirm('确认删除该分配？');
  bundle.value.viewAssigns.splice(index, 1);
};
const loadRoles = async () => {
  try {
    const res: any = await listRole({ pageNum: 1, pageSize: 200 } as any);
    roleOptions.value = res.data?.rows || res.rows || [];
  } catch {
    roleOptions.value = [];
  }
};

onMounted(async () => {
  await Promise.all([loadObjects(), loadRoles()]);
});
</script>

<style scoped>
.metabiz-object-card {
  max-height: calc(100vh - 140px);
  overflow: auto;
}
.field-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  padding: 8px;
  margin-bottom: 8px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: var(--el-fill-color-blank);
}
.field-drag {
  cursor: move;
}
.field-drag.disabled {
  cursor: not-allowed;
  opacity: 0.4;
}
</style>
