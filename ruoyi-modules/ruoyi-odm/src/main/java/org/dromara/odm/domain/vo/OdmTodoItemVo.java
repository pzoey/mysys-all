package org.dromara.odm.domain.vo;

import lombok.Data;
import java.io.Serial; import java.io.Serializable;

@Data
public class OdmTodoItemVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** task_pending / follow_exec / follow_accept / initiated / collaborated / overdue */
    private String itemKind;
    private String bizType;
    private Long bizId;
    private String title;
    private String code;
    private String status;
    private String statusLabel;
    private Integer overdueDays;
    private Boolean overdueFrozen;
    private Long projectId;
    private String projectName;
    private Long taskId;
    private String taskName;
    private String jumpPath;
}
