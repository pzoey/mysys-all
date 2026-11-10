import request from '@/utils/request';
import type { AxiosPromise } from '@/utils/api-types';

export interface OdmBizFileVO {
  fileId?: string | number;
  bizType: string;
  bizId: string | number;
  ossId: string | number;
  fileNameSnapshot?: string;
  sortNum?: number;
  url?: string;
}

export function listOdmFile(bizType: string, bizId: string | number): AxiosPromise<OdmBizFileVO[]> {
  return request({ url: '/odm/file/list', method: 'get', params: { bizType, bizId } });
}
export function addOdmFile(data: OdmBizFileVO) {
  return request({ url: '/odm/file', method: 'post', data });
}
export function delOdmFile(fileIds: string | number | Array<string | number>) {
  return request({ url: '/odm/file/' + fileIds, method: 'delete' });
}
