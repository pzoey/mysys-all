package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmTask;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AutoMapper(target = OdmTask.class, reverseConvertGenerate = false)
public class OdmTaskBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    @NotNull(message = "任务ID不能为空", groups = EditGroup.class)
    private Long taskId;
    @NotNull(message = "所属项目不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long projectId;
    private Long customerId;
    private Long brandId;
    private String customerName;
    private String brandName;
    private String projectCode;
    private String projectName;
    private String taskCode;
    @NotBlank(message = "任务名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String taskName;
    private String taskType;
    private String businessStage;
    private String manageStatus;
    private String taskSbu;
    private String demandDesc;
    private BigDecimal targetQty;
    private BigDecimal targetPrice;
    private BigDecimal targetAmount;
    private BigDecimal confirmPrice;
    private String currency;
    private LocalDate planOrderDate;
    private LocalDate planStartDate;
    private LocalDate planEndDate;
    private LocalDate actualStartDate;
    private LocalDate actualEndDate;
    private LocalDateTime pauseAt;
    private Integer pauseDaysAccum;
    private String custDesignConfirm;
    private String custSampleConfirm;
    private String custPriceConfirm;
    private String custDeliveryConfirm;
    private String adjustConfig;
    private Long ownerUserId;
    private Long initiatorUserId;
    private Long acceptUserId;
    private String status;
    private String remark;
    /** 待推进：进行中、主责是我、项目未暂停或终止、该任务下没有未删除跟进 */
    private Boolean pendingPromote;
}
