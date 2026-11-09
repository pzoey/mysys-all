package org.dromara.base.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.base.domain.BaseItemImage;
import org.dromara.common.core.validate.AddGroup;

import java.io.Serial;
import java.io.Serializable;

@Data
@AutoMapper(target = BaseItemImage.class, reverseConvertGenerate = false)
public class BaseItemImageBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long imageId;

    @NotNull(message = "品号ID不能为空", groups = {AddGroup.class})
    private Long itemId;

    @NotNull(message = "OSS文件不能为空", groups = {AddGroup.class})
    private Long ossId;

    private Integer sortNum;
    private String isCover;
    private String remark;
}
