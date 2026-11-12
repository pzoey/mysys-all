package org.dromara.odm.service.impl;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.mybatis.core.domain.DataPermissionAccess;
import org.dromara.system.api.model.LoginUser;
import java.util.*;
import java.util.function.Supplier;
/** 每次工具调用建立、恢复独立人员及权限上下文，不跨调用缓存身份。 */
public final class OdmMessageCaller {
    private static final ThreadLocal<String> DING_USER = new ThreadLocal<>();
    private OdmMessageCaller() {}
    public static String dingUserId() { return DING_USER.get(); }
    public static <T> T call(LoginUser user,String dingUserId,String permission,Supplier<T> action) {
        String previous = DING_USER.get();
        Map<String,Object> old = new HashMap<>(DataPermissionHelper.getContext());
        DING_USER.set(dingUserId);
        try {
            DataPermissionHelper.getContext().clear();
            DataPermissionHelper.setVariable("user",user);
            DataPermissionHelper.setAccess(new DataPermissionAccess(Set.of(permission),Set.of()));
            return LoginHelper.withServiceUser(user, () -> {
                OdmMessageCenterServiceImpl.require(permission);
                return action.get();
            });
        } finally {
            DataPermissionHelper.getContext().clear();DataPermissionHelper.getContext().putAll(old);
            if(previous==null)DING_USER.remove();else DING_USER.set(previous);
        }
    }
}
