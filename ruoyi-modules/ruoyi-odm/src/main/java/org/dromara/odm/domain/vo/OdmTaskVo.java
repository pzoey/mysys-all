package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmTask;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@Data
@AutoMapper(target = OdmTask.class)
public class OdmTaskVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long taskId;
    private Long projectId;
    private Long customerId;
    private Long brandId;
    private String customerName;
    private String brandName;
    private String projectCode;
    private String projectName;
    private String taskCode;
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
    private Date createTime;
    private Integer overdueDays;
    private Boolean overdueFrozen;
    private BigDecimal stageProgressPct;
}
