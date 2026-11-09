package org.dromara.metabiz.meta.service;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.metabiz.meta.domain.*;
import org.dromara.metabiz.meta.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
/**
 * 已发布不可就地改：变更基于已发布建草稿；支持发布与回滚。
 */
@Service @RequiredArgsConstructor
public class MetaLifecycleService {
  private final MetaObjectMapper objectMapper;
  private final MetaObjectVersionMapper versionMapper;
  private final MetaFieldMapper fieldMapper;
  private final MetaRelationMapper relationMapper;
  private final MetaActionMapper actionMapper;
  private final MetaViewMapper viewMapper;
  private final MetaViewAssignMapper viewAssignMapper;
  private final MetaDefinitionService definitionService;
  private final MetaPublishValidator publishValidator;

  public List<MetaObjectVersionEntity> history(String apiCode) {
    MetaObjectEntity obj = definitionService.requireObject(apiCode);
    return versionMapper.selectList(Wrappers.<MetaObjectVersionEntity>lambdaQuery()
      .eq(MetaObjectVersionEntity::getObjectId, obj.getObjectId())
      .orderByDesc(MetaObjectVersionEntity::getVersionNo));
  }

  @Transactional(rollbackFor = Exception.class)
  public Long ensureDraft(String apiCode) {
    MetaObjectEntity obj = definitionService.requireObject(apiCode);
    if (obj.getDraftVersionId() != null) {
      MetaObjectVersionEntity draft = versionMapper.selectById(obj.getDraftVersionId());
      if (draft != null && "draft".equals(draft.getPublishStatus())) return draft.getVersionId();
    }
    if (obj.getPublishedVersionId() == null) throw new ServiceException("无已发布版本，无法建草稿");
    Long draftId = cloneVersion(obj, obj.getPublishedVersionId(), "draft");
    obj.setDraftVersionId(draftId);
    objectMapper.updateById(obj);
    return draftId;
  }

  @Transactional(rollbackFor = Exception.class)
  public Long publish(String apiCode) {
    MetaObjectEntity obj = definitionService.requireObject(apiCode);
    if (obj.getDraftVersionId() == null) throw new ServiceException("无草稿可发布");
    MetaObjectVersionEntity draft = versionMapper.selectById(obj.getDraftVersionId());
    if (draft == null || !"draft".equals(draft.getPublishStatus())) throw new ServiceException("草稿状态异常");
    // 发布校验
    org.dromara.metabiz.meta.model.MetaDraftBundle bundle = new org.dromara.metabiz.meta.model.MetaDraftBundle();
    bundle.setObject(obj);
    bundle.setVersion(draft);
    bundle.setFields(fieldMapper.selectList(Wrappers.<MetaFieldEntity>lambdaQuery().eq(MetaFieldEntity::getVersionId, draft.getVersionId())));
    bundle.setRelations(relationMapper.selectList(Wrappers.<MetaRelationEntity>lambdaQuery().eq(MetaRelationEntity::getVersionId, draft.getVersionId())));
    bundle.setActions(actionMapper.selectList(Wrappers.<MetaActionEntity>lambdaQuery().eq(MetaActionEntity::getVersionId, draft.getVersionId())));
    bundle.setViews(viewMapper.selectList(Wrappers.<MetaViewEntity>lambdaQuery().eq(MetaViewEntity::getVersionId, draft.getVersionId())));
    bundle.setViewAssigns(viewAssignMapper.selectList(Wrappers.<MetaViewAssignEntity>lambdaQuery().eq(MetaViewAssignEntity::getVersionId, draft.getVersionId())));
    var check = publishValidator.validate(bundle);
    if (!check.ok()) throw new ServiceException("发布校验失败: " + String.join("; ", check.getErrors()));
    if (obj.getPublishedVersionId() != null) {
      MetaObjectVersionEntity old = versionMapper.selectById(obj.getPublishedVersionId());
      if (old != null) {
        old.setPublishStatus("archived");
        versionMapper.updateById(old);
      }
    }
    draft.setPublishStatus("published");
    draft.setPublishedAt(LocalDateTime.now());
    draft.setPublishedBy(LoginHelper.getUserId());
    versionMapper.updateById(draft);
    obj.setPublishedVersionId(draft.getVersionId());
    obj.setDraftVersionId(null);
    objectMapper.updateById(obj);
    definitionService.evict(apiCode);
    return draft.getVersionId();
  }

