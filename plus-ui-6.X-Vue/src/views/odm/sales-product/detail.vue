<template>
  <div class="p-2" v-loading="loading">
    <el-card shadow="hover" class="mb-[10px]">
      <div class="flex items-center justify-between mb-3 flex-wrap gap-2">
        <div class="flex items-center gap-2 flex-wrap">
          <el-button icon="Back" @click="goBack">返回</el-button>
          <span class="text-lg font-semibold">{{ form.productName || '销售商品' }}</span>
          <el-tag v-if="form.productId && form.isEffective==='1'" type="success">有效版本 V{{ form.versionNo }}</el-tag>
          <el-tag v-else-if="form.productId" type="info">历史版本 V{{ form.versionNo }}</el-tag>
          <el-tag v-if="form.referenced" type="warning">已被引用</el-tag>
        </div>
        <div class="flex gap-2 flex-wrap">
          <el-button v-if="form.productId" v-hasPermi="['odm:salesProduct:copy']" @click="handleCopy">复制为新版本</el-button>
          <el-button v-hasPermi="[form.productId ? 'odm:salesProduct:edit' : 'odm:salesProduct:add']" type="primary" :loading="saving" :disabled="!!form.productId && (form.referenced || form.isEffective==='0')" @click="save">保存</el-button>
        </div>
      </div>
      <el-alert v-if="form.referenced" class="mb-3" type="warning" show-icon :closable="false" title="该版本已被报价跟进或订单需求引用，不能直接修改，请复制为新版本。" />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="所属任务" prop="taskId">
              <div class="flex w-full gap-2">
                <el-select v-model="form.taskId" filterable style="width:100%" :disabled="!!form.productId" @change="onTaskChange">
                  <el-option v-for="t in taskOptions" :key="t.taskId" :label="`${t.taskCode || t.taskId} / ${t.taskName}`" :value="t.taskId" />
                </el-select>
                <el-button v-if="form.taskId" v-hasPermi="[odmPerm.taskQuery]" link type="primary" @click="router.push(odmNav.taskDetail(form.taskId))">打开任务</el-button>
                <el-button v-if="currentTask?.projectId" v-hasPermi="[odmPerm.projectQuery]" link type="primary" @click="router.push(odmNav.projectDetail(currentTask.projectId))">打开项目</el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="8"><el-form-item label="商品编号"><el-input :model-value="form.productCode || '保存后由服务端生成'" disabled /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="商品名称" prop="productName"><el-input v-model="form.productName" :disabled="readonly" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="销售单位" prop="salesUnit">
            <el-select v-model="form.salesUnit" style="width:100%" :disabled="readonly" placeholder="MOQ、阶梯和订单数量均使用该单位">
              <el-option v-for="d in odm_unit" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="最小起订量" prop="moq"><el-input v-model="form.moq" :disabled="readonly" placeholder="须等于第一档下限" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="币种" prop="currency">
            <el-select v-model="form.currency" style="width:100%" :disabled="readonly">
              <el-option label="USD" value="USD" /><el-option label="CNY" value="CNY" /><el-option label="EUR" value="EUR" /><el-option label="AUD" value="AUD" /><el-option label="GBP" value="GBP" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="构成价"><el-input :model-value="composePreview" disabled /></el-form-item></el-col>
          <el-col :span="16"><el-form-item label="备注"><el-input v-model="form.remark" :disabled="readonly" /></el-form-item></el-col>
        </el-row>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="商品构成" name="lines">
          <div class="mb-2">
            <el-button v-if="!readonly" type="primary" plain icon="Plus" size="small" @click="addLine">新增构成行</el-button>
            <span class="text-xs text-gray-400 ml-2">构成单位可与销售单位不同；行金额由服务端按用量×单价计算。</span>
          </div>
          <el-table border :data="form.lines">
            <el-table-column label="行号" width="70" align="center"><template #default="{ $index }">{{ $index + 1 }}</template></el-table-column>
            <el-table-column label="构成项名称" min-width="160">
              <template #default="{ row }"><el-input v-model="row.itemName" :disabled="readonly" /></template>
            </el-table-column>
            <el-table-column label="引用物料" min-width="180">
              <template #default="{ row }">
                <el-select v-model="row.baseItemId" clearable filterable remote reserve-keyword :remote-method="searchItems" :disabled="readonly" placeholder="可选" style="width:100%" @change="(v:any)=>onItemChange(row,v)">
                  <el-option v-for="it in itemOptions" :key="it.itemId" :label="`${it.itemCode} / ${it.itemName}`" :value="it.itemId" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="用量" width="120">
              <template #default="{ row }"><el-input v-model="row.quantity" :disabled="readonly" /></template>
            </el-table-column>
            <el-table-column label="构成单位" width="120">
              <template #default="{ row }">
                <el-select v-model="row.unit" :disabled="readonly" style="width:100%">
                  <el-option v-for="d in odm_unit" :key="d.value" :label="d.label" :value="d.value" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="单价" width="120">
              <template #default="{ row }"><el-input v-model="row.unitPrice" :disabled="readonly" /></template>
            </el-table-column>
            <el-table-column label="行金额" width="120" align="right">
              <template #default="{ row }">{{ previewLineAmount(row) }}</template>
            </el-table-column>
            <el-table-column v-if="!readonly" label="操作" width="80" align="center">
              <template #default="{ $index }"><el-button link type="danger" @click="form.lines.splice($index,1)">删除</el-button></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="阶梯售价" name="tiers">
          <div class="mb-2">
            <el-button v-if="!readonly" type="primary" plain icon="Plus" size="small" @click="addTier">新增档位</el-button>
            <span class="text-xs text-gray-400 ml-2">数量按销售单位，左闭右开；第一档下限须等于起订量；最后一档上限留空表示及以上。</span>
          </div>
          <el-table border :data="form.tiers">
            <el-table-column label="档位" width="70" align="center"><template #default="{ $index }">{{ $index + 1 }}</template></el-table-column>
            <el-table-column label="数量从（含）" min-width="140">
              <template #default="{ row }"><el-input v-model="row.qtyFrom" :disabled="readonly" /></template>
            </el-table-column>
            <el-table-column label="数量到（不含）" min-width="140">
              <template #default="{ row }"><el-input v-model="row.qtyTo" :disabled="readonly" placeholder="最后一档留空" /></template>
            </el-table-column>
            <el-table-column label="单价" min-width="140">
              <template #default="{ row }"><el-input v-model="row.unitPrice" :disabled="readonly" /></template>
            </el-table-column>
            <el-table-column v-if="!readonly" label="操作" width="80" align="center">
              <template #default="{ $index }"><el-button link type="danger" @click="form.tiers.splice($index,1)">删除</el-button></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>
