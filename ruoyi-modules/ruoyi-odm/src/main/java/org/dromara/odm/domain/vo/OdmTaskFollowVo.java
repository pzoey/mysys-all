package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper; import lombok.Data;
import org.dromara.common.translation.annotation.Translation; import org.dromara.common.translation.constant.TransConstant;
import org.dromara.odm.domain.OdmTaskFollow;
import java.io.Serial; import java.io.Serializable; import java.math.BigDecimal; import java.time.LocalDate; import java.time.LocalDateTime;
@Data @AutoMapper(target = OdmTaskFollow.class)
public class OdmTaskFollowVo implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  private Long followId; private Long taskId; private String taskName; private String taskCode;
  private Long projectId; private String projectCode; private String projectName;
  private String followCode; private String followTitle; private String followType; private String execStatus;
  private String designType; private String sampleType; private Long mainUserId;
  @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "mainUserId") private String mainUserName;
  private String requestNote; private String responseNote; private String confirmNote;
  private LocalDate planCompleteDate; private LocalDate completeDate; private BigDecimal preOrderQty;
  private BigDecimal finalPrice; private String orderPoNum; private BigDecimal orderQty; private LocalDate orderDate;
  private String status; private String remark; private LocalDateTime createTime;
}
