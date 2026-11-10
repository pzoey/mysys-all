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

export function availableOdmFollowTypes(taskId: string | number, advance = false) {
  return request({ url: '/odm/follow/availableTypes', method: 'get', params: { taskId, advance } });
}
export function advanceOdmFollow(data: OdmFollowForm) {
  return request({ url: '/odm/follow/advance', method: 'post', data });
}
export function changeOdmFollowExecStatus(followId: string | number, targetStatus: string) {
  return request({ url: `/odm/follow/${followId}/execStatus`, method: 'put', data: { targetStatus } });
}
export function submitOdmFollowAccept(followId: string | number) {
  return request({ url: `/odm/follow/${followId}/submitAccept`, method: 'put', data: {} });
}
export function acceptOdmFollow(followId: string | number, action: 'pass' | 'reject', note?: string) {
  return request({ url: `/odm/follow/${followId}/accept`, method: 'put', data: { action, note } });
}
export function cancelOdmFollow(followId: string | number) {
  return request({ url: `/odm/follow/${followId}/cancel`, method: 'put', data: {} });
}

export function migrateOdmFollowWorkflow() {
  return request({ url: '/odm/follow/migrateWorkflow', method: 'post' });
}
