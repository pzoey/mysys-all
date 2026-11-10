package org.dromara.odm.service;
import org.dromara.common.core.domain.PageResult; import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.bo.OdmTaskBo; import org.dromara.odm.domain.vo.OdmTaskVo;
import java.util.Collection; import java.util.List;
public interface IOdmTaskService {
  OdmTaskVo queryById(Long id);
  PageResult<OdmTaskVo> queryPageList(OdmTaskBo bo, PageQuery pageQuery);
  List<OdmTaskVo> queryList(OdmTaskBo bo);
  Boolean insertByBo(OdmTaskBo bo);
  Boolean updateByBo(OdmTaskBo bo);
  Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
  Boolean customerConfirm(Long taskId, String design, String sample, String price, String delivery);
  Boolean changeManageStatus(Long taskId, String manageStatus);
  Boolean changeStage(Long taskId, String businessStage);
}

