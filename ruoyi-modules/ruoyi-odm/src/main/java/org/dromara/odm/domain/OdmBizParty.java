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
@TableName("odm_biz_party")
public class OdmBizParty extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "party_id")
    private Long partyId;
    private String bizType;
    private Long bizId;
    private String roleType;
    private Long userId;
    private String remark;
    @TableLogic
    private String delFlag;
}
