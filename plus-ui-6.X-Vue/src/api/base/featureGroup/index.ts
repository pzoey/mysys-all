import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { FeatureGroupForm, FeatureGroupQuery, FeatureGroupVO } from './types';

export function listFeatureGroup(query: FeatureGroupQuery): AxiosPromise<PageResult<FeatureGroupVO>> {
  return request({ url: '/base/featureGroup/list', method: 'get', params: query });
}

export function optionFeatureGroup(): AxiosPromise<FeatureGroupVO[]> {
  return request({ url: '/base/featureGroup/optionselect', method: 'get' });
}

export function getFeatureGroup(groupId: string | number): AxiosPromise<FeatureGroupVO> {
  return request({ url: '/base/featureGroup/' + groupId, method: 'get' });
}

export function addFeatureGroup(data: FeatureGroupForm) {
  return request({ url: '/base/featureGroup', method: 'post', data });
}

export function updateFeatureGroup(data: FeatureGroupForm) {
  return request({ url: '/base/featureGroup', method: 'put', data });
}

export function delFeatureGroup(groupId: string | number | Array<string | number>) {
  return request({ url: '/base/featureGroup/' + groupId, method: 'delete' });
}
