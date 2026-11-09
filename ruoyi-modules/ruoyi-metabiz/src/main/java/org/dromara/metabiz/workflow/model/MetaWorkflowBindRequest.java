package org.dromara.metabiz.workflow.model;
import lombok.Data;
@Data
public class MetaWorkflowBindRequest {
    private String flowCode;
    private String apiCode;
    private Long definitionId;
    private String titleField;
    private String codeField;
    private String variableFields;
    private String approveForm;
    private String remark;
    /** 是否在缺列时仍强制 enabled=1；默认 false，须 Schema 计划执行后 enable */
    private Boolean forceEnable;
}
