import request from '@/utils/request';

export function listMetaObjects() {
  return request({ url: '/metabiz/admin/objects', method: 'get' });
}
export function listMetaVersions(apiCode: string) {
  return request({ url: `/metabiz/admin/${apiCode}/versions`, method: 'get' });
}
export function loadMetaDraft(apiCode: string) {
  return request({ url: `/metabiz/admin/${apiCode}/draft`, method: 'get' });
}
export function loadMetaVersion(apiCode: string, versionId: string | number) {
  return request({ url: `/metabiz/admin/${apiCode}/version/${versionId}`, method: 'get' });
}
export function ensureMetaDraft(apiCode: string) {
  return request({ url: `/metabiz/admin/${apiCode}/draft`, method: 'post' });
}
export function saveMetaDraft(apiCode: string, data: any) {
  return request({ url: `/metabiz/admin/${apiCode}/draft`, method: 'put', data });
}
export function updateMetaObject(apiCode: string, data: any) {
  return request({ url: `/metabiz/admin/${apiCode}/object`, method: 'put', data });
}
export function publishMeta(apiCode: string) {
  return request({ url: `/metabiz/admin/${apiCode}/publish`, method: 'post' });
}
export function rollbackMeta(apiCode: string, versionId: string | number) {
  return request({ url: `/metabiz/admin/${apiCode}/rollback/${versionId}`, method: 'post' });
}

export function listSchemaPlans(apiCode?: string) {
  return request({ url: '/metabiz/schema/plans', method: 'get', params: { apiCode } });
}
export function getSchemaPlan(planId: string | number) {
  return request({ url: `/metabiz/schema/plans/${planId}`, method: 'get' });
}
export function createSchemaPlan(apiCode: string) {
  return request({ url: '/metabiz/schema/plans', method: 'post', data: { apiCode } });
}
export function confirmSchemaPlan(planId: string | number) {
  return request({ url: `/metabiz/schema/plans/${planId}/confirm`, method: 'post' });
}
export function cancelSchemaPlan(planId: string | number) {
  return request({ url: `/metabiz/schema/plans/${planId}/cancel`, method: 'post' });
}
export function executeSchemaPlan(planId: string | number) {
  return request({ url: `/metabiz/schema/plans/${planId}/execute`, method: 'post' });
}
