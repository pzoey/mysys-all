import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { OdmOrderDemandForm, OdmOrderDemandQuery, OdmOrderDemandVO } from './types';

export function listOdmOrderDemand(query: OdmOrderDemandQuery): AxiosPromise<PageResult<OdmOrderDemandVO>> {
  return request({ url: '/odm/orderDemand/list', method: 'get', params: query });
}
export function listOdmOrderDemandByTask(taskId: string | number): AxiosPromise<OdmOrderDemandVO[]> {
  return request({ url: '/odm/orderDemand/byTask/' + taskId, method: 'get' });
}
export function getOdmOrderDemand(id: string | number): AxiosPromise<OdmOrderDemandVO> {
  return request({ url: '/odm/orderDemand/' + id, method: 'get' });
}
export function addOdmOrderDemand(data: OdmOrderDemandForm) {
  return request({ url: '/odm/orderDemand', method: 'post', data });
}
export function updateOdmOrderDemand(data: OdmOrderDemandForm) {
  return request({ url: '/odm/orderDemand', method: 'put', data });
}
export function delOdmOrderDemand(id: string | number | Array<string | number>) {
  return request({ url: '/odm/orderDemand/' + id, method: 'delete' });
}
