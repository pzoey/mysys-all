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
  countryCode?: string;
  countryName?: string;
  status?: string;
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
