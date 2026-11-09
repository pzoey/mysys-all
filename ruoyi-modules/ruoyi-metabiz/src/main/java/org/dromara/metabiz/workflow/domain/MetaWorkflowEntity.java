package org.dromara.metabiz.workflow.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("meta_workflow")
public class MetaWorkflowEntity extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId("workflow_id") private Long workflowId;
    private String flowCode;
    private String apiCode;
    private Long definitionId;
    /** 1 启用 0 未启用 */
    private String enabled;
    private String titleField;
    private String codeField;
    private String variableFields;
    private String approveForm;
    private String remark;
    @TableLogic private String delFlag;
}
