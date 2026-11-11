const LAYOUT_SETTING_KEY = 'layout-setting';

interface StoredLayout {
  tagsViewPersist?: boolean;
  tagsViewPersistChosen?: boolean;
}

/**
 * 旧版本默认 tagsViewPersist 为 false，并且 useStorage 会把这份默认写进 localStorage。
 * 因此“从没打开过开关”和“明确关掉”在已有数据里都是 false，无法区分。
 * 没有 tagsViewPersistChosen 时按产品默认打开；用户之后点保存会写上 chosen，再关掉就保持关闭。
 */
export const migrateStoredTagsViewPersist = (raw: string | null): string | null => {
  if (!raw) {
    return raw;
  }
  let stored: StoredLayout;
  try {
    stored = JSON.parse(raw) as StoredLayout;
  } catch {
    return raw;
  }
  if (!stored || typeof stored !== 'object' || Array.isArray(stored)) {
    return raw;
  }
  if (stored.tagsViewPersistChosen === true || stored.tagsViewPersist === true) {
    return raw;
  }
  stored.tagsViewPersist = true;
  return JSON.stringify(stored);
};

export const applyTagsViewPersistMigration = () => {
  if (typeof localStorage === 'undefined') {
    return;
  }
  const raw = localStorage.getItem(LAYOUT_SETTING_KEY);
  const next = migrateStoredTagsViewPersist(raw);
  if (next && next !== raw) {
    localStorage.setItem(LAYOUT_SETTING_KEY, next);
  }
};
