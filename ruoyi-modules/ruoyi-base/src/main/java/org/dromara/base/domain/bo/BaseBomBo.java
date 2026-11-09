package org.dromara.base.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.base.domain.BaseBom;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
@AutoMapper(target = BaseBom.class, reverseConvertGenerate = false)
public class BaseBomBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "BOM ID不能为空", groups = {EditGroup.class})
    private Long bomId;

    @NotNull(message = "父品号不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long parentItemId;

    @NotNull(message = "子件品号不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long childItemId;

    @NotNull(message = "用量不能为空", groups = {AddGroup.class, EditGroup.class})
    private BigDecimal quantity;

    private String unit;
    private Integer orderNum;
    private String status;
    private String remark;
}
