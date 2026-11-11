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
    /** 查询：eq 等于，空或 like 为包含。不允许传入 SQL */
    private String projectCodeMatch;
    @NotBlank(message = "项目名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String projectName;
    /** 查询：eq 等于，空或 like 为包含。不允许传入 SQL */
    private String projectNameMatch;
    private String projectDesc;
    private Long customerId;
    private String customerName;
    private Long brandId;
    private String brandName;
    @NotNull(message = "请选择项目AR", groups = AddGroup.class)
    private Long arUserId;
    @NotNull(message = "请选择项目SR", groups = AddGroup.class)
    private Long srUserId;
    @NotNull(message = "请选择项目FR", groups = AddGroup.class)
    private Long frUserId;
    private Long ownerUserId;
    private String projectStage;
    private String manageStatus;
    /** 查询：管理状态多选，逗号分隔，仅 1-5 */
    private String manageStatuses;
    /** 查询：项目编号、项目名称、客户名称快照 */
    private String keyword;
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
