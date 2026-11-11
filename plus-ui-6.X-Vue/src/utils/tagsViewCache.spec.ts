import { describe, expect, it } from 'vitest';
import { TAGS_VIEW_LIMIT_MESSAGE, TAGS_VIEW_MAX } from './tagsViewCache';

describe('常驻页签上限', () => {
  it('上限为 20，超限仍使用原来的提示文案', () => {
    expect(TAGS_VIEW_MAX).toBe(20);
    expect(TAGS_VIEW_LIMIT_MESSAGE).toBe('当前常驻页签已达到上限，请先关闭不需要的页签');
  });
});
