export interface OdmCustomerVO extends BaseEntity {
  customerId: string | number;
  customerCode: string;
  customerName: string;
  customerLevel?: string;
  customerStatus?: string;
  parentCustomerId?: string | number;
  ownerUserId?: string | number;
  phone?: string;
  address?: string;
  region?: string;
  currency?: string;
  countryId?: string | number;
  countryName?: string;
  status: string;
  remark?: string;
}
export interface OdmCustomerQuery extends PageQuery {
  customerId?: string | number;
  customerCode?: string;
  customerName?: string;
  countryId?: string | number;
  status?: string;
}
export interface OdmCustomerForm {
  customerId?: string | number;
  customerCode: string;
  customerName: string;
  customerLevel?: string;
  customerStatus?: string;
  parentCustomerId?: string | number;
  ownerUserId?: string | number;
  phone?: string;
  address?: string;
  region?: string;
  currency?: string;
  countryId?: string | number;
  countryName?: string;
  status: string;
  remark?: string;
}
