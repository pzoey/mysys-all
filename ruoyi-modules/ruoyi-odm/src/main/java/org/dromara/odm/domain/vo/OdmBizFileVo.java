package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.odm.domain.OdmBizFile;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
@AutoMapper(target = OdmBizFile.class)
public class OdmBizFileVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long fileId;
    private String bizType;
    private Long bizId;
    private Long ossId;
    @Translation(type = TransConstant.OSS_ID_TO_URL, mapper = "ossId")
    private String url;
    private String fileNameSnapshot;
    private Integer sortNum;
    private Date createTime;
}
