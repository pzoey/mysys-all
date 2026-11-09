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
 * 品号/物料 base_item（对应 ERP ITEM）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("base_item")
public class BaseItem extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "item_id")
    private Long itemId;

    private String itemCode;
    private String itemName;
    private String spec;
    private String summary;
    private Long featureGroupId;
    /** 主图 OSS ID */
    private Long coverOssId;
    private BigDecimal lengthMm;
    private BigDecimal widthMm;
    private BigDecimal heightMm;
    private BigDecimal weightKg;
    private String unit;
    private String status;
    private String remark;

    @TableLogic
    private String delFlag;
}