<script setup lang="ts" name="OdmSalesProductDetail">
import { odmNav, odmPerm } from '@/views/odm/objectNav';
import { optionOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { addOdmSalesProduct, copyOdmSalesProduct, getOdmSalesProduct, updateOdmSalesProduct } from '@/api/odm/salesProduct';
import type { OdmSalesProductForm, OdmSalesProductLineVO, OdmSalesProductTierVO, OdmSalesProductVO } from '@/api/odm/salesProduct/types';
import { optionItem } from '@/api/base/item';
import type { ItemVO } from '@/api/base/item/types';
import { useDict } from '@/utils/dict';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { odm_unit } = toRefs<any>(useDict('odm_unit'));
const route = useRoute(); const router = useRouter();
const loading = ref(false); const saving = ref(false); const activeTab = ref('lines');
const formRef = ref<ElFormInstance>();
const taskOptions = ref<OdmTaskVO[]>([]);
const itemOptions = ref<ItemVO[]>([]);
const form = ref<OdmSalesProductVO & OdmSalesProductForm>({
  productName: '', salesUnit: '个', moq: '100', currency: 'USD', lines: [], tiers: []
} as any);
const rules = {
  taskId: [{ required: true, message: '所属任务不能为空', trigger: 'change' }],
  productName: [{ required: true, message: '商品名称不能为空', trigger: 'blur' }],
  salesUnit: [{ required: true, message: '销售单位不能为空', trigger: 'change' }],
  moq: [{ required: true, message: '起订量不能为空', trigger: 'blur' }]
};
const productId = computed(() => route.params.productId as string);
const currentTask = computed(() => taskOptions.value.find(item => String(item.taskId) === String(form.value.taskId)));
const isCreate = computed(() => !productId.value || productId.value === '0' || productId.value === 'new');
const readonly = computed(() => !!(form.value.productId && (form.value.referenced || form.value.isEffective === '0')));
const previewLineAmount = (row: OdmSalesProductLineVO) => {
  const q = Number(row.quantity); const p = Number(row.unitPrice);
  if (!Number.isFinite(q) || !Number.isFinite(p)) return row.lineAmount ?? '-';
  return (q * p).toFixed(4);
};
const composePreview = computed(() => {
  const sum = (form.value.lines || []).reduce((acc, row) => {
    const q = Number(row.quantity); const p = Number(row.unitPrice);
    return acc + (Number.isFinite(q) && Number.isFinite(p) ? q * p : Number(row.lineAmount || 0));
  }, 0);
  return form.value.composePrice != null ? String(form.value.composePrice) : sum.toFixed(4);
});
const addLine = () => { (form.value.lines ||= []).push({ itemName: '', quantity: '1', unit: form.value.salesUnit || '个', unitPrice: '0' }); };
const addTier = () => {
  const tiers = form.value.tiers ||= [];
  if (!tiers.length) tiers.push({ qtyFrom: form.value.moq || '100', qtyTo: '', unitPrice: '' });
  else tiers.push({ qtyFrom: tiers[tiers.length - 1].qtyTo || '', qtyTo: '', unitPrice: '' });
};
const searchItems = async (q: string) => {
  const res = await optionItem({ pageNum: 1, pageSize: 20, itemName: q, status: '0' } as any);
  itemOptions.value = (res.data || []) as any;
};
const onItemChange = (row: OdmSalesProductLineVO, itemId: any) => {
  const it = itemOptions.value.find((x) => String(x.itemId) === String(itemId));
  if (it) {
    if (!row.itemName) row.itemName = it.itemName;
    if (!row.unit && it.unit) row.unit = it.unit;
  }
};
const onTaskChange = (taskId: any) => {
  const t = taskOptions.value.find((x) => String(x.taskId) === String(taskId));
  if (t?.currency) form.value.currency = t.currency;
};
const loadDetail = async () => {
  loading.value = true;
  try {
    const res = await optionOdmTask();
    taskOptions.value = res.data || [];
    await searchItems('');
    if (isCreate.value) {
      form.value = { productName: '', salesUnit: '个', moq: '100', currency: 'USD', lines: [], tiers: [] } as any;
      if (route.query.taskId) {
        form.value.taskId = route.query.taskId as any;
        onTaskChange(form.value.taskId);
      }
      if (!form.value.lines?.length) addLine();
      if (!form.value.tiers?.length) addTier();
    } else {
      const data = (await getOdmSalesProduct(productId.value)).data || ({} as OdmSalesProductVO);
      form.value = { ...data, lines: data.lines || [], tiers: data.tiers || [] } as any;
    }
  } finally { loading.value = false; }
};
const save = () => {
  formRef.value?.validate(async (ok: boolean) => {
    if (!ok) return;
    saving.value = true;
    try {
      const payload: OdmSalesProductForm = {
        productId: form.value.productId,
        productName: form.value.productName,
        taskId: form.value.taskId,
        moq: form.value.moq,
        salesUnit: form.value.salesUnit,
        currency: form.value.currency,
        remark: form.value.remark,
        lines: (form.value.lines || []).map((l, i) => ({ ...l, lineNo: i + 1, qtyTo: undefined, baseItemId: l.baseItemId || undefined })),
        tiers: (form.value.tiers || []).map((t) => ({ ...t, qtyTo: t.qtyTo === '' || t.qtyTo == null ? null : t.qtyTo }))
      };
      if (form.value.productId) {
        await updateOdmSalesProduct(payload);
        proxy?.$modal.msgSuccess('保存成功');
        await loadDetail();
      } else {
        await addOdmSalesProduct(payload);
        proxy?.$modal.msgSuccess('保存成功');
        router.replace(odmNav.salesProductList);
      }
    } finally { saving.value = false; }
  });
};
const handleCopy = async () => {
  if (!form.value.productId) return;
  await proxy?.$modal.confirm('确认复制为新的有效版本？当前有效版本将变为历史版本。');
  const res = await copyOdmSalesProduct(form.value.productId);
  proxy?.$modal.msgSuccess('已复制为新版本');
  if (res.data?.productId) router.replace(odmNav.salesProductDetail(res.data.productId));
};
const goBack = () => { router.push(odmNav.salesProductList); };
onMounted(loadDetail);
const boundProductPath = route.path;
const boundProductId = String(route.params.productId ?? '');
watch(() => route.params.productId, id => {
  if (route.path !== boundProductPath) return;
  const next = String(id ?? '');
  if (!next || next === boundProductId) return;
  loadDetail();
});
</script>
