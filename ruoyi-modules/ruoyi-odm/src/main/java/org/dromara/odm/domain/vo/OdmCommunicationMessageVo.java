package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmCommunicationMessage;
/** D19 CommunicationMessage展示数据。 */
@Data @AutoMapper(target = OdmCommunicationMessage.class)
public class OdmCommunicationMessageVo implements Serializable {
    private Long id;
    private Long communicationId;
    private Long messageId; 
    private LocalDateTime createTime;
}
