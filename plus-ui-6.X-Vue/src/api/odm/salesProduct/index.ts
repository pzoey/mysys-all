import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { OdmSalesProductForm, OdmSalesProductQuery, OdmSalesProductVO } from './types';

export function listOdmSalesProduct(query: OdmSalesProductQuery): AxiosPromise<PageResult<OdmSalesProductVO>> {
  return request({ url: '/odm/salesProduct/list', method: 'get', params: query });
}
export function listOdmSalesProductByTask(taskId: string | number): AxiosPromise<OdmSalesProductVO[]> {
  return request({ url: '/odm/salesProduct/byTask/' + taskId, method: 'get' });
}
export function getOdmSalesProduct(id: string | number): AxiosPromise<OdmSalesProductVO> {
  return request({ url: '/odm/salesProduct/' + id, method: 'get' });
}
export function addOdmSalesProduct(data: OdmSalesProductForm) {
  return request({ url: '/odm/salesProduct', method: 'post', data });
}
export function updateOdmSalesProduct(data: OdmSalesProductForm) {
  return request({ url: '/odm/salesProduct', method: 'put', data });
}
export function copyOdmSalesProduct(id: string | number): AxiosPromise<OdmSalesProductVO> {
  return request({ url: '/odm/salesProduct/' + id + '/copy', method: 'post' });
}
export function delOdmSalesProduct(id: string | number | Array<string | number>) {
  return request({ url: '/odm/salesProduct/' + id, method: 'delete' });
}
