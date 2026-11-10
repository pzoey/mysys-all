package org.dromara.odm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("odm_brand")
public class OdmBrand extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "brand_id")
    private Long brandId;
    private String brandCode;
    private String brandName;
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
    @TableLogic
    private String delFlag;
}
