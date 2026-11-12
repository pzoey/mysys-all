package org.dromara.common.satoken.utils;
import org.junit.jupiter.api.Test;
import org.dromara.system.api.model.LoginUser;
import static org.junit.jupiter.api.Assertions.*;
class LoginHelperServiceUserTest {
    private LoginUser user(long id){var user=new LoginUser();user.setUserId(id);user.setDeptId(id+10);return user;}
    @Test void scopedIdentityIsRestoredAfterNestedFailure(){
        LoginHelper.withServiceUser(user(21),()->{
            assertEquals(21L,LoginHelper.getUserId());
            assertThrows(IllegalStateException.class,()->LoginHelper.withServiceUser(user(22),()->{assertEquals(22L,LoginHelper.getUserId());throw new IllegalStateException("expected");}));
            assertEquals(21L,LoginHelper.getUserId());assertEquals(31L,LoginHelper.getDeptId());return null;
        });
    }
    @Test void scopeIsNotInheritedByWorkerThread()throws Exception{
        LoginHelper.withServiceUser(user(31),()->{
            var inherited=new java.util.concurrent.atomic.AtomicBoolean();
            var thread=new Thread(()->inherited.set(Long.valueOf(31).equals(LoginHelper.getUserId())));
            thread.start();try{thread.join();}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}
            assertFalse(inherited.get());return null;
        });
    }
}
