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
}
export interface MetaAction { actionCode: string; actionName: string; actionType?: string; }
export interface MetaDef {
  apiCode: string;
  objectName: string;
  pkField: string;
  versionNo: number;
  versionId: string;
  fields: MetaField[];
  actions: MetaAction[];
  relations?: any[];
}
