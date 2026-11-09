export interface BomVO extends BaseEntity {
  bomId: string | number;
  parentItemId: string | number;
  parentItemCode?: string;
  parentItemName?: string;
  childItemId: string | number;
  childItemCode?: string;
  childItemName?: string;
  quantity: number;
  unit?: string;
  orderNum?: number;
  status: string;
  remark?: string;
}

export interface BomQuery extends PageQuery {
  parentItemId?: string | number;
  childItemId?: string | number;
  status?: string;
}

export interface BomForm {
  bomId?: string | number;
  parentItemId?: string | number;
  childItemId?: string | number;
  quantity: number | string;
  unit?: string;
  orderNum?: number;
  status: string;
  remark?: string;
}
