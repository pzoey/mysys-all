import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { OdmFollowForm, OdmFollowQuery, OdmFollowVO } from './types';
export function listOdmFollow(query: OdmFollowQuery): AxiosPromise<PageResult<OdmFollowVO>> {
  return request({ url: '/odm/follow/list', method: 'get', params: query });
}
export function getOdmFollow(id: string | number): AxiosPromise<OdmFollowVO> {
  return request({ url: '/odm/follow/' + id, method: 'get' });
}
export function addOdmFollow(data: OdmFollowForm) { return request({ url: '/odm/follow', method: 'post', data }); }
export function updateOdmFollow(data: OdmFollowForm) { return request({ url: '/odm/follow', method: 'put', data }); }
export function delOdmFollow(id: string | number | Array<string | number>) { return request({ url: '/odm/follow/' + id, method: 'delete' }); }
