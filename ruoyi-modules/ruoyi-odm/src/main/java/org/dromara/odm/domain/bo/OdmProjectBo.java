package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmProject;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AutoMapper(target = OdmProject.class, reverseConvertGenerate = false)
public class OdmProjectBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    @NotNull(message = "项目ID不能为空", groups = EditGroup.class)
    private Long projectId;
    @NotBlank(message = "项目编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String projectCode;
    @NotBlank(message = "项目名称不能为空", groups = {AddGroup.class, EditGroup.class})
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
    /** 仅查询兼容，写入时由 Service 忽略 */
    private String salesToCountry;
    private BigDecimal targetQty;
    private BigDecimal targetAmount;
    private LocalDate planCompleteDate;
    private LocalDateTime pauseAt;
    private Integer pauseDaysAccum;
    private String status;
    private String remark;
}
