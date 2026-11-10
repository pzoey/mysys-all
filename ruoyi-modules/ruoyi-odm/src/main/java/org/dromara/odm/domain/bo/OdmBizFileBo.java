package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.odm.domain.OdmBizFile;

@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = OdmBizFile.class, reverseConvertGenerate = false)
public class OdmBizFileBo extends BaseEntity {
    private Long fileId;
    @NotBlank(groups = AddGroup.class)
    private String bizType;
    @NotNull(groups = AddGroup.class)
    private Long bizId;
    @NotNull(groups = AddGroup.class)
    private Long ossId;
    private String fileNameSnapshot;
    private Integer sortNum;
}
