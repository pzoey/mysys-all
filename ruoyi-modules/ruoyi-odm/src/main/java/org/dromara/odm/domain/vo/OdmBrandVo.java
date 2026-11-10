package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmBrand;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
@AutoMapper(target = OdmBrand.class)
public class OdmBrandVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long brandId;
    private String brandCode;
    private String brandName;
    private Long customerId;
    /** 列表展示用：客户名称（非表字段，查询后填充） */
    private String customerName;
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
    private Date createTime;
}
