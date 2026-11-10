import request from '@/utils/request';
import type { AxiosPromise } from '@/utils/api-types';

export interface OdmBizPartyVO {
  partyId?: string | number;
  bizType: string;
  bizId: string | number;
  roleType: string;
  userId: string | number;
  userName?: string;
  remark?: string;
}

export function listOdmParty(bizType: string, bizId: string | number): AxiosPromise<OdmBizPartyVO[]> {
  return request({ url: '/odm/party/list', method: 'get', params: { bizType, bizId } });
}
export function addOdmParty(data: OdmBizPartyVO) {
  return request({ url: '/odm/party', method: 'post', data });
}
export function replaceOdmCollaborators(bizType: string, bizId: string | number, userIds: Array<string | number>) {
  return request({ url: '/odm/party/collaborators', method: 'put', data: { bizType, bizId, userIds } });
}
export function delOdmParty(partyIds: string | number | Array<string | number>) {
  return request({ url: '/odm/party/' + partyIds, method: 'delete' });
}
