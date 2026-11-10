import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { OdmCustomerForm, OdmCustomerQuery, OdmCustomerVO } from './types';

export function listOdmCustomer(query: OdmCustomerQuery): AxiosPromise<PageResult<OdmCustomerVO>> {
  return request({ url: '/odm/customer/list', method: 'get', params: query });
}
export function optionOdmCustomer(): AxiosPromise<OdmCustomerVO[]> {
  return request({ url: '/odm/customer/optionselect', method: 'get' });
}
export function getOdmCustomer(id: string | number): AxiosPromise<OdmCustomerVO> {
  return request({ url: '/odm/customer/' + id, method: 'get' });
}
export function addOdmCustomer(data: OdmCustomerForm) {
  return request({ url: '/odm/customer', method: 'post', data });
}
export function updateOdmCustomer(data: OdmCustomerForm) {
  return request({ url: '/odm/customer', method: 'put', data });
}
export function delOdmCustomer(id: string | number | Array<string | number>) {
  return request({ url: '/odm/customer/' + id, method: 'delete' });
}
