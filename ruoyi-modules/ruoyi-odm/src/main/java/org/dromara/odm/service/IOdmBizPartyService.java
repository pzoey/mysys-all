package org.dromara.odm.service;

import org.dromara.odm.domain.bo.OdmBizPartyBo;
import org.dromara.odm.domain.vo.OdmBizPartyVo;

import java.util.Collection;
import java.util.List;

public interface IOdmBizPartyService {
    List<OdmBizPartyVo> listByBiz(String bizType, Long bizId);
    Boolean insertByBo(OdmBizPartyBo bo);
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
    Boolean replaceCollaborators(String bizType, Long bizId, List<Long> userIds);
}
