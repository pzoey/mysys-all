package org.dromara.odm.service;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.odm.domain.vo.OdmTodoItemVo;
import java.util.Map;
public interface IOdmTodoService {
    Map<String, Long> summary();
    PageResult<OdmTodoItemVo> list(String tab, String itemKind, PageQuery pageQuery);
}
