import { describe, expect, it } from 'vitest';
import { resolveWorkflowFormPath } from './formPath';

describe('流程表单路径', () => {
  it('把跟进占位换成业务主键', () => {
    expect(resolveWorkflowFormPath('/odm/follow-detail/:followId', '88')).toBe('/odm/follow-detail/88');
    expect(resolveWorkflowFormPath('/workflow/leaveEdit/index', '88')).toBe('/workflow/leaveEdit/index');
    expect(resolveWorkflowFormPath('/demo/:id', 15)).toBe('/demo/15');
    expect(resolveWorkflowFormPath('', '88')).toBe('');
  });
});
