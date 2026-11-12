package org.dromara.common.mybatis.helper;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
/** 无Servlet环境中执行，防止调度或MCP工作线程依赖Web上下文。 */
class DataPermissionServiceContextTest {
    @Test void supportsNonWebExecutionAndRestoresNestedFailure() {
        DataPermissionHelper.withServiceContext(Map.of("user", "outer"), () -> {
            assertEquals("outer",DataPermissionHelper.<String>getVariable("user"));
            assertThrows(IllegalArgumentException.class, () -> DataPermissionHelper.withServiceContext(Map.of("user","inner"), () -> {
                assertEquals("inner",DataPermissionHelper.<String>getVariable("user"));throw new IllegalArgumentException("expected");
            }));
            assertEquals("outer",DataPermissionHelper.<String>getVariable("user"));return null;
        });
    }
}
