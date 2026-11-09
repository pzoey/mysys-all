import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { OdmTaskForm, OdmTaskQuery, OdmTaskVO } from './types';
export function listOdmTask(query: OdmTaskQuery): AxiosPromise<PageResult<OdmTaskVO>> {
  return request({ url: '/odm/task/list', method: 'get', params: query });
}
export function optionOdmTask(query?: OdmTaskQuery): AxiosPromise<OdmTaskVO[]> {
  return request({ url: '/odm/task/optionselect', method: 'get', params: query });
}
export function getOdmTask(id: string | number): AxiosPromise<OdmTaskVO> {
  return request({ url: '/odm/task/' + id, method: 'get' });
}
export function addOdmTask(data: OdmTaskForm) { return request({ url: '/odm/task', method: 'post', data }); }
export function updateOdmTask(data: OdmTaskForm) { return request({ url: '/odm/task', method: 'put', data }); }
export function delOdmTask(id: string | number | Array<string | number>) { return request({ url: '/odm/task/' + id, method: 'delete' }); }
