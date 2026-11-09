import request from '@/utils/request';

export function getMeta(apiCode: string) {
  return request({ url: `/metabiz/${apiCode}/meta`, method: 'get' });
}
export function queryMeta(apiCode: string, data: any) {
  // 查询体走 POST，但不是「提交」；关闭防重复提交，避免菜单切换/快速刷新被误伤
  return request({
    url: `/metabiz/${apiCode}/query`,
    method: 'post',
    data,
    headers: { repeatSubmit: false }
  });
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
