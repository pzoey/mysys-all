package org.dromara.odm.ltc;

import org.dromara.odm.util.OdmFollowMatrix;
import org.dromara.odm.workflow.OdmFollowWorkflowHelper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * LTC 阶段、状态与业务对象映射。不建表，不驱动流程。
 * 阶段编码以建表注释和现有实体字段为准，供对象导航和跟进流程初始化引用。
 */
public final class OdmLtcObjectMap {

    private OdmLtcObjectMap() {
    }

    /** 项目阶段列：odm_project.project_stage */
    public static final String PROJECT_STAGE_FIELD = "project_stage";
    /** 线索任务阶段列：odm_task.business_stage。编码与项目阶段相同，两列各自保存，互不回写。 */
    public static final String TASK_STAGE_FIELD = "business_stage";

    public static final String STAGE_DEMAND = "1";
    public static final String STAGE_DESIGN = "2";
    public static final String STAGE_SAMPLE = "3";
    public static final String STAGE_QUOTE = "4";
    public static final String STAGE_ORDER = "5";
    public static final String STAGE_PRODUCE = "6";
    public static final String STAGE_DONE = "7";

    public static final String MANAGE_PENDING = "1";
    public static final String MANAGE_RUNNING = "2";
    public static final String MANAGE_PAUSED = "3";
    public static final String MANAGE_FINISHED = "4";
    public static final String MANAGE_TERMINATED = "5";

    public static final String TASK_NEW = "1";
    public static final String TASK_UPGRADE = "2";
    public static final String TASK_REORDER = "3";

    public static final String EXEC_PENDING = "1";
    public static final String EXEC_RUNNING = "2";
    public static final String EXEC_WAIT_ACCEPT = "3";
    public static final String EXEC_ACCEPTING = "4";
    public static final String EXEC_FINISHED = "5";
    /** 代码已使用。一期建表注释只写到 5，未写已取消。 */
    public static final String EXEC_CANCELLED = "6";

    public static final String FOLLOW_FLOW_CODE = OdmFollowWorkflowHelper.FLOW_CODE;
    public static final String FOLLOW_NODE_EXECUTE = OdmFollowWorkflowHelper.NODE_EXECUTE;
    public static final String FOLLOW_NODE_ACCEPT = OdmFollowWorkflowHelper.NODE_ACCEPT;
    public static final String FOLLOW_FORM_PATH = "/odm/follow-detail/:followId";
    public static final String FOLLOW_GRAPH_EXT = "odm-follow-graph:v1";
    public static final String FOLLOW_EXECUTOR_PLACEHOLDER = "${executor}";
    public static final String FOLLOW_ACCEPTOR_PLACEHOLDER = "${acceptor}";

    private static final Map<String, String> STAGES = labels(
        STAGE_DEMAND, "需求沟通",
        STAGE_DESIGN, "方案",
        STAGE_SAMPLE, "打样",
        STAGE_QUOTE, "报价",
        STAGE_ORDER, "下单",
        STAGE_PRODUCE, "生产",
        STAGE_DONE, "完结"
    );

    private static final Map<String, String> MANAGE_STATUSES = labels(
        MANAGE_PENDING, "待启动",
        MANAGE_RUNNING, "进行中",
        MANAGE_PAUSED, "已暂停",
        MANAGE_FINISHED, "已完成",
        MANAGE_TERMINATED, "已终止"
    );

    private static final Map<String, String> TASK_TYPES = labels(
        TASK_NEW, "新产品开发",
        TASK_UPGRADE, "产品升级更新",
        TASK_REORDER, "翻单"
    );

    private static final Map<String, String> EXEC_STATUSES = labels(
        EXEC_PENDING, "待执行",
        EXEC_RUNNING, "执行中",
        EXEC_WAIT_ACCEPT, "待验收",
        EXEC_ACCEPTING, "验收中",
        EXEC_FINISHED, "已完成",
        EXEC_CANCELLED, "已取消"
    );

