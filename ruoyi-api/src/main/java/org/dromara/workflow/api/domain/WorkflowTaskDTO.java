package org.dromara.workflow.api.domain;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 流程当前待办任务（供业务模块校准办理人和待办使用）。
 */
@Data
public class WorkflowTaskDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long taskId;

    private Long instanceId;

    private String nodeCode;

    private String nodeName;

    private List<Long> assigneeIds = new ArrayList<>();
}
