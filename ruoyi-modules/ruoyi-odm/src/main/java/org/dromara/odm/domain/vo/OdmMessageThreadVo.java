package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmMessageThread;
/** D19 MessageThread展示数据。 */
@Data @AutoMapper(target = OdmMessageThread.class)
public class OdmMessageThreadVo implements Serializable {
    private Long threadId;
    private Long accountId;
    private String threadKey;
    private String subject; 
    private LocalDateTime createTime;
}
