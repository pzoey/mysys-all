package org.dromara.odm.domain.bo;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageRelation输入；审计人员由服务端确定。 */
@Data @io.github.linpeilie.annotations.AutoMapper(target=org.dromara.odm.domain.OdmMessageRelation.class, reverseConvertGenerate=false)
public class OdmMessageRelationBo implements Serializable {
    @org.springframework.ai.tool.annotation.ToolParam(description="customerId", required=false)
    private Long customerId;
    @org.springframework.ai.tool.annotation.ToolParam(description="brandId", required=false)
    private Long brandId;
    @org.springframework.ai.tool.annotation.ToolParam(description="projectId", required=false)
    private Long projectId;
    @org.springframework.ai.tool.annotation.ToolParam(description="leadTaskId", required=false)
    private Long leadTaskId;
}
