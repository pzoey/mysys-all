package org.dromara.odm.service;
import java.util.List;
public interface IOdmNotifyService {
    /** 站内消息（带 path）；钉钉工作通知骨架 */
    void notifyUsers(String eventCode, String bizType, Long bizId, List<Long> userIds, String title, String content, String path);
    /** 逾期日批 */
    int sendOverdueDingTalkDaily();
}
