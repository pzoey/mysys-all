package org.dromara.odm.util;

import java.util.LinkedHashMap;
import java.util.Map;

/** 组装落入 sys_oper_log.oper_param 的业务审计 JSON（V1.2 §12）。 */
public final class OdmAudit {
    private OdmAudit() {}

    public static void fill(Map<String, Object> body, String bizType, Long bizId, String action,
                            Object before, Object after) {
        if (body == null) return;
        body.put("bizType", bizType);
        body.put("bizId", bizId);
        body.put("action", action);
        body.put("before", before);
        body.put("after", after);
    }

    public static Map<String, Object> statusPair(String field, Object oldVal, Object newVal) {
        Map<String, Object> before = new LinkedHashMap<>();
        Map<String, Object> after = new LinkedHashMap<>();
        before.put(field, oldVal);
        after.put(field, newVal);
        Map<String, Object> wrap = new LinkedHashMap<>();
        wrap.put("before", before);
        wrap.put("after", after);
        return wrap;
    }
}
