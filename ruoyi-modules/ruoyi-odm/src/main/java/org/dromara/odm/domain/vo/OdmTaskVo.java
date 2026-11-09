package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper; import lombok.Data;
import org.dromara.common.translation.annotation.Translation; import org.dromara.common.translation.constant.TransConstant;
import org.dromara.odm.domain.OdmTask;
import java.io.Serial; import java.io.Serializable; import java.math.BigDecimal; import java.time.LocalDate; import java.time.LocalDateTime;
@Data @AutoMapper(target = OdmTask.class)
public class OdmTaskVo implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  private Long taskId; private Long projectId; private String projectCode; private String projectName;
  private String taskCode; private String taskName; private String taskType; private String businessStage;
  private String taskSbu; private String demandDesc; private BigDecimal targetQty; private BigDecimal targetPrice;
  private BigDecimal targetAmount; private BigDecimal confirmPrice; private String currency;
  private LocalDate planOrderDate; private String adjustConfig; private Long ownerUserId;
  @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "ownerUserId") private String ownerUserName;
  private String status; private String remark; private LocalDateTime createTime;
}
