package org.dromara.odm.domain.vo;
import java.util.List;
/** 员工有权读取的客户、历史项目及消息关联任务；列表有明确上限。 */
public record OdmMessageBusinessContextVo(OdmCustomerVo customer,
    List<OdmProjectVo> recentProjects, List<OdmTaskVo> relatedTasks, int projectLimit) {}
