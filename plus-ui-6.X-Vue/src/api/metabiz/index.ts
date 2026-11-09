import request from '@/utils/request';

export function getMeta(apiCode: string) {
  return request({ url: `/metabiz/${apiCode}/meta`, method: 'get' });
}
export function queryMeta(apiCode: string, data: any) {
  return request({ url: `/metabiz/${apiCode}/query`, method: 'post', data });
}
export function getMetaRow(apiCode: string, id: string | number) {
  return request({ url: `/metabiz/${apiCode}/${id}`, method: 'get' });
}
export function createMetaRow(apiCode: string, data: any) {
  return request({ url: `/metabiz/${apiCode}`, method: 'post', data });
}
export function updateMetaRow(apiCode: string, data: any) {
  return request({ url: `/metabiz/${apiCode}`, method: 'put', data });
}
export function delMetaRow(apiCode: string, ids: string | number | Array<string | number>) {
  return request({ url: `/metabiz/${apiCode}/${ids}`, method: 'delete' });
}
export function runMetaAction(apiCode: string, actionCode: string, data?: any) {
  return request({ url: `/metabiz/${apiCode}/action/${actionCode}`, method: 'post', data });
}
