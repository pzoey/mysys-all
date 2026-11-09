package org.dromara.metabiz.workflow.handler;

import lombok.RequiredArgsConstructor;
import org.dromara.metabiz.ext.MetaRecordHandler;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.dromara.metabiz.workflow.service.IMetaWorkflowService;
import org.dromara.metabiz.workflow.service.WorkflowLockService;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * recordHandlers=workflowGuard；主行锁。
 * MetaRuntimeService 在存在启用绑定时也会自动调用本锁（含子表），不依赖对象是否配置了该 key。
 */
@Component
@RequiredArgsConstructor
public class WorkflowGuardRecordHandler implements MetaRecordHandler {

    private final WorkflowLockService lockService;
    private final IMetaWorkflowService workflowService;

    @Override
    public String handlerKey() {
        return "workflowGuard";
    }

    @Override
    public void beforePersist(PublishedMeta meta, Map<String, Object> row, boolean insert) {
        String api = meta.getObject().getApiCode();
        if (!workflowService.hasEnabledBinding(api)) {
            // 可能作为子表：检查父锁
            lockService.assertChildWritable(api, row);
            return;
        }
        if (insert) {
            return; // 新建主行不锁
        }
        Object id = row.get(pk(meta));
        if (id != null) {
            lockService.assertMainWritable(api, id);
        }
    }

    private String pk(PublishedMeta meta) {
        String pkCol = meta.getObject().getPkColumn();
        for (var f : meta.getFields()) {
            if (pkCol.equals(f.getColumnName())) return f.getFieldCode();
        }
        return pkCol;
    }
}
