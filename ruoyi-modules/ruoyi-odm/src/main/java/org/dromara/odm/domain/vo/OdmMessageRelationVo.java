package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmMessageRelation;
/** D19 MessageRelation展示数据。 */
@Data @AutoMapper(target = OdmMessageRelation.class)
public class OdmMessageRelationVo implements Serializable {
    private Long relationId;
    private String sourceType;
    private Long sourceId;
    private String objectType;
    private Long objectId;
    private Long analysisId;
    private Boolean active; 
    private LocalDateTime createTime;
}
