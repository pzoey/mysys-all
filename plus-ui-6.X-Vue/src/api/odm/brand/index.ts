import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { OdmBrandForm, OdmBrandQuery, OdmBrandVO } from './types';

export function listOdmBrand(query: OdmBrandQuery): AxiosPromise<PageResult<OdmBrandVO>> {
  return request({ url: '/odm/brand/list', method: 'get', params: query });
}
export function optionOdmBrand(customerId?: string | number): AxiosPromise<OdmBrandVO[]> {
  return request({ url: '/odm/brand/optionselect', method: 'get', params: { customerId } });
}
export function getOdmBrand(id: string | number): AxiosPromise<OdmBrandVO> {
  return request({ url: '/odm/brand/' + id, method: 'get' });
}
export function addOdmBrand(data: OdmBrandForm) {
  return request({ url: '/odm/brand', method: 'post', data });
}
export function updateOdmBrand(data: OdmBrandForm) {
  return request({ url: '/odm/brand', method: 'put', data });
}
export function delOdmBrand(id: string | number | Array<string | number>) {
  return request({ url: '/odm/brand/' + id, method: 'delete' });
}
