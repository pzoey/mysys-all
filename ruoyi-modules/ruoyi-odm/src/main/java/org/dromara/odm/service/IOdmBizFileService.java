package org.dromara.odm.service;
import org.dromara.odm.domain.bo.OdmBizFileBo;
import org.dromara.odm.domain.vo.OdmBizFileVo;
import java.util.Collection;
import java.util.List;
public interface IOdmBizFileService {
    List<OdmBizFileVo> listByBiz(String bizType, Long bizId);
    Boolean insertByBo(OdmBizFileBo bo);
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
