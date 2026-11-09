package org.dromara.base.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * 物料大类 base_feature_group（对应 ERP FEATURE_GROUP）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("base_feature_group")
public class BaseFeatureGroup extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "group_id")
    private Long groupId;

    private String groupCode;

    private String groupName;

    private Integer orderNum;

    /** 状态（0正常 1停用） */
    private String status;

    private String remark;

    @TableLogic
    private String delFlag;
}
