package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmOrderDemand;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

@Data
@AutoMapper(target = OdmOrderDemand.class)
public class OdmOrderDemandVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long demandId;
    private String demandCode;
    private Long taskId;
    private String taskCode;
    private String taskName;
    private Long projectId;
    private String projectCode;
    private String projectName;
    private String poNum;
    private LocalDate orderDate;
    private LocalDate requestDeliveryDate;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private String currency;
    private String remark;
    private Date createTime;
    private Boolean referenced;
    private List<OdmOrderDemandLineVo> lines;
}
