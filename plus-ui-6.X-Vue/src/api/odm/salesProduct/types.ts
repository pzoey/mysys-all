export interface OdmSalesProductLineVO {
  lineId?: string | number;
  productId?: string | number;
  lineNo?: number;
  itemName: string;
  baseItemId?: string | number;
  quantity?: number | string;
  unit?: string;
  unitPrice?: number | string;
  lineAmount?: number | string;
  remark?: string;
}

export interface OdmSalesProductTierVO {
  tierId?: string | number;
  productId?: string | number;
  qtyFrom?: number | string;
  qtyTo?: number | string | null;
  unitPrice?: number | string;
  remark?: string;
}

export interface OdmSalesProductVO extends BaseEntity {
  productId: string | number;
  productCode?: string;
  productName: string;
  taskId: string | number;
  taskCode?: string;
  taskName?: string;
  projectId?: string | number;
  projectCode?: string;
  projectName?: string;
  versionNo?: number;
  isEffective?: string;
  moq?: number | string;
  salesUnit?: string;
  composePrice?: number | string;
  currency?: string;
  sourceProductId?: string | number;
  remark?: string;
  referenced?: boolean;
  lines?: OdmSalesProductLineVO[];
  tiers?: OdmSalesProductTierVO[];
}

export interface OdmSalesProductQuery extends PageQuery {
  taskId?: string | number;
  projectId?: string | number;
  productCode?: string;
  productName?: string;
  isEffective?: string;
}

export interface OdmSalesProductForm {
  productId?: string | number;
  productCode?: string;
  productName: string;
  taskId?: string | number;
  moq?: number | string;
  salesUnit?: string;
  currency?: string;
  remark?: string;
  lines?: OdmSalesProductLineVO[];
  tiers?: OdmSalesProductTierVO[];
}
