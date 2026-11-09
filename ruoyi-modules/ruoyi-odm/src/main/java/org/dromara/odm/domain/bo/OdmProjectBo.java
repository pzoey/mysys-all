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
}
