package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.TableId; import com.baomidou.mybatisplus.annotation.TableLogic; import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data; import lombok.EqualsAndHashCode; import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.io.Serial; import java.math.BigDecimal; import java.time.LocalDate;
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_task_follow")
public class OdmTaskFollow extends BaseEntity {
  @Serial private static final long serialVersionUID = 1L;
  @TableId(value = "follow_id") private Long followId;
  private Long taskId; private Long projectId; private String followCode; private String followTitle;
  private String followType; private String execStatus; private String designType; private String sampleType;
  private Long mainUserId; private String requestNote; private String responseNote; private String confirmNote;
  private LocalDate planCompleteDate; private LocalDate completeDate; private BigDecimal preOrderQty;
  private BigDecimal finalPrice; private String orderPoNum; private BigDecimal orderQty; private LocalDate orderDate;
  private String status; private String remark; @TableLogic private String delFlag;
}
