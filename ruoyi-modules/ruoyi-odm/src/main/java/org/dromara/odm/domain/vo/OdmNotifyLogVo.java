package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmNotifyLog;
import java.io.Serial; import java.io.Serializable; import java.util.Date;
@Data
@AutoMapper(target = OdmNotifyLog.class)
public class OdmNotifyLogVo implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  private Long logId; private String dedupeKey; private String channel; private String eventCode;
  private String bizType; private Long bizId; private Long userId; private String sendStatus;
  private Integer retryCount; private String lastError; private Date createTime;
}
