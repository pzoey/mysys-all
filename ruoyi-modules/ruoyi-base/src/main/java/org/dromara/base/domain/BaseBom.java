package org.dromara.base.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * BOM 明细 base_bom（对应 ERP BOM 物料组成）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("base_bom")
public class BaseBom extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "bom_id")
    private Long bomId;

    private Long parentItemId;
    private Long childItemId;
    private BigDecimal quantity;
    private String unit;
    private Integer orderNum;
    private String status;
    private String remark;

    @TableLogic
    private String delFlag;
}
