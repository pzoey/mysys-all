package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmMessageProcessing;
/** D19 MessageProcessing展示数据。 */
@Data @AutoMapper(target = OdmMessageProcessing.class)
public class OdmMessageProcessingVo implements Serializable {
    private Long processingId;
    private Long messageId;
    private String action;
    private Long operatorId;
    private String dingUserId;
    private String detail; 
    private LocalDateTime createTime;
}
