export interface OdmCountryVO extends BaseEntity {
  countryId: string | number;
  countryCode: string;
  countryName: string;
  countryNameEn?: string;
  phoneCode?: string;
  orderNum?: number;
  status: string;
  remark?: string;
}
export interface OdmCountryQuery extends PageQuery {
  countryId?: string | number;
  countryCode?: string;
  /** eq 等于，like 或空为包含 */
  countryCodeMatch?: 'eq' | 'like';
  countryName?: string;
  /** eq 等于，like 或空为包含 */
  countryNameMatch?: 'eq' | 'like';
  status?: string;
  /** 状态多选，逗号分隔，仅允许 0/1 */
  statuses?: string;
  /** 编码、名称、英文名的包含搜索 */
  keyword?: string;
}
export interface OdmCountryForm {
  countryId?: string | number;
  countryCode: string;
  countryName: string;
  countryNameEn?: string;
  phoneCode?: string;
  orderNum?: number;
  status: string;
  remark?: string;
}
