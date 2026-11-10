package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmCountry;

import java.io.Serial;
import java.io.Serializable;

@Data
@AutoMapper(target = OdmCountry.class, reverseConvertGenerate = false)
public class OdmCountryBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    @NotNull(message = "国家ID不能为空", groups = EditGroup.class)
    private Long countryId;
    @NotBlank(message = "国家编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String countryCode;
    /** 查询：eq 等于，空或 like 为包含。不允许传入 SQL */
    private String countryCodeMatch;
    @NotBlank(message = "国家名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String countryName;
    /** 查询：eq 等于，空或 like 为包含。不允许传入 SQL */
    private String countryNameMatch;
    private String countryNameEn;
    private String phoneCode;
    private Integer orderNum;
    private String status;
    /** 查询：状态多选，逗号分隔，仅 0/1 */
    private String statuses;
    /** 查询：编码、名称、英文名 */
    private String keyword;
    private String remark;
}
