package org.dromara.base.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.base.domain.BaseItem;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Data
@AutoMapper(target = BaseItem.class, reverseConvertGenerate = false)
public class BaseItemBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "品号ID不能为空", groups = {EditGroup.class})
    private Long itemId;

    @NotBlank(message = "品号编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String itemCode;

    @NotBlank(message = "品名不能为空", groups = {AddGroup.class, EditGroup.class})
    private String itemName;

    private String spec;
    private String summary;
    private Long featureGroupId;
    private Long coverOssId;
    private BigDecimal lengthMm;
    private BigDecimal widthMm;
    private BigDecimal heightMm;
    private BigDecimal weightKg;
    private String unit;
    private String status;
    private String remark;

    /** 相册 OSS ID 列表（按顺序；首张可同步主图） */
    private List<Long> imageOssIds;
}
