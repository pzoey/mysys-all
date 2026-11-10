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
    @NotBlank(message = "国家名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String countryName;
    private String countryNameEn;
    private String phoneCode;
    private Integer orderNum;
    private String status;
    private String remark;
}
