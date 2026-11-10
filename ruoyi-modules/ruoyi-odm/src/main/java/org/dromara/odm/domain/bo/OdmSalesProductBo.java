package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmSalesProduct;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Data
@AutoMapper(target = OdmSalesProduct.class, reverseConvertGenerate = false)
public class OdmSalesProductBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    @NotNull(message = "商品ID不能为空", groups = EditGroup.class)
    private Long productId;
    private String productCode;
    @NotBlank(message = "商品名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String productName;
    @NotNull(message = "所属线索任务不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long taskId;
    private Long projectId;
    private Integer versionNo;
    private String isEffective;
    @NotNull(message = "最小起订量不能为空", groups = {AddGroup.class, EditGroup.class})
    private BigDecimal moq;
    @NotBlank(message = "销售单位不能为空", groups = {AddGroup.class, EditGroup.class})
    private String salesUnit;
    private BigDecimal composePrice;
    private String currency;
    private Long sourceProductId;
    private String remark;
    private List<OdmSalesProductLineBo> lines;
    private List<OdmSalesProductTierBo> tiers;
}
