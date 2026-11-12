package org.dromara.odm.job;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.odm.domain.OdmMessageAccount;
import org.dromara.odm.mapper.OdmMessageAccountMapper;
import org.dromara.odm.service.impl.OdmMessageSyncService;
import org.dromara.odm.service.impl.OdmMessageCaller;
import org.dromara.system.api.DingTalkIdentityService;
/** 默认不创建自动同步任务；显式开启后按账户处理人的既有权限执行，失败下轮重试。 */
@Component @RequiredArgsConstructor
@ConditionalOnProperty(prefix="odm.message.sync",name="enabled",havingValue="true")
public class OdmMessageSyncJob {
    private final OdmMessageAccountMapper accountMapper;
    private final DingTalkIdentityService identities;
    private final OdmMessageSyncService syncService;
    @Scheduled(fixedDelayString="${odm.message.sync.delay-ms:60000}")
    public void syncEnabledAccounts() {
        for(var account:accountMapper.selectList(Wrappers.<OdmMessageAccount>lambdaQuery().eq(OdmMessageAccount::getEnabled,true))) {
            try {
                OdmMessageCaller.call(identities.resolveSystemUser(account.getOwnerUserId()),null,"odm:messageAccount:sync",()->syncService.sync(account.getAccountId()));
            } catch(RuntimeException e) {
                // 单个账户失败不阻断其他账户；日志不写邮箱凭据或正文。
                org.slf4j.LoggerFactory.getLogger(getClass()).warn("ODM邮件任务失败 accountId={}, errorType={}",account.getAccountId(),e.getClass().getSimpleName());
            }
        }
    }
}
