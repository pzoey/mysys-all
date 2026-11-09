package org.dromara.base.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.base.domain.BaseItem;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AutoMapper(target = BaseItem.class)
public class BaseItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long itemId;
    private String itemCode;
    private String itemName;
    private String spec;
    private String summary;
    private Long featureGroupId;
    private String featureGroupName;
    private Long coverOssId;

    @Translation(type = TransConstant.OSS_ID_TO_URL, mapper = "coverOssId")
    private String coverUrl;

    private BigDecimal lengthMm;
    private BigDecimal widthMm;
    private BigDecimal heightMm;
    private BigDecimal weightKg;
    private String unit;
    private String status;
    private String remark;
    private LocalDateTime createTime;

    private List<BaseItemImageVo> images;
}
