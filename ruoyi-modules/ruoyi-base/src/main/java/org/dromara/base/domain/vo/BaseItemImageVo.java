package org.dromara.base.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.base.domain.BaseItemImage;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;

import java.io.Serial;
import java.io.Serializable;

@Data
@AutoMapper(target = BaseItemImage.class)
public class BaseItemImageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long imageId;
    private Long itemId;
    private Long ossId;

    @Translation(type = TransConstant.OSS_ID_TO_URL, mapper = "ossId")
    private String url;

    private Integer sortNum;
    private String isCover;
    private String remark;
}
