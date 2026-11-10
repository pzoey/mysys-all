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
@TableName("odm_project")
public class OdmProject extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "project_id")
    private Long projectId;
    private String projectCode;
    private String projectName;
    private String projectDesc;
    private Long customerId;
    private String customerName;
    private Long brandId;
    private String brandName;
    private Long arUserId;
    private Long srUserId;
    private Long frUserId;
    private Long ownerUserId;
    private String projectStage;
    private String manageStatus;
    private String projectYear;
    private String currency;
    private Long salesCountryId;
    private String salesCountryName;
    /** 一期文本，只读兼容，禁止新业务写入 */
    private String salesToCountry;
    private BigDecimal targetQty;
    private BigDecimal targetAmount;
    private LocalDate planCompleteDate;
    private LocalDateTime pauseAt;
    private Integer pauseDaysAccum;
    private String status;
    private String remark;
    @TableLogic
    private String delFlag;
}
