package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.odm.domain.OdmTaskFollow;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@Data
@AutoMapper(target = OdmTaskFollow.class)
public class OdmTaskFollowVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long followId;
    private Long taskId;
    private Long projectId;
    private Long customerId;
    private String customerName;
    private String taskCode;
    private String taskName;
    private String projectCode;
    private String projectName;
    private String followCode;
    private String followTitle;
    private String followType;
    private String execStatus;
    private String designType;
    private String sampleType;
    private Long mainUserId;
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "mainUserId")
    private String mainUserName;
    private Long initiatorUserId;
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "initiatorUserId")
    private String initiatorUserName;
    private Long ownerUserId;
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "ownerUserId")
    private String ownerUserName;
    private Long acceptUserId;
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "acceptUserId")
    private String acceptUserName;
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
    private String status;
    private String remark;
    private Date createTime;
    private Integer overdueDays;
    private Boolean overdueFrozen;
    private Long salesProductId;
    private String salesProductCode;
    private String salesProductName;
    private Integer salesProductVersionNo;
    private Long orderDemandId;
    private String orderDemandCode;
    private String orderDemandPoNum;
    private java.math.BigDecimal orderDemandQty;
    private java.math.BigDecimal orderDemandAmount;
    private java.time.LocalDate orderDemandOrderDate;
    private java.time.LocalDate orderDemandDeliveryDate;
    private String orderDemandCurrency;
    private String quoteEffectiveProductName;
    private Integer quoteEffectiveVersionNo;
    private java.math.BigDecimal quoteTierQtyFrom;
    private java.math.BigDecimal quoteTierQtyTo;
    private java.math.BigDecimal quoteTierUnitPrice;
    private String quoteCompareHint;
    private Long wfInstanceId;
    private String wfFlowCode;
    private String wfStatus;
}
