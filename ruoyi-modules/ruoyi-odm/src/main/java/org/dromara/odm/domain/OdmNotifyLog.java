package org.dromara.odm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("odm_notify_log")
public class OdmNotifyLog extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "log_id")
    private Long logId;
    private String dedupeKey;
    private String channel;
    private String eventCode;
    private String bizType;
    private Long bizId;
    private Long userId;
    private Long siteMessageId;
    private String dingtalkTaskId;
    private String sendStatus;
    private Integer retryCount;
    private String lastError;
    private String requestPayload;
}
