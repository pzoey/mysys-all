package org.dromara.base.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * 品号相册关系 base_item_image
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("base_item_image")
public class BaseItemImage extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "image_id")
    private Long imageId;

    private Long itemId;
    private Long ossId;
    private Integer sortNum;
    /** Y/N */
    private String isCover;
    private String remark;

    @TableLogic
    private String delFlag;
}
