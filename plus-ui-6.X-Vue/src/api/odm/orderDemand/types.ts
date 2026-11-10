export interface OdmOrderDemandLineVO {
  lineId?: string | number;
  demandId?: string | number;
  lineNo?: number;
  productId?: string | number;
  productCode?: string;
  productName?: string;
  productVersionNo?: number;
  orderQty?: number | string;
  unit?: string;
  tierQtyFrom?: number | string;
  tierQtyTo?: number | string | null;
  tierUnitPrice?: number | string;
  lineAmount?: number | string;
  remark?: string;
}

export interface OdmOrderDemandVO extends BaseEntity {
  demandId: string | number;
  demandCode?: string;
  taskId: string | number;
  taskCode?: string;
  taskName?: string;
  projectId?: string | number;
  projectCode?: string;
  projectName?: string;
  poNum?: string;
  orderDate?: string;
  requestDeliveryDate?: string;
  totalQty?: number | string;
  totalAmount?: number | string;
  currency?: string;
  remark?: string;
  referenced?: boolean;
  lines?: OdmOrderDemandLineVO[];
}

export interface OdmOrderDemandQuery extends PageQuery {
  taskId?: string | number;
  projectId?: string | number;
  demandCode?: string;
  poNum?: string;
}

export interface OdmOrderDemandForm {
  demandId?: string | number;
  demandCode?: string;
  taskId?: string | number;
  poNum?: string;
  orderDate?: string;
  requestDeliveryDate?: string;
  currency?: string;
  remark?: string;
  lines?: OdmOrderDemandLineVO[];
}