    public static final List<ObjectLink> OBJECTS = List.of(
        new ObjectLink("country", "国家", "odm_country", "country_id",
            "/odm/country", null, "odm:country:list", "odm:country:query", List.of()),
        new ObjectLink("customer", "客户", "odm_customer", "customer_id",
            "/odm/customer", null, "odm:customer:list", "odm:customer:query", List.of("country")),
        new ObjectLink("brand", "品牌", "odm_brand", "brand_id",
            "/odm/brand", null, "odm:brand:list", "odm:brand:query", List.of("customer")),
        new ObjectLink("project", "项目", "odm_project", "project_id",
            "/odm/project", "/odm/project-detail/:projectId", "odm:project:list", "odm:project:query",
            List.of("customer", "brand", "country")),
        new ObjectLink("task", "线索任务", "odm_task", "task_id",
            "/odm/task", "/odm/task-detail/:taskId", "odm:task:list", "odm:task:query",
            List.of("project", "customer", "brand")),
        new ObjectLink("follow", "跟进", "odm_task_follow", "follow_id",
            "/odm/follow", FOLLOW_FORM_PATH, "odm:follow:list", "odm:follow:query",
            List.of("task", "project", "customer", "salesProduct", "orderDemand")),
        new ObjectLink("salesProduct", "销售商品", "odm_sales_product", "product_id",
            "/odm/sales-product", "/odm/sales-product-detail/:productId", "odm:salesProduct:list", "odm:salesProduct:query",
            List.of("task")),
        new ObjectLink("orderDemand", "订单需求", "odm_order_demand", "demand_id",
            "/odm/order-demand", "/odm/order-demand-detail/:demandId", "odm:orderDemand:list", "odm:orderDemand:query",
            List.of("task", "salesProduct"))
    );

    public static String stageLabel(String code) {
        return STAGES.getOrDefault(code, code);
    }

    public static String manageStatusLabel(String code) {
        return MANAGE_STATUSES.getOrDefault(code, code);
    }

    public static String taskTypeLabel(String code) {
        return TASK_TYPES.getOrDefault(code, code);
    }

    public static String execStatusLabel(String code) {
        return EXEC_STATUSES.getOrDefault(code, code);
    }

    public static Map<String, String> stages() {
        return STAGES;
    }

    public static Map<String, String> manageStatuses() {
        return MANAGE_STATUSES;
    }

    public static Map<String, String> taskTypes() {
        return TASK_TYPES;
    }

    public static Map<String, String> execStatuses() {
        return EXEC_STATUSES;
    }

    public static boolean pausedOrTerminated(String manageStatus) {
        return MANAGE_PAUSED.equals(manageStatus) || MANAGE_TERMINATED.equals(manageStatus);
    }

    /**
     * 当前阶段在普通权限下可新建的跟进类型。口径与 {@link OdmFollowMatrix#availableTypes} 一致。
     */
    public static List<String> normalFollowTypes(String businessStage) {
        List<Map<String, String>> rows = OdmFollowMatrix.availableTypes(businessStage, TASK_NEW, false, false, null);
        List<String> types = new ArrayList<>();
        for (Map<String, String> row : rows) {
            if (!"Y".equals(row.get("disabled"))) {
                types.add(row.get("value"));
            }
        }
        return types;
    }

    public static ObjectLink objectOf(String code) {
        for (ObjectLink link : OBJECTS) {
            if (link.code.equals(code)) {
                return link;
            }
        }
        return null;
    }

    private static Map<String, String> labels(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return Map.copyOf(map);
    }

    public static final class ObjectLink {
        public final String code;
        public final String label;
        public final String table;
        public final String idColumn;
        public final String listPath;
        public final String detailPath;
        public final String listPerm;
        public final String queryPerm;
        public final List<String> parents;

        private ObjectLink(String code, String label, String table, String idColumn, String listPath,
                           String detailPath, String listPerm, String queryPerm, List<String> parents) {
            this.code = code;
            this.label = label;
            this.table = table;
            this.idColumn = idColumn;
            this.listPath = listPath;
            this.detailPath = detailPath;
            this.listPerm = listPerm;
            this.queryPerm = queryPerm;
            this.parents = parents;
        }
    }
}
