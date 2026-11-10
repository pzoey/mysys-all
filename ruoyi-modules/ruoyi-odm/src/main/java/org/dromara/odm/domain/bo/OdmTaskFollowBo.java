package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmTaskFollow;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AutoMapper(target = OdmTaskFollow.class, reverseConvertGenerate = false)
public class OdmTaskFollowBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    @NotNull(message = "跟进ID不能为空", groups = EditGroup.class)
    private Long followId;
    @NotNull(message = "所属任务不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long taskId;
    private Long projectId;
    private Long customerId;
    private String customerName;
    private String taskCode;
    private String taskName;
    private String projectCode;
    private String followCode;
    @NotBlank(message = "跟进标题不能为空", groups = {AddGroup.class, EditGroup.class})
    private String followTitle;
    private String followType;
    private String execStatus;
    private String designType;
    private String sampleType;
    private Long mainUserId;
    private Long initiatorUserId;
    private Long ownerUserId;
    private Long acceptUserId;
    private String requestNote;
    private String responseNote;
    private String confirmNote;
    private LocalDate planStartDate;
    private LocalDate planCompleteDate;
    private LocalDate actualStartDate;
    private LocalDate completeDate;
    private LocalDateTime acceptTime;
    private String acceptResult;
    private String rejectNote;
    private String customerConfirm;
    private BigDecimal preOrderQty;
    private BigDecimal finalPrice;
    private BigDecimal realCost;
    private BigDecimal actCost;
    private BigDecimal targetGrossRate;
    private String orderPoNum;
    private BigDecimal orderQty;
    private LocalDate orderDate;
    private LocalDate requestDeliveryDate;
    private String advanceFlag;
    private String advanceReason;
    private Long advanceBy;
    private LocalDateTime pauseAt;
    private Integer pauseDaysAccum;
    private Long salesProductId;
    private Long orderDemandId;
    private Long wfInstanceId;
    private String wfFlowCode;
    private String wfStatus;
    private String status;
    private String remark;
    /** 快捷筛选：initiated 我发起的 / received 我收到的 / collaborated 我协同的 */
    private String mineScope;
    /** 所属线索任务的业务阶段，仅列表查询使用 */
    private String businessStage;
}
