import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { OdmProjectForm, OdmProjectQuery, OdmProjectVO } from './types';
export function listOdmProject(query: OdmProjectQuery): AxiosPromise<PageResult<OdmProjectVO>> {
  return request({ url: '/odm/project/list', method: 'get', params: query });
}
export function optionOdmProject(): AxiosPromise<OdmProjectVO[]> {
  return request({ url: '/odm/project/optionselect', method: 'get' });
}
export function getOdmProject(id: string | number): AxiosPromise<OdmProjectVO> {
  return request({ url: '/odm/project/' + id, method: 'get' });
}
export function addOdmProject(data: OdmProjectForm) { return request({ url: '/odm/project', method: 'post', data }); }
export function updateOdmProject(data: OdmProjectForm) { return request({ url: '/odm/project', method: 'put', data }); }
export function delOdmProject(id: string | number | Array<string | number>) { return request({ url: '/odm/project/' + id, method: 'delete' }); }
