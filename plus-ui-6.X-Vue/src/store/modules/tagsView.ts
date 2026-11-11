import type { LocationQuery, RouteLocationNormalized, RouteMeta } from 'vue-router';
import { defineStore } from 'pinia';
import { ref } from 'vue';
import { clearAllGridWorkspaces, clearGridWorkspace } from '@/utils/gridWorkspace';
import { isCacheableRoute, resolveCacheName, TAGS_VIEW_MAX } from '@/utils/tagsViewCache';
import { useSettingsStore } from './settings';

const PERSIST_KEY = 'tags-view-visited';

type PersistedTagView = {
  path: string;
  fullPath?: string;
  name?: string | symbol | null;
  title?: string;
  query?: LocationQuery;
  meta?: RouteMeta;
};

type TagView = RouteLocationNormalized & {
  title?: string;
};

const isPersistEnabled = () => {
  return useSettingsStore().tagsViewPersist;
};

const normalizeVisitedView = (view: RouteLocationNormalized): TagView => {
  return Object.assign({}, view, {
    title: view.meta?.title || 'no-name'
  });
};

const plainMeta = (meta?: RouteMeta): RouteMeta | undefined => {
  if (!meta) {
    return undefined;
  }
  const link = meta.link;
  return {
    title: typeof meta.title === 'string' ? meta.title : undefined,
    icon: typeof meta.icon === 'string' ? meta.icon : undefined,
    affix: meta.affix === true,
    noCache: meta.noCache === true,
    link: typeof link === 'string' ? link : undefined,
    activeMenu: typeof meta.activeMenu === 'string' ? meta.activeMenu : undefined
  };
};

const saveVisitedViews = (views: any[]) => {
  if (!isPersistEnabled()) {
    return;
  }

  const payload: PersistedTagView[] = (views as TagView[])
    .filter(view => !view.meta?.affix)
    .map(view => ({
      path: view.path,
      fullPath: view.fullPath,
      name: typeof view.name === 'string' ? view.name : view.name != null ? String(view.name) : undefined,
      title: (view as any).title || view.meta?.title || 'no-name',
      query: view.query,
      meta: plainMeta(view.meta)
    }));

  try {
    localStorage.setItem(PERSIST_KEY, JSON.stringify(payload));
  } catch {
    // 配额不足时放弃写入，不打断导航。
  }
};

const loadVisitedViews = (): PersistedTagView[] => {
  const cache = localStorage.getItem(PERSIST_KEY);
  if (!cache) {
    return [];
  }

  try {
    return JSON.parse(cache) as PersistedTagView[];
  } catch {
    localStorage.removeItem(PERSIST_KEY);
    return [];
  }
};

const clearVisitedViews = () => {
  localStorage.removeItem(PERSIST_KEY);
};

