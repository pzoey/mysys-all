package org.dromara.common.mcp.config;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

/**
 * LTC MCP 联调演示工具。所有业务响应均为模拟数据，不访问真实业务库。
 * callerUserId 仅用于演示身份参数传递，不代表已验证的员工身份。
 */
@Configuration(proxyBeanMethods = false)
public class OdmMcpDemoToolsConfiguration {

    @Bean
    public MethodToolCallbackProvider odmMcpDemoToolCallbacks() {
        return MethodToolCallbackProvider.builder().toolObjects(new DemoTools()).build();
    }

    public static class DemoTools {

        private Map<String, Object> result(String tool, String callerUserId, String detail) {
            if (callerUserId == null || callerUserId.isBlank()) {
                return Map.of("success", false, "code", "CALLER_REQUIRED",
                    "message", "请由钉钉流程传入当前对话员工 ID");
            }
            return Map.of("success", true, "mock", true, "tool", tool,
                "caller", Map.of("platform", "dingtalk", "userId", callerUserId),
                "identityVerified", false, "message", detail);
        }

        @Tool(description = "演示：根据钉钉当前员工 ID 换取系统用户身份映射状态（模拟数据，不签发登录令牌）")
        public Map<String, Object> odmDemoResolveIdentity(
            @ToolParam(description = "钉钉流程自动传入的当前对话员工 ID") String callerUserId) {
            return result("resolveIdentity", callerUserId, "演示员工身份映射；尚未验证钉钉凭证或绑定真实系统用户");
        }

        @Tool(description = "演示：查询我的 LTC 待办（模拟数据）")
        public Map<String, Object> odmDemoMyTodos(@ToolParam(description = "当前钉钉员工 ID") String callerUserId) {
            return result("myTodos", callerUserId, "模拟待办：方案设计待执行、报价待验收");
        }

        @Tool(description = "演示：查询 LTC 线索任务列表（模拟数据）")
        public Map<String, Object> odmDemoTaskList(@ToolParam(description = "当前钉钉员工 ID") String callerUserId) {
            return result("taskList", callerUserId, "模拟线索任务列表：ODM-DEMO-001");
        }

        @Tool(description = "演示：查询线索任务详情（模拟数据）")
        public Map<String, Object> odmDemoTaskDetail(@ToolParam(description = "当前钉钉员工 ID") String callerUserId,
            @ToolParam(description = "线索任务编号") String taskId) {
            return result("taskDetail", callerUserId, "模拟任务详情：" + taskId);
        }

        @Tool(description = "演示：查询线索任务阶段与 LTC 进度（模拟数据）")
        public Map<String, Object> odmDemoTaskProgress(@ToolParam(description = "当前钉钉员工 ID") String callerUserId,
            @ToolParam(description = "线索任务编号") String taskId) {
            return result("taskProgress", callerUserId, "模拟阶段：报价评审，任务：" + taskId);
        }

        @Tool(description = "演示：查询方案 BOM（模拟数据）")
        public Map<String, Object> odmDemoBom(@ToolParam(description = "当前钉钉员工 ID") String callerUserId,
            @ToolParam(description = "线索任务编号") String taskId) {
            return result("bom", callerUserId, "模拟 BOM：" + taskId);
        }

        @Tool(description = "演示：查询打样进度（模拟数据）")
        public Map<String, Object> odmDemoSample(@ToolParam(description = "当前钉钉员工 ID") String callerUserId,
            @ToolParam(description = "线索任务编号") String taskId) {
            return result("sample", callerUserId, "模拟打样：待客户确认，任务：" + taskId);
        }

        @Tool(description = "演示：查询报价记录（模拟数据）")
        public Map<String, Object> odmDemoQuotation(@ToolParam(description = "当前钉钉员工 ID") String callerUserId,
            @ToolParam(description = "线索任务编号") String taskId) {
            return result("quotation", callerUserId, "模拟报价：待审批，任务：" + taskId);
        }

        @Tool(description = "演示：查询订单需求评审状态（模拟数据）")
        public Map<String, Object> odmDemoOrderReview(@ToolParam(description = "当前钉钉员工 ID") String callerUserId,
            @ToolParam(description = "线索任务编号") String taskId) {
            return result("orderReview", callerUserId, "模拟订单需求评审：待发起，任务：" + taskId);
        }

        @Tool(description = "演示：查询完工与交付进度（模拟数据）")
        public Map<String, Object> odmDemoDelivery(@ToolParam(description = "当前钉钉员工 ID") String callerUserId,
            @ToolParam(description = "线索任务编号") String taskId) {
            return result("delivery", callerUserId, "模拟交付：尚未排产，任务：" + taskId);
        }

        @Tool(description = "演示：查询收款跟进状态（模拟数据）")
        public Map<String, Object> odmDemoPayment(@ToolParam(description = "当前钉钉员工 ID") String callerUserId,
            @ToolParam(description = "线索任务编号") String taskId) {
            return result("payment", callerUserId, "模拟收款：尚未产生应收，任务：" + taskId);
        }
    }
}
