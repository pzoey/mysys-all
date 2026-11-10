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
@TableName("odm_sales_product")
public class OdmSalesProduct extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "product_id")
    private Long productId;
    private String productCode;
    private String productName;
    private Long taskId;
    private Long projectId;
    private Integer versionNo;
    private String isEffective;
    private BigDecimal moq;
    private String salesUnit;
    private BigDecimal composePrice;
    private String currency;
    private Long sourceProductId;
    private String remark;
    @TableLogic
    private String delFlag;
}
