package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmMessageSync;
/** D19 MessageSync展示数据。 */
@Data @AutoMapper(target = OdmMessageSync.class)
public class OdmMessageSyncVo implements Serializable {
    private Long syncId;
    private Long accountId;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String syncStatus;
    private Integer receivedCount;
    private Integer duplicateCount;
    private Integer failedCount;
    private String cursorBefore;
    private String cursorAfter;
    private String errorCode; 
    private LocalDateTime createTime;
}
