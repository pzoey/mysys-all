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

          <el-alert class="mb-3" type="info" :closable="false" title="已发布不可直改：确保草稿 → 编辑保存 → 发布。布局与字段排序随草稿走。" />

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
                <el-col :span="8">
                  <el-select v-model="formViewIndex" style="width: 100%" :disabled="!bundle?.views?.length" placeholder="选择 form 视图">
                    <el-option
                      v-for="(v, i) in formViewOptions"
                      :key="i"
                      :label="`${v.viewCode} (${v.viewType})`"
                      :value="v.index"
                    />
                  </el-select>
                </el-col>
                <el-col :span="1.5">
                  <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain :disabled="!isDraft" @click="ensureFormView">确保表单视图</el-button>
                </el-col>
                <el-col :span="1.5">
                  <el-switch v-model="showLayoutJson" active-text="高级 JSON" />
                </el-col>
              </el-row>
              <MetaLayoutDesigner
                v-if="currentFormView"
                v-model="currentLayout"
                :fields="layoutFields"
                :relations="bundle?.relations || []"
                :disabled="!isDraft"
                :enable-mode="false"
              />
              <el-empty v-else description="请先「确保表单视图」或选择 form 类型视图" />
              <el-input
                v-if="showLayoutJson && currentFormView"
                v-model="currentFormView.layoutJson"
                class="mt-3"
                type="textarea"
                :rows="12"
                :disabled="!isDraft"
                placeholder="layout_json"
                @change="onLayoutJsonManual"
              />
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

            <el-tab-pane label="视图JSON" name="views">
              <el-row :gutter="10" class="mb-[10px]">
                <el-col :span="1.5">
                  <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain icon="Plus" :disabled="!isDraft" @click="addView">新增视图</el-button>
                </el-col>
              </el-row>
              <div v-for="(v, idx) in bundle?.views || []" :key="idx" class="mb-[10px] border p-2 rounded">
                <el-form label-width="90px" :inline="true">
                  <el-form-item label="viewCode"><el-input v-model="v.viewCode" :disabled="!isDraft" /></el-form-item>
                  <el-form-item label="viewType"><el-input v-model="v.viewType" :disabled="!isDraft" /></el-form-item>
                  <el-form-item>
                    <el-button link type="primary" icon="Delete" :disabled="!isDraft" @click="removeView(idx)">删除</el-button>
                  </el-form-item>
                </el-form>
                <el-input v-model="v.layoutJson" type="textarea" :rows="6" :disabled="!isDraft" placeholder="layoutJson" />
              </div>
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
const formViewIndex = ref<number>(-1);
const dataTypes = ['string', 'long', 'int', 'decimal', 'bool', 'date', 'datetime', 'text', 'json'];
const widgets = ['input', 'textarea', 'number', 'select', 'dict', 'date', 'datetime', 'metaPicker', 'switch'];

const isDraft = computed(() => bundle.value?.version?.publishStatus === 'draft');
const layoutFields = computed(() =>
  (bundle.value?.fields || []).map((f: any) => ({ fieldCode: f.fieldCode, fieldLabel: f.fieldLabel }))
);
const formViewOptions = computed(() => {
  const views = bundle.value?.views || [];
  return views
    .map((v: any, index: number) => ({ ...v, index }))
    .filter((v: any) => v.viewType === 'form' || v.viewCode === 'form' || String(v.viewType || '').includes('form'));
});
const currentFormView = computed(() => {
  if (!bundle.value?.views?.length) return null;
  if (formViewIndex.value >= 0) return bundle.value.views[formViewIndex.value];
  return formViewOptions.value[0] ? bundle.value.views[formViewOptions.value[0].index] : null;
});

const parseLayout = (raw?: string): MetaLayout => {
  if (!raw) return { version: 1, blocks: [] };
  try {
    const o = JSON.parse(raw);
    if (o && typeof o === 'object') return o;
  } catch {
    /* ignore */
  }
  return { version: 1, blocks: [] };
};

const currentLayout = computed<MetaLayout>({
  get: () => parseLayout(currentFormView.value?.layoutJson),
  set: (v) => {
    if (!currentFormView.value) return;
    currentFormView.value.layoutJson = JSON.stringify(v || { version: 1, blocks: [] }, null, 2);
  }
});

const onLayoutJsonManual = () => {
  // keep as-is; designer syncs via watch on modelValue
};

const syncFormViewIndex = () => {
  const opts = formViewOptions.value;
  if (!opts.length) {
    formViewIndex.value = -1;
    return;
  }
  if (!opts.some((o: any) => o.index === formViewIndex.value)) {
    formViewIndex.value = opts[0].index;
  }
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
    syncFormViewIndex();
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
  await saveMetaDraft(activeApi.value, bundle.value);
  proxy?.$modal.msgSuccess('草稿已保存');
  await loadDraft();
};
const doPublish = async () => {
  await proxy?.$modal.confirm('确认发布当前草稿？发布校验含布局字段引用。');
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
    syncFormViewIndex();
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
  bundle.value.views.splice(index, 1);
  syncFormViewIndex();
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
const addView = () => {
  bundle.value.views = bundle.value.views || [];
  bundle.value.views.push({
    viewCode: 'form',
    viewType: 'form',
    layoutJson: JSON.stringify({ version: 1, blocks: [] }, null, 2)
  });
  syncFormViewIndex();
};
const ensureFormView = () => {
  bundle.value.views = bundle.value.views || [];
  let idx = bundle.value.views.findIndex((v: any) => v.viewType === 'form' || v.viewCode === 'form');
  if (idx < 0) {
    bundle.value.views.push({
      viewCode: 'form',
      viewType: 'form',
      layoutJson: JSON.stringify(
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
      )
    });
    idx = bundle.value.views.length - 1;
  }
  formViewIndex.value = idx;
  proxy?.$modal.msgSuccess('表单视图已就绪');
};

onMounted(loadObjects);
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
