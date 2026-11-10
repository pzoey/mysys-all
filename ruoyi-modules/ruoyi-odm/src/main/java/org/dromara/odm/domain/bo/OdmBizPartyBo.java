package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.odm.domain.OdmBizParty;

@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = OdmBizParty.class, reverseConvertGenerate = false)
public class OdmBizPartyBo extends BaseEntity {
    @NotNull(groups = EditGroup.class)
    private Long partyId;
    @NotBlank(groups = {AddGroup.class, EditGroup.class})
    private String bizType;
    @NotNull(groups = {AddGroup.class, EditGroup.class})
    private Long bizId;
    @NotBlank(groups = {AddGroup.class, EditGroup.class})
    private String roleType;
    @NotNull(groups = {AddGroup.class, EditGroup.class})
    private Long userId;
    private String remark;
}
