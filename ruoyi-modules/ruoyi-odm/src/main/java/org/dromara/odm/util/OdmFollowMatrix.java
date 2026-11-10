package org.dromara.odm.util;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 跟进类型矩阵（V1.2 §6）。前后端同一口径：availableTypes。
 * follow_type: 1方案 2报价 3打样 4订单评审
 * business_stage: 1需求沟通 … 7完结
 * task_type: 1新产品 2升级 3翻单
 */
public final class OdmFollowMatrix {

    private OdmFollowMatrix() {
    }

    public static final String TYPE_DESIGN = "1";
    public static final String TYPE_QUOTE = "2";
    public static final String TYPE_SAMPLE = "3";
    public static final String TYPE_ORDER = "4";

    private static final Map<String, String> TYPE_LABEL = new LinkedHashMap<>();
    static {
        TYPE_LABEL.put(TYPE_DESIGN, "方案设计");
        TYPE_LABEL.put(TYPE_QUOTE, "产品报价");
        TYPE_LABEL.put(TYPE_SAMPLE, "产品打样");
        TYPE_LABEL.put(TYPE_ORDER, "订单需求评审");
    }

    public static String labelOf(String followType) {
        return TYPE_LABEL.getOrDefault(followType, followType);
    }

    public static List<Map<String, String>> availableTypes(String businessStage, String taskType,
                                                          boolean pausedOrTerminated,
                                                          boolean advance, String adjustConfig) {
        List<Map<String, String>> list = new ArrayList<>();
        if (pausedOrTerminated) {
            return list;
        }
        int stage = parseStage(businessStage);
        // 生产/完结：普通与特权均不可新建
        if (stage >= 6) {
            return list;
        }
        boolean reorder = "3".equals(taskType);
        Set<String> types;
        if (advance) {
            types = advanceTypes(stage);
        } else {
            types = normalTypes(stage);
        }
        for (String t : TYPE_LABEL.keySet()) {
            if (!types.contains(t)) continue;
            if (reorder && (TYPE_DESIGN.equals(t) || TYPE_SAMPLE.equals(t)) && StringUtils.isBlank(adjustConfig)) {
                // 翻单方案/打样需 adjust_config；列表仍返回但标记 requireAdjust
                Map<String, String> row = baseRow(t);
                row.put("requireAdjust", "Y");
                row.put("disabled", "Y");
                row.put("disableReason", "翻单方案/打样需先填写翻单调整");
                list.add(row);
                continue;
            }
            list.add(baseRow(t));
        }
        return list;
    }

    public static void assertCreatable(String businessStage, String taskType, String followType,
                                       boolean pausedOrTerminated, boolean advance, String adjustConfig) {
        List<Map<String, String>> avail = availableTypes(businessStage, taskType, pausedOrTerminated, advance, adjustConfig);
        boolean ok = avail.stream().anyMatch(m -> followType.equals(m.get("value")) && !"Y".equals(m.get("disabled")));
        if (!ok) {
            throw new ServiceException("当前阶段/任务类型不允许发起该跟进（含生产完结禁开、暂停终止、翻单未填调整、或非特权提前）");
        }
    }

    private static Map<String, String> baseRow(String t) {
        Map<String, String> row = new LinkedHashMap<>();
        row.put("value", t);
        row.put("label", TYPE_LABEL.get(t));
        row.put("requireAdjust", "N");
        row.put("disabled", "N");
        return row;
    }

    private static Set<String> normalTypes(int stage) {
        return switch (stage) {
            case 2 -> Set.of(TYPE_DESIGN);
            case 3 -> Set.of(TYPE_SAMPLE);
            case 4 -> Set.of(TYPE_QUOTE);
            case 5 -> Set.of(TYPE_ORDER);
            default -> Set.of(); // 1 需求沟通不发起
        };
    }

    /** 特权：允许相对当前阶段提前进入尚未到达且非 6/7 禁用的类型 */
    private static Set<String> advanceTypes(int stage) {
        if (stage >= 6) return Set.of();
        // 当前及之后（到 5）矩阵内类型都可提前开；当前阶段正常类型 + 更后阶段类型
        Set<String> set = new java.util.LinkedHashSet<>();
        for (int s = Math.max(stage, 2); s <= 5; s++) {
            set.addAll(normalTypes(s));
        }
        // 若当前已在某阶段，也可开该阶段类型（与 normal 并集）
        set.addAll(normalTypes(stage));
        return set;
    }

    private static int parseStage(String businessStage) {
        try {
            return Integer.parseInt(StringUtils.blankToDefault(businessStage, "1"));
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
