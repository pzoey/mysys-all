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
@TableName("odm_sales_product_line")
public class OdmSalesProductLine extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "line_id")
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
    @TableLogic
    private String delFlag;
}
