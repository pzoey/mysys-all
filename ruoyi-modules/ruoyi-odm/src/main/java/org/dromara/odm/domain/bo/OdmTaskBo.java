package org.dromara.odm.domain.bo;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import lombok.Data; import org.dromara.common.core.validate.AddGroup; import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmTask;
import java.io.Serial; import java.io.Serializable; import java.math.BigDecimal; import java.time.LocalDate;
@Data @AutoMapper(target = OdmTask.class, reverseConvertGenerate = false)
public class OdmTaskBo implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  @NotNull(message="任务ID不能为空", groups=EditGroup.class) private Long taskId;
  @NotNull(message="所属项目不能为空", groups={AddGroup.class, EditGroup.class}) private Long projectId;
  private String taskCode;
  @NotBlank(message="任务名称不能为空", groups={AddGroup.class, EditGroup.class}) private String taskName;
  private String taskType; private String businessStage; private String taskSbu; private String demandDesc;
  private BigDecimal targetQty; private BigDecimal targetPrice; private BigDecimal targetAmount;
  private BigDecimal confirmPrice; private String currency; private LocalDate planOrderDate;
  private String adjustConfig; private Long ownerUserId; private String status; private String remark;
}
