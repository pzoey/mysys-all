package org.dromara.odm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("odm_task")
public class OdmTask extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "task_id")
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
    @TableLogic
    private String delFlag;
}
