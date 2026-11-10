package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmSalesProduct;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Data
@AutoMapper(target = OdmSalesProduct.class)
public class OdmSalesProductVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long productId;
    private String productCode;
    private String productName;
    private Long taskId;
    private String taskCode;
    private String taskName;
    private Long projectId;
    private String projectCode;
    private String projectName;
    private Integer versionNo;
    private String isEffective;
    private BigDecimal moq;
    private String salesUnit;
    private BigDecimal composePrice;
    private String currency;
    private Long sourceProductId;
    private String remark;
    private Date createTime;
    private Boolean referenced;
    private List<OdmSalesProductLineVo> lines;
    private List<OdmSalesProductTierVo> tiers;
}
