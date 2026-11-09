import request from '@/utils/request';

export function getWorkflowBind(flowCode: string) {
  return request({ url: `/metabiz/workflow/bind/${flowCode}`, method: 'get' });
}
export function listWorkflowBindsByApi(apiCode: string) {
  return request({ url: `/metabiz/workflow/bindsByApi/${apiCode}`, method: 'get' });
}
export function saveWorkflowBind(data: any) {
  return request({ url: '/metabiz/workflow/bind', method: 'post', data });
}
export function enableWorkflowBind(flowCode: string, enabled: boolean) {
  return request({ url: `/metabiz/workflow/bind/${flowCode}/enable`, method: 'post', params: { enabled } });
}
export function syncWorkflowFormPath(flowCode: string, definitionId?: string | number) {
  return request({ url: '/metabiz/workflow/syncFormPath', method: 'post', params: { flowCode, definitionId } });
}
export function listWorkflowApiCodes() {
  return request({ url: '/metabiz/workflow/apiCodes', method: 'get' });
}
export function getWorkflowBindMeta(apiCode: string) {
  return request({ url: `/metabiz/workflow/bindMeta/${apiCode}`, method: 'get' });
}
export function getApproveContext(businessId: string, flowCode?: string) {
  return request({ url: '/metabiz/workflow/approve/context', method: 'get', params: { businessId, flowCode } });
}
export function patchApproveFields(data: { businessId: string; flowCode: string; values: Record<string, any> }) {
  return request({ url: '/metabiz/workflow/approve/patch', method: 'post', data });
}
