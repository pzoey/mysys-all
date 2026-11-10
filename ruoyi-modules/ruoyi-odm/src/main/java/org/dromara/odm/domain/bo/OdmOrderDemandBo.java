package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmOrderDemand;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@AutoMapper(target = OdmOrderDemand.class, reverseConvertGenerate = false)
public class OdmOrderDemandBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    @NotNull(message = "订单需求ID不能为空", groups = EditGroup.class)
    private Long demandId;
    private String demandCode;
    @NotNull(message = "所属线索任务不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long taskId;
    private Long projectId;
    private String poNum;
    private LocalDate orderDate;
    private LocalDate requestDeliveryDate;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private String currency;
    private String remark;
    private List<OdmOrderDemandLineBo> lines;
}
