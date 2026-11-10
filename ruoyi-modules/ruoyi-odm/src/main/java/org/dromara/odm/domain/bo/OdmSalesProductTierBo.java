package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmSalesProductTier;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
@AutoMapper(target = OdmSalesProductTier.class, reverseConvertGenerate = false)
public class OdmSalesProductTierBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long tierId;
    private Long productId;
    private BigDecimal qtyFrom;
    private BigDecimal qtyTo;
    private BigDecimal unitPrice;
    private String remark;
}
