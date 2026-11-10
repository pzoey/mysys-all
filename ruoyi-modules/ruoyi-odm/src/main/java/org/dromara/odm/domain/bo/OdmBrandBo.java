package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmBrand;

import java.io.Serial;
import java.io.Serializable;

@Data
@AutoMapper(target = OdmBrand.class, reverseConvertGenerate = false)
public class OdmBrandBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    @NotNull(message = "品牌ID不能为空", groups = EditGroup.class)
    private Long brandId;
    private String brandCode;
    @NotBlank(message = "品牌名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String brandName;
    @NotNull(message = "所属客户不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long customerId;
    private String brandPositioning;
    private String competingBrands;
    private String consumerGroups;
    private String contentLevel;
    private String bannedRawMaterials;
    private String inspectionRequirement;
    private String testingStandards;
    private String regulatoryStandards;
    private String salesArea;
    private String salesChannels;
    private String vegetarianRecipe;
    private Long ownerUserId;
    private String status;
    private String remark;
}
