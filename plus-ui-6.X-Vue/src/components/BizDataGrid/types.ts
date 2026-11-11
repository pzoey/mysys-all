export type GridTextOperator = 'contains' | 'eq';

export interface GridFilterOption {
  label: string;
  value: string | number;
}

export interface GridFilterCondition {
  id: string;
  field: string;
  fieldLabel: string;
  operator: string;
  value: unknown;
  displayValue: string;
}

export interface GridSortState {
  field: string;
  order: 'asc' | 'desc';
}

export interface GridQueryState {
  pageNum: number;
  pageSize: number;
  keyword?: string;
  filters: GridFilterCondition[];
  sort?: GridSortState;
}

export interface BizGridColumn {
  field: string;
  title: string;
  width?: number | string;
  minWidth?: number | string;
  align?: 'left' | 'center' | 'right';
  fixed?: 'left' | 'right';
  sortable?: boolean;
  /** 传给后端白名单的排序字段，默认 field */
  sortField?: string;
  showOverflow?: boolean | 'tooltip';
  filterable?: boolean;
  /** 筛选条件使用的字段。展示列和查询字段不一致时使用，例如客户名称列按 customerId 筛选 */
  filterField?: string;
  filterType?: 'text' | 'enum' | 'remote';
  /**
   * enum 默认多选。后端只支持单个等值时设为 false。
   */
  multiple?: boolean;
  operators?: GridTextOperator[];
  options?: GridFilterOption[];
  slot?: string;
}

export interface GridQueryPayload extends GridQueryState {
  requestId: number;
}
