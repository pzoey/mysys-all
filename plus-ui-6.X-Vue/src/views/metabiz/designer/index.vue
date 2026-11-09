<template>
  <div class="p-2">
    <el-row :gutter="12">
      <el-col :span="6">
        <el-card shadow="hover">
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

      <el-col :span="18">
        <el-card v-if="activeApi" shadow="hover" v-loading="loading">
          <template #header>
            <div class="flex flex-wrap gap-2 items-center">
              <strong>{{ bundle?.object?.objectName || activeApi }}</strong>
              <el-tag v-if="bundle?.version" size="small">v{{ bundle.version.versionNo }} / {{ bundle.version.publishStatus }}</el-tag>
              <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain size="small" @click="doEnsureDraft">确保草稿</el-button>
              <el-button v-hasPermi="['metabiz:admin:edit']" type="success" plain size="small" :disabled="!isDraft" @click="doSave">保存草稿</el-button>
              <el-button v-hasPermi="['metabiz:admin:publish']" type="warning" plain size="small" :disabled="!isDraft" @click="doPublish">发布</el-button>
              <el-button link type="primary" @click="loadDraft">刷新</el-button>
            </div>
          </template>

          <el-alert
            class="mb-3"
            type="info"
            :closable="false"
            title="已发布版本不可直接改：先建草稿、编辑保存，再发布；回滚走版本历史。"
          />

          <el-tabs v-model="tab">
            <el-tab-pane label="对象" name="object">
              <el-form v-if="bundle?.object" label-width="120px" class="max-w-3xl">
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
              <div class="mb-2">
                <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain size="small" :disabled="!isDraft" @click="addField">新增字段</el-button>
              </div>
              <el-table :data="bundle?.fields || []" border size="small" max-height="480">
                <el-table-column label="编码" min-width="110">
                  <template #default="{ row }"><el-input v-model="row.fieldCode" size="small" :disabled="!isDraft" /></template>
                </el-table-column>
                <el-table-column label="列名" min-width="110">
                  <template #default="{ row }"><el-input v-model="row.columnName" size="small" :disabled="!isDraft" /></template>
                </el-table-column>
                <el-table-column label="标题" min-width="110">
                  <template #default="{ row }"><el-input v-model="row.fieldLabel" size="small" :disabled="!isDraft" /></template>
                </el-table-column>
                <el-table-column label="类型" width="110">
                  <template #default="{ row }">
                    <el-select v-model="row.dataType" size="small" :disabled="!isDraft">
                      <el-option v-for="t in dataTypes" :key="t" :label="t" :value="t" />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="控件" width="120">
                  <template #default="{ row }">
                    <el-select v-model="row.widget" size="small" :disabled="!isDraft">
                      <el-option v-for="t in widgets" :key="t" :label="t" :value="t" />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="refApi" min-width="110">
                  <template #default="{ row }"><el-input v-model="row.refApiCode" size="small" :disabled="!isDraft" /></template>
                </el-table-column>
                <el-table-column label="列表" width="70" align="center">
                  <template #default="{ row }"><el-checkbox v-model="row.listShow" true-value="1" false-value="0" :disabled="!isDraft" /></template>
                </el-table-column>
                <el-table-column label="表单" width="70" align="center">
                  <template #default="{ row }"><el-checkbox v-model="row.formShow" true-value="1" false-value="0" :disabled="!isDraft" /></template>
                </el-table-column>
                <el-table-column label="虚拟" width="70" align="center">
                  <template #default="{ row }"><el-checkbox v-model="row.virtualFlag" true-value="1" false-value="0" :disabled="!isDraft" /></template>
                </el-table-column>
                <el-table-column label="序" width="70">
                  <template #default="{ row }"><el-input-number v-model="row.orderNum" size="small" :controls="false" :disabled="!isDraft" /></template>
                </el-table-column>
                <el-table-column label="操作" width="70" align="center" fixed="right">
                  <template #default="{ $index }">
                    <el-button link type="danger" :disabled="!isDraft" @click="bundle!.fields.splice($index, 1)">删</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="关联" name="relations">
              <div class="mb-2">
                <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain size="small" :disabled="!isDraft" @click="addRelation">新增关联</el-button>
              </div>
              <el-table :data="bundle?.relations || []" border size="small">
                <el-table-column label="编码" min-width="120"><template #default="{ row }"><el-input v-model="row.relationCode" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="目标api" min-width="120"><template #default="{ row }"><el-input v-model="row.targetApiCode" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="类型" width="120"><template #default="{ row }"><el-input v-model="row.relationType" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="本字段" min-width="110"><template #default="{ row }"><el-input v-model="row.localField" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="目标字段" min-width="110"><template #default="{ row }"><el-input v-model="row.targetField" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="操作" width="70" align="center"><template #default="{ $index }"><el-button link type="danger" :disabled="!isDraft" @click="bundle!.relations.splice($index, 1)">删</el-button></template></el-table-column>
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="动作" name="actions">
              <div class="mb-2">
                <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain size="small" :disabled="!isDraft" @click="addAction">新增动作</el-button>
              </div>
              <el-table :data="bundle?.actions || []" border size="small">
                <el-table-column label="编码" min-width="120"><template #default="{ row }"><el-input v-model="row.actionCode" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="名称" min-width="120"><template #default="{ row }"><el-input v-model="row.actionName" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="类型" width="120"><template #default="{ row }"><el-input v-model="row.actionType" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="handler" min-width="140"><template #default="{ row }"><el-input v-model="row.handlerKey" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="权限后缀" min-width="120"><template #default="{ row }"><el-input v-model="row.permSuffix" size="small" :disabled="!isDraft" /></template></el-table-column>
                <el-table-column label="操作" width="70" align="center"><template #default="{ $index }"><el-button link type="danger" :disabled="!isDraft" @click="bundle!.actions.splice($index, 1)">删</el-button></template></el-table-column>
              </el-table>
            </el-tab-pane>

            <el-tab-pane label="视图" name="views">
              <div class="mb-2">
                <el-button v-hasPermi="['metabiz:admin:edit']" type="primary" plain size="small" :disabled="!isDraft" @click="addView">新增视图</el-button>
              </div>
              <div v-for="(v, idx) in bundle?.views || []" :key="idx" class="mb-3 border p-2 rounded">
                <el-form label-width="90px" :inline="true">
                  <el-form-item label="viewCode"><el-input v-model="v.viewCode" :disabled="!isDraft" /></el-form-item>
                  <el-form-item label="viewType"><el-input v-model="v.viewType" :disabled="!isDraft" /></el-form-item>
                  <el-form-item><el-button link type="danger" :disabled="!isDraft" @click="bundle!.views.splice(idx, 1)">删除</el-button></el-form-item>
                </el-form>
                <el-input v-model="v.layoutJson" type="textarea" :rows="6" :disabled="!isDraft" placeholder="layoutJson" />
              </div>
            </el-tab-pane>

            <el-tab-pane label="版本历史" name="history">
              <el-table :data="versions" border size="small">
                <el-table-column label="版本号" prop="versionNo" width="90" />
                <el-table-column label="状态" prop="publishStatus" width="110" />
                <el-table-column label="基于" prop="basedOnVersionId" min-width="140" />
                <el-table-column label="发布时间" prop="publishedAt" min-width="160" />
                <el-table-column label="备注" prop="remark" min-width="160" show-overflow-tooltip />
                <el-table-column label="操作" width="160" align="center" fixed="right">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="previewVersion(row.versionId)">查看</el-button>
                    <el-button
                      v-hasPermi="['metabiz:admin:publish']"
                      link
                      type="warning"
                      :disabled="row.publishStatus === 'draft'"
                      @click="doRollback(row.versionId)"
                    >回滚</el-button>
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

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const objects = ref<any[]>([]);
const activeApi = ref('');
const bundle = ref<any>(null);
const versions = ref<any[]>([]);
const loading = ref(false);
const tab = ref('object');
const dataTypes = ['string', 'long', 'int', 'decimal', 'bool', 'date', 'datetime', 'text', 'json'];
const widgets = ['input', 'textarea', 'number', 'select', 'dict', 'date', 'datetime', 'metaPicker', 'switch'];

const isDraft = computed(() => bundle.value?.version?.publishStatus === 'draft');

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
  await saveMetaDraft(activeApi.value, bundle.value);
  proxy?.$modal.msgSuccess('草稿已保存');
  await loadDraft();
};
const doPublish = async () => {
  await proxy?.$modal.confirm('确认发布当前草稿？发布后刷新运行时缓存。');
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
    tab.value = 'fields';
  } finally {
    loading.value = false;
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
  bundle.value.actions.push({ actionCode: '', actionName: '', actionType: 'button', handlerKey: '', permSuffix: '', orderNum: bundle.value.actions.length });
};
const addView = () => {
  bundle.value.views = bundle.value.views || [];
  bundle.value.views.push({ viewCode: 'default', viewType: 'form', layoutJson: JSON.stringify({ sections: [] }, null, 2) });
};

onMounted(loadObjects);
</script>
