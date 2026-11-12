package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageRelation，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_message_relation")
public class OdmMessageRelation extends BaseEntity {
    /** relationId。 */
    @TableId("relation_id")
    private Long relationId;
    /** sourceType。 */
    private String sourceType;
    /** sourceId。 */
    private Long sourceId;
    /** objectType。 */
    private String objectType;
    /** objectId。 */
    private Long objectId;
    /** analysisId。 */
    private Long analysisId;
    /** active。 */
    private Boolean active;
}