  /** 回滚：以历史版本为基新建一版并直接发布（旧发布归档）。 */
  @Transactional(rollbackFor = Exception.class)
  public Long rollback(String apiCode, Long historyVersionId) {
    MetaObjectEntity obj = definitionService.requireObject(apiCode);
    MetaObjectVersionEntity hist = versionMapper.selectById(historyVersionId);
    if (hist == null || !hist.getObjectId().equals(obj.getObjectId())) throw new ServiceException("历史版本不存在");
    if (!"published".equals(hist.getPublishStatus()) && !"archived".equals(hist.getPublishStatus())) {
      throw new ServiceException("只能从已发布/归档版本回滚");
    }
    Long newId = cloneVersion(obj, historyVersionId, "published");
    MetaObjectVersionEntity neu = versionMapper.selectById(newId);
    neu.setPublishedAt(LocalDateTime.now());
    neu.setPublishedBy(LoginHelper.getUserId());
    neu.setRemark("rollback from " + historyVersionId);
    versionMapper.updateById(neu);
    if (obj.getPublishedVersionId() != null) {
      MetaObjectVersionEntity old = versionMapper.selectById(obj.getPublishedVersionId());
      if (old != null) { old.setPublishStatus("archived"); versionMapper.updateById(old); }
    }
    if (obj.getDraftVersionId() != null) {
      MetaObjectVersionEntity draft = versionMapper.selectById(obj.getDraftVersionId());
      if (draft != null && "draft".equals(draft.getPublishStatus())) {
        draft.setPublishStatus("archived");
        versionMapper.updateById(draft);
      }
    }
    obj.setPublishedVersionId(newId);
    obj.setDraftVersionId(null);
    objectMapper.updateById(obj);
    definitionService.evict(apiCode);
    return newId;
  }

  private Long cloneVersion(MetaObjectEntity obj, Long sourceVersionId, String status) {
    Integer maxNo = versionMapper.selectList(Wrappers.<MetaObjectVersionEntity>lambdaQuery()
      .eq(MetaObjectVersionEntity::getObjectId, obj.getObjectId()))
      .stream().map(MetaObjectVersionEntity::getVersionNo).max(Integer::compareTo).orElse(0);
    Long newVersionId = IdGeneratorUtil.nextLongId();
    MetaObjectVersionEntity ver = new MetaObjectVersionEntity();
    ver.setVersionId(newVersionId);
    ver.setObjectId(obj.getObjectId());
    ver.setVersionNo(maxNo + 1);
    ver.setPublishStatus(status);
    ver.setBasedOnVersionId(sourceVersionId);
    ver.setCreateTime(LocalDateTime.now());
    ver.setCreateBy(LoginHelper.getUserId());
    ver.setDelFlag("0");
    versionMapper.insert(ver);

    for (MetaFieldEntity f : fieldMapper.selectList(Wrappers.<MetaFieldEntity>lambdaQuery().eq(MetaFieldEntity::getVersionId, sourceVersionId))) {
      f.setFieldId(IdGeneratorUtil.nextLongId()); f.setVersionId(newVersionId); fieldMapper.insert(f);
    }
    for (MetaRelationEntity r : relationMapper.selectList(Wrappers.<MetaRelationEntity>lambdaQuery().eq(MetaRelationEntity::getVersionId, sourceVersionId))) {
      r.setRelationId(IdGeneratorUtil.nextLongId()); r.setVersionId(newVersionId); relationMapper.insert(r);
    }
    for (MetaActionEntity a : actionMapper.selectList(Wrappers.<MetaActionEntity>lambdaQuery().eq(MetaActionEntity::getVersionId, sourceVersionId))) {
      a.setActionId(IdGeneratorUtil.nextLongId()); a.setVersionId(newVersionId); actionMapper.insert(a);
    }
    for (MetaViewEntity v : viewMapper.selectList(Wrappers.<MetaViewEntity>lambdaQuery().eq(MetaViewEntity::getVersionId, sourceVersionId))) {
      v.setViewId(IdGeneratorUtil.nextLongId()); v.setVersionId(newVersionId);
      if (v.getIsDefault() == null || v.getIsDefault().isBlank()) v.setIsDefault("0");
      viewMapper.insert(v);
    }
    for (MetaViewAssignEntity a : viewAssignMapper.selectList(Wrappers.<MetaViewAssignEntity>lambdaQuery().eq(MetaViewAssignEntity::getVersionId, sourceVersionId))) {
      a.setAssignId(IdGeneratorUtil.nextLongId()); a.setVersionId(newVersionId); viewAssignMapper.insert(a);
    }
    return newVersionId;
  }
}
