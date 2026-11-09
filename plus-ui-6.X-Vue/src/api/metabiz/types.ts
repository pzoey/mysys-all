export interface MetaField {
  fieldCode: string;
  fieldLabel: string;
  dataType: string;
  widget: string;
  handlerKey?: string;
  dictType?: string;
  refApiCode?: string;
  refLabelField?: string;
  required?: boolean;
  searchable?: boolean;
  sortable?: boolean;
  listShow?: boolean;
  formShow?: boolean;
  virtual?: boolean;
  defaultValue?: any;
  orderNum?: number;
  extJson?: string;
  readonly?: boolean;
}

export interface MetaAction {
  actionCode: string;
  actionName: string;
  actionType?: string;
  handlerKey?: string;
  permSuffix?: string;
  extJson?: string;
}

export interface MetaLayoutGroup {
  code?: string;
  title?: string;
  fields?: string[];
  /** 字段栅格宽度，key=fieldCode，值同 el-col span */
  fieldSpans?: Record<string, number>;
  /** W1 预留：审批 mode；对象表单布局不使用 */
  fieldModes?: Record<string, 'hidden' | 'readonly' | 'editable'>;
  components?: Array<{ slot: string; field?: string }>;
}

export interface MetaLayoutTab {
  code?: string;
  title?: string;
  groups?: MetaLayoutGroup[];
}

export interface MetaLayoutBlock {
  code?: string;
  title?: string;
  type?: 'tabs' | 'form' | 'relatedList' | string;
  tabs?: MetaLayoutTab[];
  groups?: MetaLayoutGroup[];
  fields?: string[];
  apiCode?: string;
  foreignField?: string;
  localField?: string;
  inlineEdit?: boolean;
  titleField?: string;
}

export interface MetaLayout {
  version?: number;
  blocks?: MetaLayoutBlock[];
  columns?: string[];
}

export interface MetaViewDef {
  viewCode: string;
  viewType: string;
  isDefault?: boolean;
  layout?: MetaLayout | null;
  remark?: string;
  fallbackFromForm?: boolean;
}

export interface MetaDef {
  apiCode: string;
  objectName: string;
  pkField: string;
  versionNo: number;
  versionId: string;
  recordScope?: string;
  fields: MetaField[];
  actions: MetaAction[];
  relations?: any[];
  views?: Record<string, MetaViewDef>;
  /** 运行时按角色解析后的 list/form/detail viewCode */
  resolvedViews?: {
    list?: string | null;
    form?: string | null;
    detail?: string | null;
    detailFallbackFromForm?: boolean;
  };
}
