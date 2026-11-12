package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmMessageParticipant;
/** D19 MessageParticipant展示数据。 */
@Data @AutoMapper(target = OdmMessageParticipant.class)
public class OdmMessageParticipantVo implements Serializable {
    private Long participantId;
    private Long messageId;
    private String participantRole;
    private String address;
    private String displayName; 
    private LocalDateTime createTime;
}
