package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmBizParty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
@AutoMapper(target = OdmBizParty.class)
public class OdmBizPartyVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long partyId;
    private String bizType;
    private Long bizId;
    private String roleType;
    private Long userId;
    private String userName;
    private String remark;
    private Date createTime;
}
