package org.dromara.odm.domain.bo;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import lombok.Data; import org.dromara.common.core.validate.AddGroup; import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmTaskFollow;
import java.io.Serial; import java.io.Serializable; import java.math.BigDecimal; import java.time.LocalDate;
@Data @AutoMapper(target = OdmTaskFollow.class, reverseConvertGenerate = false)
public class OdmTaskFollowBo implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  @NotNull(message="跟进ID不能为空", groups=EditGroup.class) private Long followId;
  @NotNull(message="所属任务不能为空", groups={AddGroup.class, EditGroup.class}) private Long taskId;
  private Long projectId; private String followCode;
  @NotBlank(message="跟进标题不能为空", groups={AddGroup.class, EditGroup.class}) private String followTitle;
  private String followType; private String execStatus; private String designType; private String sampleType;
  private Long mainUserId; private String requestNote; private String responseNote; private String confirmNote;
  private LocalDate planCompleteDate; private LocalDate completeDate; private BigDecimal preOrderQty;
  private BigDecimal finalPrice; private String orderPoNum; private BigDecimal orderQty; private LocalDate orderDate;
  private String status; private String remark;
}
