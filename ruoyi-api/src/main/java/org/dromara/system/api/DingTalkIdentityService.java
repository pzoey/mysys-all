package org.dromara.system.api;
import org.dromara.system.api.model.LoginUser;
/** 可信应用声明的钉钉员工 ID 解析，复用通讯录同步绑定及现有角色。 */
public interface DingTalkIdentityService {
    /** 不自动绑定；无绑定、冲突、停用用户一律拒绝。 */
    /** 仅供服务器调度任务恢复已配置账户责任人身份，不开放为HTTP/MCP接口。 */
    LoginUser resolveSystemUser(Long userId);
    LoginUser resolve(String dingUserId);
}
