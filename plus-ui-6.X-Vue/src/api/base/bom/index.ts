import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { BomForm, BomQuery, BomVO } from './types';

export function listBom(query: BomQuery): AxiosPromise<PageResult<BomVO>> {
  return request({ url: '/base/bom/list', method: 'get', params: query });
}

export function getBom(bomId: string | number): AxiosPromise<BomVO> {
  return request({ url: '/base/bom/' + bomId, method: 'get' });
}

export function addBom(data: BomForm) {
  return request({ url: '/base/bom', method: 'post', data });
}

export function updateBom(data: BomForm) {
  return request({ url: '/base/bom', method: 'put', data });
}

export function delBom(bomId: string | number | Array<string | number>) {
  return request({ url: '/base/bom/' + bomId, method: 'delete' });
}
