package org.dromara.odm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("odm_order_demand")
public class OdmOrderDemand extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "demand_id")
    private Long demandId;
    private String demandCode;
    private Long taskId;
    private Long projectId;
    private String poNum;
    private LocalDate orderDate;
    private LocalDate requestDeliveryDate;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private String currency;
    private String remark;
    @TableLogic
    private String delFlag;
}
