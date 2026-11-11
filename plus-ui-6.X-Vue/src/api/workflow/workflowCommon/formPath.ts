/**
 * 流程表单路径里的业务主键占位。跟进定义写的是 /odm/follow-detail/:followId。
 * 先替换较长的占位，避免 :id 吃掉 :followId。
 */
export const resolveWorkflowFormPath = (formPath?: string | null, businessId?: string | number | null) => {
  if (!formPath) {
    return '';
  }
  if (businessId == null || String(businessId) === '') {
    return formPath;
  }
  const id = String(businessId);
  return formPath.replace(/:(followId|businessId|id)\b/g, id);
};
