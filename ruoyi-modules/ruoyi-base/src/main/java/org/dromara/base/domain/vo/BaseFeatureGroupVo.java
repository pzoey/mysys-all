package org.dromara.base.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.base.domain.BaseFeatureGroup;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@AutoMapper(target = BaseFeatureGroup.class)
public class BaseFeatureGroupVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long groupId;
    private String groupCode;
    private String groupName;
    private Integer orderNum;
    private String status;
    private String remark;
    private LocalDateTime createTime;
}
