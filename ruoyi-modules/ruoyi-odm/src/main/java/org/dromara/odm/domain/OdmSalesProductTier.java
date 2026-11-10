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
@TableName("odm_sales_product_tier")
public class OdmSalesProductTier extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "tier_id")
    private Long tierId;
    private Long productId;
    private BigDecimal qtyFrom;
    private BigDecimal qtyTo;
    private BigDecimal unitPrice;
    private String remark;
    @TableLogic
    private String delFlag;
}
