package org.dromara.metabiz.workflow;

import org.dromara.common.core.utils.StringUtils;

/** businessId = apiCode:主键 */
public final class WorkflowBusinessIds {
    private WorkflowBusinessIds() {}
    public static String encode(String apiCode, Object id) {
        return apiCode + ":" + id;
    }
    public static String[] decode(String businessId) {
        if (StringUtils.isBlank(businessId) || !businessId.contains(":")) {
            return null;
        }
        int i = businessId.indexOf(':');
        String api = businessId.substring(0, i);
        String id = businessId.substring(i + 1);
        if (StringUtils.isBlank(api) || StringUtils.isBlank(id)) {
            return null;
        }
        return new String[]{api, id};
    }
}