export const useTagsViewStore = defineStore('tagsView', () => {
  const visitedViews = ref<TagView[]>([]);
  const cachedViews = ref<string[]>([]);
  const iframeViews = ref<TagView[]>([]);

  const releaseClosedWorkspaces = (previousPaths: string[]) => {
    const alive = new Set(visitedViews.value.map(view => view.path));
    previousPaths.forEach(path => {
      if (!alive.has(path)) {
        clearGridWorkspace(path);
      }
    });
  };

  const getVisitedViews = (): TagView[] => {
    return visitedViews.value as TagView[];
  };
  const getIframeViews = (): TagView[] => {
    return iframeViews.value as TagView[];
  };
  const getCachedViews = (): string[] => {
    return cachedViews.value;
  };

  const willAccept = (view: RouteLocationNormalized) => {
    if (!view?.name) {
      return true;
    }
    if (visitedViews.value.some((item: RouteLocationNormalized) => item.path === view.path)) {
      return true;
    }
    if (view.meta?.affix) {
      return true;
    }
    return visitedViews.value.length < TAGS_VIEW_MAX;
  };

  const addView = (view: RouteLocationNormalized) => {
    if (!view?.name) {
      return true;
    }
    if (!willAccept(view)) {
      return false;
    }
    addVisitedView(view);
    addCachedView(view);
    return true;
  };

  const addIframeView = (view: RouteLocationNormalized): void => {
    if (iframeViews.value.some((v: RouteLocationNormalized) => v.path === view.path)) return;
    iframeViews.value.push(normalizeVisitedView(view) as RouteLocationNormalized);
  };

  const delIframeView = (view: RouteLocationNormalized): Promise<RouteLocationNormalized[]> => {
    return new Promise(resolve => {
      iframeViews.value = iframeViews.value.filter((item: RouteLocationNormalized) => item.path !== view.path);
      resolve(iframeViews.value.slice() as RouteLocationNormalized[]);
    });
  };

  const addVisitedView = (view: RouteLocationNormalized): void => {
    const existing = visitedViews.value.find(item => item.path === view.path);
    if (existing) {
      const liveName = view.name;
      if (liveName != null && existing.name !== liveName) {
        existing.name = liveName;
        existing.fullPath = view.fullPath;
        existing.query = view.query;
        existing.meta = { ...existing.meta, ...plainMeta(view.meta) };
        (existing as TagView).title = (view.meta?.title as string) || (existing as TagView).title;
        saveVisitedViews(visitedViews.value);
        rebuildCachedViews();
      }
      return;
    }
    visitedViews.value.push(normalizeVisitedView(view));
    saveVisitedViews(visitedViews.value);
  };

  const addAffixView = (view: RouteLocationNormalized): void => {
    if (visitedViews.value.some((v: RouteLocationNormalized) => v.path === view.path)) {
      addCachedView(view);
      return;
    }
    const insertIndex = visitedViews.value.findIndex(item => !item.meta?.affix);
    const normalizedView = normalizeVisitedView(view);
    if (insertIndex === -1) {
      visitedViews.value.push(normalizedView);
    } else {
      visitedViews.value.splice(insertIndex, 0, normalizedView);
    }
    addCachedView(view);
  };

  const loadPersistedViews = (normalize?: (view: PersistedTagView) => PersistedTagView | null): void => {
    loadVisitedViews().forEach(raw => {
      const view = normalize ? normalize(raw) : raw;
      if (!view?.path || visitedViews.value.some(item => item.path === view.path)) {
        return;
      }

      visitedViews.value.push({
        hash: '',
        matched: [],
        params: {},
        redirectedFrom: undefined,
        path: view.path,
        fullPath: view.fullPath || view.path,
        query: view.query || {},
        name: view.name || undefined,
        meta: view.meta || {},
        title: view.title || view.meta?.title || 'no-name'
      } as TagView);
    });
  };

  /**
   * 只在恢复持久化页签时收缩到上限，保留固定页签、当前页和较新的页签。
   * 用户主动打开新页签时不允许走这里，避免静默关掉仍在使用的页面。
   */
  const enforceCapacity = (keepPath?: string) => {
    const affix = visitedViews.value.filter(view => view.meta?.affix);
    const rest = visitedViews.value.filter(view => !view.meta?.affix);
    const keep = keepPath ? rest.filter(view => view.path === keepPath) : [];
    const others = rest.filter(view => view.path !== keepPath);
    const reserve = keepPath && keep.length === 0 ? 1 : 0;
    const room = Math.max(TAGS_VIEW_MAX - affix.length - keep.length - reserve, 0);
    const keptOthers = room > 0 ? others.slice(-room) : [];
    const next = [...affix, ...keptOthers, ...keep];
    if (next.length !== visitedViews.value.length) {
      const previousPaths = visitedViews.value.map(view => view.path);
      visitedViews.value = next;
      saveVisitedViews(visitedViews.value);
      releaseClosedWorkspaces(previousPaths);
    }
    rebuildCachedViews();
  };

  const rebuildCachedViews = () => {
    const names: string[] = [];
    visitedViews.value.forEach(view => {
      if (!isCacheableRoute(view)) {
        return;
      }
      const cacheName = resolveCacheName(view);
      if (!names.includes(cacheName)) {
        names.push(cacheName);
      }
    });
    cachedViews.value = names;
  };

  const removeIframeByPath = (path?: string) => {
    if (!path) {
      return;
    }
    iframeViews.value = iframeViews.value.filter(item => item.path !== path);
  };

  const retainIframes = () => {
    const paths = new Set(visitedViews.value.map(view => view.path));
    iframeViews.value = iframeViews.value.filter(item => paths.has(item.path));
  };

  const delView = (
    view: RouteLocationNormalized
  ): Promise<{
    visitedViews: RouteLocationNormalized[];
    cachedViews: string[];
  }> => {
    return new Promise(resolve => {
      delVisitedView(view);
      removeIframeByPath(view.path);
      rebuildCachedViews();
      resolve({
        visitedViews: visitedViews.value.slice() as RouteLocationNormalized[],
        cachedViews: [...cachedViews.value]
      });
    });
  };

  const delVisitedView = (view: RouteLocationNormalized): Promise<RouteLocationNormalized[]> => {
    return new Promise(resolve => {
      const previousPaths = visitedViews.value.map(item => item.path);
      for (const [i, v] of visitedViews.value.entries()) {
        if (v.path === view.path) {
          visitedViews.value.splice(i, 1);
          break;
        }
      }
      saveVisitedViews(visitedViews.value);
      releaseClosedWorkspaces(previousPaths);
      resolve(visitedViews.value.slice() as RouteLocationNormalized[]);
    });
  };

  const delCachedView = (view?: RouteLocationNormalized): Promise<string[]> => {
    return new Promise(resolve => {
      if (!view) {
        cachedViews.value = [];
        resolve([]);
        return;
      }
      const cacheName = resolveCacheName(view);
      cachedViews.value = cachedViews.value.filter(name => name !== cacheName);
      resolve([...cachedViews.value]);
    });
  };

  const delOthersViews = (
    view: RouteLocationNormalized
  ): Promise<{
    visitedViews: RouteLocationNormalized[];
    cachedViews: string[];
  }> => {
    return new Promise(resolve => {
      delOthersVisitedViews(view);
      retainIframes();
      rebuildCachedViews();
      resolve({
        visitedViews: visitedViews.value.slice() as RouteLocationNormalized[],
        cachedViews: [...cachedViews.value]
      });
    });
  };

  const delOthersVisitedViews = (view: RouteLocationNormalized): Promise<RouteLocationNormalized[]> => {
    return new Promise(resolve => {
      const previousPaths = visitedViews.value.map(item => item.path);
      visitedViews.value = visitedViews.value.filter((v: RouteLocationNormalized) => {
        return v.meta?.affix || v.path === view.path;
      });
      saveVisitedViews(visitedViews.value);
      releaseClosedWorkspaces(previousPaths);
      resolve(visitedViews.value.slice() as RouteLocationNormalized[]);
    });
  };

  const delAllViews = (): Promise<{
    visitedViews: RouteLocationNormalized[];
    cachedViews: string[];
  }> => {
    return new Promise(resolve => {
      delAllVisitedViews();
      iframeViews.value = [];
      rebuildCachedViews();
      resolve({
        visitedViews: visitedViews.value.slice() as RouteLocationNormalized[],
        cachedViews: [...cachedViews.value]
      });
    });
  };

  const delAllVisitedViews = (): Promise<RouteLocationNormalized[]> => {
    return new Promise(resolve => {
      const previousPaths = visitedViews.value.map(item => item.path);
      visitedViews.value = visitedViews.value.filter((tag: RouteLocationNormalized) => tag.meta?.affix);
      clearVisitedViews();
      releaseClosedWorkspaces(previousPaths);
      resolve(visitedViews.value.slice() as RouteLocationNormalized[]);
    });
  };

  const delAllCachedViews = (): Promise<string[]> => {
    return new Promise(resolve => {
      cachedViews.value = [];
      resolve([...cachedViews.value]);
    });
  };

  const updateVisitedView = (view: RouteLocationNormalized): void => {
    for (let v of visitedViews.value) {
      if (v.path === view.path) {
        v = Object.assign(v, view);
        break;
      }
    }
    saveVisitedViews(visitedViews.value);
    rebuildCachedViews();
  };

  const delRightTags = (view: RouteLocationNormalized): Promise<RouteLocationNormalized[]> => {
    return new Promise(resolve => {
      const index = visitedViews.value.findIndex((v: RouteLocationNormalized) => v.path === view.path);
      if (index === -1) {
        resolve(visitedViews.value.slice() as RouteLocationNormalized[]);
        return;
      }
      const previousPaths = visitedViews.value.map(item => item.path);
      visitedViews.value = visitedViews.value.filter((item: RouteLocationNormalized, idx: number) => {
        return idx <= index || !!item.meta?.affix;
      });
      retainIframes();
      rebuildCachedViews();
      saveVisitedViews(visitedViews.value);
      releaseClosedWorkspaces(previousPaths);
      resolve(visitedViews.value.slice() as RouteLocationNormalized[]);
    });
  };

  const delLeftTags = (view: RouteLocationNormalized): Promise<RouteLocationNormalized[]> => {
    return new Promise(resolve => {
      const index = visitedViews.value.findIndex((v: RouteLocationNormalized) => v.path === view.path);
      if (index === -1) {
        resolve(visitedViews.value.slice() as RouteLocationNormalized[]);
        return;
      }
      const previousPaths = visitedViews.value.map(item => item.path);
      visitedViews.value = visitedViews.value.filter((item: RouteLocationNormalized, idx: number) => {
        return idx >= index || !!item.meta?.affix;
      });
      retainIframes();
      rebuildCachedViews();
      saveVisitedViews(visitedViews.value);
      releaseClosedWorkspaces(previousPaths);
      resolve(visitedViews.value.slice() as RouteLocationNormalized[]);
    });
  };

  const addCachedView = (view: RouteLocationNormalized): void => {
    if (!isCacheableRoute(view)) {
      return;
    }
    const cacheName = resolveCacheName(view);
    if (!cacheName || cachedViews.value.includes(cacheName)) {
      return;
    }
    cachedViews.value.push(cacheName);
  };

  const resetSession = () => {
    visitedViews.value = [];
    cachedViews.value = [];
    iframeViews.value = [];
    clearVisitedViews();
    clearAllGridWorkspaces();
  };

  return {
    visitedViews,
    cachedViews,
    iframeViews,

    getVisitedViews,
    getIframeViews,
    getCachedViews,

    addVisitedView,
    addAffixView,
    addCachedView,
    delVisitedView,
    delCachedView,
    updateVisitedView,
    willAccept,
    addView,
    enforceCapacity,
    resetSession,
    delView,
    delAllViews,
    delAllVisitedViews,
    delAllCachedViews,
    delOthersViews,
    delRightTags,
    delLeftTags,
    addIframeView,
    delIframeView,
    loadPersistedViews
  };
});
