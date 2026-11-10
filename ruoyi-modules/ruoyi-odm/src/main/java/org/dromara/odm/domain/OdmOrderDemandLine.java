package org.dromara.odm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("odm_order_demand_line")
public class OdmOrderDemandLine extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "line_id")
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
    @TableLogic
    private String delFlag;
}
