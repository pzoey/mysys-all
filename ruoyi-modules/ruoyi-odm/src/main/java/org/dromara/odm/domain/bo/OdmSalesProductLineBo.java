package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmSalesProductLine;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
@AutoMapper(target = OdmSalesProductLine.class, reverseConvertGenerate = false)
public class OdmSalesProductLineBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long lineId;
    private Long productId;
    private Integer lineNo;
    private String itemName;
    private Long baseItemId;
    private BigDecimal quantity;
    private String unit;
    private BigDecimal unitPrice;
    private BigDecimal lineAmount;
    private String remark;
}
