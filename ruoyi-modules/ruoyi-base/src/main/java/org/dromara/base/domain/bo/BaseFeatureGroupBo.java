package org.dromara.base.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.base.domain.BaseFeatureGroup;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;

import java.io.Serial;
import java.io.Serializable;

@Data
@AutoMapper(target = BaseFeatureGroup.class, reverseConvertGenerate = false)
public class BaseFeatureGroupBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "大类ID不能为空", groups = {EditGroup.class})
    private Long groupId;

    @NotBlank(message = "大类编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String groupCode;

    @NotBlank(message = "大类名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String groupName;

    private Integer orderNum;

    private String status;

    private String remark;
}
