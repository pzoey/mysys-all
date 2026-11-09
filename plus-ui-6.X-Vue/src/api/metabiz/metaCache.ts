import { getMeta } from './index';
import type { MetaDef } from './types';

/** 进程内已发布元数据缓存 + 同 apiCode inflight 去重 */
const cache = new Map<string, MetaDef>();
const inflight = new Map<string, Promise<MetaDef>>();

export function peekMetaCache(apiCode: string): MetaDef | undefined {
  return cache.get(apiCode);
}

export function invalidateMetaCache(apiCode?: string) {
  if (!apiCode) {
    cache.clear();
    inflight.clear();
    return;
  }
  cache.delete(apiCode);
  inflight.delete(apiCode);
}

export async function getMetaCached(apiCode: string, force = false): Promise<MetaDef> {
  if (!apiCode) throw new Error('apiCode required');
  if (!force) {
    const hit = cache.get(apiCode);
    // 二期布局缺失的旧缓存强制刷新一次
    if (hit && hit.views && Object.keys(hit.views).length) return hit;
    if (hit && !hit.views) cache.delete(apiCode);
    else if (hit) return hit;
    const pending = inflight.get(apiCode);
    if (pending) return pending;
  } else {
    cache.delete(apiCode);
  }
  const req = getMeta(apiCode)
    .then((res) => {
      const data = res.data as MetaDef;
      cache.set(apiCode, data);
      return data;
    })
    .finally(() => {
      inflight.delete(apiCode);
    });
  inflight.set(apiCode, req);
  return req;
}
