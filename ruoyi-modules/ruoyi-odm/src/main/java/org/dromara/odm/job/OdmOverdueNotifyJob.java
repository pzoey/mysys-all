package org.dromara.odm.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.odm.service.IOdmNotifyService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 逾期钉钉日批（V3）。每日 09:10 一次；排除完成/取消/暂停。
 * 亦可由运维在调度中心配置同口径任务调用 IOdmNotifyService#sendOverdueDingTalkDaily。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class OdmOverdueNotifyJob {
    private final IOdmNotifyService notifyService;

    @Scheduled(cron = "0 10 9 * * ?")
    public void daily() {
        try {
            int n = notifyService.sendOverdueDingTalkDaily();
            log.info("ODM逾期日批完成 count={}", n);
        } catch (Exception e) {
            log.error("ODM逾期日批失败: {}", e.getMessage(), e);
        }
    }
}
