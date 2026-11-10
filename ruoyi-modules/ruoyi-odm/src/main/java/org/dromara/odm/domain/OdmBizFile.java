package org.dromara.odm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("odm_biz_file")
public class OdmBizFile extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "file_id")
    private Long fileId;
    private String bizType;
    private Long bizId;
    private Long ossId;
    private String fileNameSnapshot;
    private Integer sortNum;
    @TableLogic
    private String delFlag;
}
