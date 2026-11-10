import request from '@/utils/request';
import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';

export interface OdmTodoItemVO {
  itemKind: string;
  bizType: string;
  bizId: string | number;
  title?: string;
  code?: string;
  status?: string;
  statusLabel?: string;
  overdueDays?: number;
  overdueFrozen?: boolean;
  projectId?: string | number;
  projectName?: string;
  taskId?: string | number;
  taskName?: string;
  jumpPath?: string;
}

export function odmTodoSummary() {
  return request({ url: '/odm/todo/summary', method: 'get' });
}
export function listOdmTodo(params: { tab?: string; itemKind?: string; pageNum?: number; pageSize?: number }): AxiosPromise<PageResult<OdmTodoItemVO>> {
  return request({ url: '/odm/todo/list', method: 'get', params });
}
