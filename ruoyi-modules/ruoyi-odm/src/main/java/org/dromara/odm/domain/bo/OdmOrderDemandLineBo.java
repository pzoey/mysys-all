package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmOrderDemandLine;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
@AutoMapper(target = OdmOrderDemandLine.class, reverseConvertGenerate = false)
public class OdmOrderDemandLineBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long lineId;
    private Long demandId;
    private Integer lineNo;
    private Long productId;
    private Integer productVersionNo;
    private BigDecimal orderQty;
    private String unit;
    private BigDecimal tierQtyFrom;
    private BigDecimal tierQtyTo;
    private BigDecimal tierUnitPrice;
    private BigDecimal lineAmount;
    private String remark;
}
