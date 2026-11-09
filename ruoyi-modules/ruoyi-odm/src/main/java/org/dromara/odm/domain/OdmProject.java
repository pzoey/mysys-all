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

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("odm_project")
public class OdmProject extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "project_id")
    private Long projectId;
    private String projectCode;
    private String projectName;
    private String projectDesc;
    private String customerName;
    private String brandName;
    private Long arUserId;
    private Long srUserId;
    private Long frUserId;
    private Long ownerUserId;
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
    @TableLogic
    private String delFlag;
}
