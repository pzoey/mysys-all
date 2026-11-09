package org.dromara.base.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.base.domain.BaseBom;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AutoMapper(target = BaseBom.class)
public class BaseBomVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long bomId;
    private Long parentItemId;
    private String parentItemCode;
    private String parentItemName;
    private Long childItemId;
    private String childItemCode;
    private String childItemName;
    private BigDecimal quantity;
    private String unit;
    private Integer orderNum;
    private String status;
    private String remark;
    private LocalDateTime createTime;
}
