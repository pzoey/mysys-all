import { defineAsyncComponent, type Component } from 'vue';

/**
 * 前端扩展点：按 widget / slot key 注册，禁止在壳内按 apiCode 分支。
 * 例：meta 字段 widget = "slot:itemAlbum" → key = itemAlbum
 */
const registry: Record<string, Component> = {
  itemAlbum: defineAsyncComponent(() => import('./slots/ItemAlbumSlot.vue'))
};

export function resolveMetaSlot(widget?: string): Component | undefined {
  if (!widget) return undefined;
  const key = widget.startsWith('slot:') ? widget.slice(5) : widget;
  return registry[key];
}

export function registerMetaSlot(key: string, comp: Component) {
  registry[key] = comp;
}
