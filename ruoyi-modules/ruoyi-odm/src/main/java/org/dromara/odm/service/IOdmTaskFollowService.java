package org.dromara.odm.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.OdmTaskFollowBo;
import org.dromara.odm.domain.vo.OdmFollowWorkflowMigrateVo;
import org.dromara.odm.domain.vo.OdmTaskFollowVo;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface IOdmTaskFollowService {
    OdmTaskFollowVo queryById(Long id);

    PageResult<OdmTaskFollowVo> queryPageList(OdmTaskFollowBo bo, PageQuery pageQuery);

    List<OdmTaskFollowVo> queryList(OdmTaskFollowBo bo);

    Boolean insertByBo(OdmTaskFollowBo bo);

    Boolean updateByBo(OdmTaskFollowBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /** 矩阵可用跟进类型；advance=true 走特权口径 */
    List<Map<String, String>> availableTypes(Long taskId, boolean advance);

    /** 特权提前开单 */
    Boolean advanceCreate(OdmTaskFollowBo bo);

    Boolean changeExecStatus(Long followId, String targetStatus);

    Boolean submitAccept(Long followId);

    Boolean accept(Long followId, boolean pass, String note);

    Boolean cancel(Long followId);

    /** 将历史未结跟进接入 Warm-Flow，可重复执行 */
    OdmFollowWorkflowMigrateVo migrateWorkflow();
}

