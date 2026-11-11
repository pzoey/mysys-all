<template>
  <div class="p-2" v-loading="loading">
    <el-card shadow="hover" class="mb-[10px]">
      <div class="flex items-center justify-between mb-3 flex-wrap gap-2">
        <div class="flex items-center gap-2 flex-wrap">
          <el-button icon="Back" @click="goBack">返回</el-button>
          <span class="text-lg font-semibold">{{ form.demandCode || '订单需求' }}</span>
          <el-tag v-if="form.referenced" type="warning">已被跟进引用</el-tag>
        </div>
        <el-button v-hasPermi="[form.demandId ? 'odm:orderDemand:edit' : 'odm:orderDemand:add']" type="primary" :loading="saving" @click="save">保存</el-button>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="所属任务" prop="taskId">
              <div class="flex w-full gap-2">
                <el-select v-model="form.taskId" filterable style="width:100%" :disabled="!!form.demandId" @change="onTaskChange">
                  <el-option v-for="t in taskOptions" :key="t.taskId" :label="`${t.taskCode || t.taskId} / ${t.taskName}`" :value="t.taskId" />
                </el-select>
                <el-button v-if="form.taskId" v-hasPermi="[odmPerm.taskQuery]" link type="primary" @click="router.push(odmNav.taskDetail(form.taskId))">打开任务</el-button>
                <el-button v-if="currentTask?.projectId" v-hasPermi="[odmPerm.projectQuery]" link type="primary" @click="router.push(odmNav.projectDetail(currentTask.projectId))">打开项目</el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="8"><el-form-item label="需求编号"><el-input :model-value="form.demandCode || '保存后由服务端生成'" disabled /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="客户PO" prop="poNum"><el-input v-model="form.poNum" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="下单日期" prop="orderDate"><el-date-picker v-model="form.orderDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="交付日期" prop="requestDeliveryDate"><el-date-picker v-model="form.requestDeliveryDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="币种"><el-input :model-value="form.currency || effectiveProduct?.currency || '-'" disabled /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item></el-col>
        </el-row>
      </el-form>
    </el-card>
    <el-card shadow="hover">
      <template #header>下单明细（按一行录入；数量按销售单位；金额由服务端按所钉版本档价计算）</template>
      <el-form label-width="110px" class="max-w-3xl">
        <el-form-item label="销售商品">
          <div class="flex w-full gap-2">
            <el-input :model-value="productLabel" disabled />
            <el-button v-if="pinnedProduct?.productId" v-hasPermi="[odmPerm.salesProductQuery]" link type="primary" @click="router.push(odmNav.salesProductDetail(pinnedProduct.productId))">打开商品</el-button>
          </div>
        </el-form-item>
        <el-form-item label="版本 / 单位">
          <el-input :model-value="versionLabel" disabled />
        </el-form-item>
        <el-form-item label="起订量"><el-input :model-value="String(pinnedProduct?.moq ?? effectiveProduct?.moq ?? '-')" disabled /></el-form-item>
        <el-form-item label="下单数量" required>
          <el-input v-model="line.orderQty" placeholder="不能低于该版本起订量" />
        </el-form-item>
        <el-form-item label="命中档价">
          <el-input :model-value="tierHint" disabled />
        </el-form-item>
        <el-form-item label="行金额">
          <el-input :model-value="String(line.lineAmount ?? form.totalAmount ?? '-')" disabled />
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>
<script setup lang="ts" name="OdmOrderDemandDetail">
import { odmNav, odmPerm } from '@/views/odm/objectNav';
import { optionOdmTask } from '@/api/odm/task';
import type { OdmTaskVO } from '@/api/odm/task/types';
import { listOdmSalesProductByTask } from '@/api/odm/salesProduct';
import type { OdmSalesProductVO } from '@/api/odm/salesProduct/types';
import { addOdmOrderDemand, getOdmOrderDemand, updateOdmOrderDemand } from '@/api/odm/orderDemand';
import type { OdmOrderDemandForm, OdmOrderDemandLineVO, OdmOrderDemandVO } from '@/api/odm/orderDemand/types';
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute(); const router = useRouter();
const loading = ref(false); const saving = ref(false);
const formRef = ref<ElFormInstance>();
const taskOptions = ref<OdmTaskVO[]>([]);
const products = ref<OdmSalesProductVO[]>([]);
const form = ref<OdmOrderDemandVO & OdmOrderDemandForm>({ poNum: '', lines: [] } as any);
const line = ref<OdmOrderDemandLineVO>({ orderQty: '' });
const rules = { taskId: [{ required: true, message: '所属任务不能为空', trigger: 'change' }] };
const demandId = computed(() => route.params.demandId as string);
const currentTask = computed(() => taskOptions.value.find(item => String(item.taskId) === String(form.value.taskId)));
const isCreate = computed(() => !demandId.value || demandId.value === '0' || demandId.value === 'new');
const effectiveProduct = computed(() => products.value.find((p) => p.isEffective === '1'));
const pinnedProduct = computed(() => {
  if (line.value.productId) return products.value.find((p) => String(p.productId) === String(line.value.productId)) || null;
  return effectiveProduct.value || null;
});
const productLabel = computed(() => {
  const p = pinnedProduct.value;
  if (!p) return '请先选择任务，且该任务需有有效销售商品';
  return `${p.productCode || p.productId} / ${p.productName}`;
});
const versionLabel = computed(() => {
  const p = pinnedProduct.value;
  if (!p) return '-';
  const ver = line.value.productVersionNo || p.versionNo;
  return `V${ver} / ${p.salesUnit || '-'}`;
});
const tierHint = computed(() => {
  if (line.value.tierUnitPrice != null) {
    const to = line.value.tierQtyTo == null || line.value.tierQtyTo === '' ? '及以上' : `[${line.value.tierQtyFrom}, ${line.value.tierQtyTo})`;
    return `${to}，单价 ${line.value.tierUnitPrice}`;
  }
  return '保存时由服务端按该商品版本匹配档价';
});
const loadProducts = async (taskId?: string | number) => {
  products.value = taskId ? ((await listOdmSalesProductByTask(taskId)).data || []) : [];
};
const onTaskChange = async (taskId?: string | number) => {
  await loadProducts(taskId);
  if (!form.value.demandId && effectiveProduct.value) {
    form.value.currency = effectiveProduct.value.currency;
    line.value.productId = effectiveProduct.value.productId;
    line.value.productVersionNo = effectiveProduct.value.versionNo;
    line.value.unit = effectiveProduct.value.salesUnit;
  }
};
const loadDetail = async () => {
  loading.value = true;
  try {
    taskOptions.value = (await optionOdmTask()).data || [];
    if (isCreate.value) {
      form.value = { poNum: '', lines: [] } as any;
      line.value = { orderQty: '' };
      if (route.query.taskId) {
        form.value.taskId = route.query.taskId as any;
        await onTaskChange(form.value.taskId);
      }
    } else {
      const data = (await getOdmOrderDemand(demandId.value)).data || ({} as OdmOrderDemandVO);
      form.value = { ...data };
      line.value = { ...(data.lines?.[0] || { orderQty: data.totalQty }) };
      await loadProducts(form.value.taskId);
    }
  } finally { loading.value = false; }
};
const save = () => {
  formRef.value?.validate(async (ok: boolean) => {
    if (!ok) return;
    if (!line.value.orderQty) { proxy?.$modal.msgError('请填写下单数量'); return; }
    saving.value = true;
    try {
      const payload: OdmOrderDemandForm = {
        demandId: form.value.demandId,
        taskId: form.value.taskId,
        poNum: form.value.poNum,
        orderDate: form.value.orderDate,
        requestDeliveryDate: form.value.requestDeliveryDate,
        remark: form.value.remark,
        lines: [{ ...line.value }]
      };
      if (form.value.demandId) {
        await updateOdmOrderDemand(payload);
        proxy?.$modal.msgSuccess('保存成功');
        await loadDetail();
      } else {
        await addOdmOrderDemand(payload);
        proxy?.$modal.msgSuccess('保存成功');
        router.replace(odmNav.orderDemandList);
      }
    } finally { saving.value = false; }
  });
};
const goBack = () => { router.push(odmNav.orderDemandList); };
onMounted(loadDetail);
const boundDemandPath = route.path;
const boundDemandId = String(route.params.demandId ?? '');
watch(() => route.params.demandId, id => {
  if (route.path !== boundDemandPath) return;
  const next = String(id ?? '');
  if (!next || next === boundDemandId) return;
  loadDetail();
});
</script>
