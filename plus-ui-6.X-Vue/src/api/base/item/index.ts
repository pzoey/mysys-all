import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { ItemForm, ItemQuery, ItemVO } from './types';

export function listItem(query: ItemQuery): AxiosPromise<PageResult<ItemVO>> {
  return request({ url: '/base/item/list', method: 'get', params: query });
}

export function optionItem(query?: ItemQuery): AxiosPromise<ItemVO[]> {
  return request({ url: '/base/item/optionselect', method: 'get', params: query });
}

export function getItem(itemId: string | number): AxiosPromise<ItemVO> {
  return request({ url: '/base/item/' + itemId, method: 'get' });
}

export function addItem(data: ItemForm) {
  return request({ url: '/base/item', method: 'post', data });
}

export function updateItem(data: ItemForm) {
  return request({ url: '/base/item', method: 'put', data });
}

export function delItem(itemId: string | number | Array<string | number>) {
  return request({ url: '/base/item/' + itemId, method: 'delete' });
}
