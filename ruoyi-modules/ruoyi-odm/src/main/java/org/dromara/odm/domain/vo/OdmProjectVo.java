package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.odm.domain.OdmProject;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AutoMapper(target = OdmProject.class)
public class OdmProjectVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long projectId;
    private String projectCode;
    private String projectName;
    private String projectDesc;
    private String customerName;
    private String brandName;
    private Long arUserId;
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "arUserId")
    private String arUserName;
    private Long srUserId;
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "srUserId")
    private String srUserName;
    private Long frUserId;
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "frUserId")
    private String frUserName;
    private Long ownerUserId;
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "ownerUserId")
    private String ownerUserName;
    private String projectStage;
    private String manageStatus;
    private String projectYear;
    private String currency;
    private String salesToCountry;
    private BigDecimal targetQty;
    private BigDecimal targetAmount;
    private LocalDate planCompleteDate;
    private String status;
    private String remark;
    private LocalDateTime createTime;
}
