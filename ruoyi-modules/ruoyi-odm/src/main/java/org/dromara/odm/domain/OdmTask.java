package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data; import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.io.Serial; import java.math.BigDecimal; import java.time.LocalDate;
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_task")
public class OdmTask extends BaseEntity {
  @Serial private static final long serialVersionUID = 1L;
  @TableId(value = "task_id") private Long taskId;
  private Long projectId; private String taskCode; private String taskName;
  private String taskType; private String businessStage; private String taskSbu;
  private String demandDesc; private BigDecimal targetQty; private BigDecimal targetPrice;
  private BigDecimal targetAmount; private BigDecimal confirmPrice; private String currency;
  private LocalDate planOrderDate; private String adjustConfig; private Long ownerUserId;
  private String status; private String remark; @TableLogic private String delFlag;
}
