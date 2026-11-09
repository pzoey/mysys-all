package org.dromara.metabiz.workflow.service;

import org.dromara.metabiz.workflow.domain.MetaWorkflowEntity;
import org.dromara.metabiz.workflow.model.MetaWorkflowBindRequest;

import java.util.List;
import java.util.Optional;

public interface IMetaWorkflowService {
    MetaWorkflowEntity getByFlowCode(String flowCode);
    Optional<MetaWorkflowEntity> findEnabledByFlowCode(String flowCode);
    List<MetaWorkflowEntity> listByApiCode(String apiCode);
    boolean hasEnabledBinding(String apiCode);
    MetaWorkflowEntity saveBind(MetaWorkflowBindRequest req);
    MetaWorkflowEntity enable(String flowCode, boolean enabled);
    void syncFormPath(String flowCode, Long definitionId);
    List<String> validateApproveFormFields(String apiCode, String approveFormJson);
}
