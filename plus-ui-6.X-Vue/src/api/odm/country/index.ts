import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { OdmCountryForm, OdmCountryQuery, OdmCountryVO } from './types';

export function listOdmCountry(query: OdmCountryQuery): AxiosPromise<PageResult<OdmCountryVO>> {
  return request({ url: '/odm/country/list', method: 'get', params: query });
}
export function optionOdmCountry(): AxiosPromise<OdmCountryVO[]> {
  return request({ url: '/odm/country/optionselect', method: 'get' });
}
export function getOdmCountry(id: string | number): AxiosPromise<OdmCountryVO> {
  return request({ url: '/odm/country/' + id, method: 'get' });
}
export function addOdmCountry(data: OdmCountryForm) {
  return request({ url: '/odm/country', method: 'post', data });
}
export function updateOdmCountry(data: OdmCountryForm) {
  return request({ url: '/odm/country', method: 'put', data });
}
export function delOdmCountry(id: string | number | Array<string | number>) {
  return request({ url: '/odm/country/' + id, method: 'delete' });
}
