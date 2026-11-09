package org.dromara.metabiz.meta.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.metabiz.meta.domain.*;
import org.dromara.metabiz.meta.mapper.*;
import org.dromara.metabiz.meta.model.MetaDraftBundle;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * 对象设计器：仅编辑草稿版本；已发布内容只读。
 */
@Service
@RequiredArgsConstructor
public class MetaDesignerService {

    private final MetaObjectMapper objectMapper;
    private final MetaObjectVersionMapper versionMapper;
    private final MetaFieldMapper fieldMapper;
    private final MetaRelationMapper relationMapper;
    private final MetaActionMapper actionMapper;
    private final MetaViewMapper viewMapper;
    private final MetaDefinitionService definitionService;
    private final MetaLifecycleService lifecycleService;

    public List<MetaObjectEntity> listObjects() {
        return objectMapper.selectList(Wrappers.<MetaObjectEntity>lambdaQuery().orderByAsc(MetaObjectEntity::getApiCode));
    }

    public MetaDraftBundle loadDraft(String apiCode) {
        MetaObjectEntity obj = definitionService.requireObject(apiCode);
        Long draftId = lifecycleService.ensureDraft(apiCode);
        obj = definitionService.requireObject(apiCode);
        return loadVersionBundle(obj, draftId);
    }

    public MetaDraftBundle loadVersion(String apiCode, Long versionId) {
        MetaObjectEntity obj = definitionService.requireObject(apiCode);
        MetaObjectVersionEntity ver = versionMapper.selectById(versionId);
        if (ver == null || !ver.getObjectId().equals(obj.getObjectId())) {
            throw new ServiceException("版本不存在");
        }
        return loadVersionBundle(obj, versionId);
    }

    private MetaDraftBundle loadVersionBundle(MetaObjectEntity obj, Long versionId) {
        MetaDraftBundle b = new MetaDraftBundle();
        b.setObject(obj);
        b.setVersion(versionMapper.selectById(versionId));
        List<MetaFieldEntity> fields = fieldMapper.selectList(Wrappers.<MetaFieldEntity>lambdaQuery()
            .eq(MetaFieldEntity::getVersionId, versionId).orderByAsc(MetaFieldEntity::getOrderNum));
        fields.sort(Comparator.comparing(f -> f.getOrderNum() == null ? 0 : f.getOrderNum()));
        b.setFields(fields);
        b.setRelations(relationMapper.selectList(Wrappers.<MetaRelationEntity>lambdaQuery()
            .eq(MetaRelationEntity::getVersionId, versionId).orderByAsc(MetaRelationEntity::getOrderNum)));
        b.setActions(actionMapper.selectList(Wrappers.<MetaActionEntity>lambdaQuery()
            .eq(MetaActionEntity::getVersionId, versionId).orderByAsc(MetaActionEntity::getOrderNum)));
        b.setViews(viewMapper.selectList(Wrappers.<MetaViewEntity>lambdaQuery()
            .eq(MetaViewEntity::getVersionId, versionId)));
        return b;
    }

    /** 更新对象级属性（非版本化：名称/范围/handlers/状态等）。表名/主键仅草稿未发布前允许改。 */
    @Transactional(rollbackFor = Exception.class)
    public void updateObject(String apiCode, MetaObjectEntity patch) {
        MetaObjectEntity obj = definitionService.requireObject(apiCode);
        if (patch.getObjectName() != null) obj.setObjectName(patch.getObjectName());
        if (patch.getRecordScope() != null) obj.setRecordScope(patch.getRecordScope());
        if (patch.getRecordHandlers() != null) obj.setRecordHandlers(patch.getRecordHandlers());
        if (patch.getRemark() != null) obj.setRemark(patch.getRemark());
        if (patch.getStatus() != null) obj.setStatus(patch.getStatus());
        if (patch.getLogicDeleteColumn() != null) obj.setLogicDeleteColumn(patch.getLogicDeleteColumn());
        // 表名/主键：有草稿时允许调整（发布前）
        if (obj.getDraftVersionId() != null) {
            if (patch.getTableName() != null) obj.setTableName(patch.getTableName());
            if (patch.getPkColumn() != null) obj.setPkColumn(patch.getPkColumn());
        }
        objectMapper.updateById(obj);
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveDraftBundle(String apiCode, MetaDraftBundle bundle) {
        MetaObjectEntity obj = definitionService.requireObject(apiCode);
        Long draftId = lifecycleService.ensureDraft(apiCode);
        MetaObjectVersionEntity draft = versionMapper.selectById(draftId);
        if (draft == null || !"draft".equals(draft.getPublishStatus())) {
            throw new ServiceException("当前无可用草稿");
        }
        if (bundle.getObject() != null) {
            updateObject(apiCode, bundle.getObject());
        }
        // 全量替换草稿子表（简单可靠）
        fieldMapper.delete(Wrappers.<MetaFieldEntity>lambdaQuery().eq(MetaFieldEntity::getVersionId, draftId));
        relationMapper.delete(Wrappers.<MetaRelationEntity>lambdaQuery().eq(MetaRelationEntity::getVersionId, draftId));
        actionMapper.delete(Wrappers.<MetaActionEntity>lambdaQuery().eq(MetaActionEntity::getVersionId, draftId));
        viewMapper.delete(Wrappers.<MetaViewEntity>lambdaQuery().eq(MetaViewEntity::getVersionId, draftId));

        if (bundle.getFields() != null) {
            int i = 0;
            for (MetaFieldEntity f : bundle.getFields()) {
                f.setFieldId(IdGeneratorUtil.nextLongId());
                f.setVersionId(draftId);
                if (f.getOrderNum() == null) f.setOrderNum(i * 10);
                i++;
                fieldMapper.insert(f);
            }
        }
        if (bundle.getRelations() != null) {
            int i = 0;
            for (MetaRelationEntity r : bundle.getRelations()) {
                r.setRelationId(IdGeneratorUtil.nextLongId());
                r.setVersionId(draftId);
                if (r.getOrderNum() == null) r.setOrderNum(i++);
                relationMapper.insert(r);
            }
        }
        if (bundle.getActions() != null) {
            int i = 0;
            for (MetaActionEntity a : bundle.getActions()) {
                a.setActionId(IdGeneratorUtil.nextLongId());
                a.setVersionId(draftId);
                if (a.getOrderNum() == null) a.setOrderNum(i++);
                actionMapper.insert(a);
            }
        }
        if (bundle.getViews() != null) {
            for (MetaViewEntity v : bundle.getViews()) {
                v.setViewId(IdGeneratorUtil.nextLongId());
                v.setVersionId(draftId);
                viewMapper.insert(v);
            }
        }
    }
}
