/**
 * 常驻页签上限。KeepAlive 的 max 与页签数量使用同一个常量，
 * 避免 LRU 淘汰仍然打开的页面。
 */
export const TAGS_VIEW_MAX = 15;

export const TAGS_VIEW_LIMIT_MESSAGE = '当前常驻页签已达到上限，请先关闭不需要的页签';

export interface CacheRouteLike {
  name?: string | symbol | null;
  path: string;
  fullPath?: string;
  params?: Record<string, unknown>;
  meta?: {
    noCache?: boolean;
    link?: unknown;
    affix?: boolean;
  };
}

/**
 * KeepAlive include 匹配的是路由组件 name。
 * 动态路由由 createCustomNameComponent 写成后台 route.name，因此缓存名单也使用 route.name。
 */
export const resolveCacheName = (view: CacheRouteLike) => {
  if (view.name != null && String(view.name) !== '') {
    return String(view.name);
  }
  return view.path;
};

/**
 * 可缓存页面使用 path：同一列表不因查询串重建；详情 path 含业务主键。
 * 不缓存页面在 AppMain 中改用 fullPath，避免不同记录共用一个未缓存实例。
 */
export const resolveCacheKey = (view: CacheRouteLike) => {
  return view.path || '/';
};

export const isCacheableRoute = (view: CacheRouteLike) => {
  if (!view.name) {
    return false;
  }
  if (view.meta?.noCache || view.meta?.link) {
    return false;
  }
  return true;
};
