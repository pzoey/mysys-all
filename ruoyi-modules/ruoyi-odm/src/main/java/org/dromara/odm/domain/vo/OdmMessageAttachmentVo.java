package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmMessageAttachment;
/** D19 MessageAttachment展示数据。 */
@Data @AutoMapper(target = OdmMessageAttachment.class)
public class OdmMessageAttachmentVo implements Serializable {
    private Long attachmentId;
    private Long messageId;
    private Long ossId;
    private String contentType;
    private Long fileSize;
    private String contentId; 
    private LocalDateTime createTime;
}
