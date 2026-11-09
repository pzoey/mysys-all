package org.dromara.metabiz.meta.service;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.metabiz.meta.domain.*;
import org.dromara.metabiz.meta.mapper.*;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
/**
 * 运行时按 apiCode + 发布版本缓存；发布成功刷新。
 */
@Service @RequiredArgsConstructor
public class MetaDefinitionService {
  public static final String CACHE_PREFIX = "metabiz:published:";
  private final MetaObjectMapper objectMapper;
  private final MetaObjectVersionMapper versionMapper;
  private final MetaFieldMapper fieldMapper;
  private final MetaRelationMapper relationMapper;
  private final MetaActionMapper actionMapper;
  private final MetaViewMapper viewMapper;
  private final MetaViewAssignMapper viewAssignMapper;
  private final ConcurrentHashMap<String, PublishedMeta> local = new ConcurrentHashMap<>();

  public PublishedMeta requirePublished(String apiCode) {
    PublishedMeta cached = local.get(apiCode);
    if (cached != null) return cached;
    PublishedMeta fromRedis = RedisUtils.getCacheObject(CACHE_PREFIX + apiCode);
    if (fromRedis != null) { local.put(apiCode, fromRedis); return fromRedis; }
    PublishedMeta loaded = loadPublished(apiCode);
    local.put(apiCode, loaded);
    RedisUtils.setCacheObject(CACHE_PREFIX + apiCode, loaded, Duration.ofHours(24));
    return loaded;
  }

  public void evict(String apiCode) {
    local.remove(apiCode);
    RedisUtils.deleteObject(CACHE_PREFIX + apiCode);
  }

  public MetaObjectEntity requireObject(String apiCode) {
    MetaObjectEntity obj = objectMapper.selectOne(Wrappers.<MetaObjectEntity>lambdaQuery().eq(MetaObjectEntity::getApiCode, apiCode));
    if (obj == null || !"0".equals(obj.getStatus())) throw new ServiceException("业务对象不存在或已停用: " + apiCode);
    return obj;
  }

  public java.util.List<MetaObjectEntity> listObjects() {
    return objectMapper.selectList(com.baomidou.mybatisplus.core.toolkit.Wrappers.<MetaObjectEntity>lambdaQuery()
      .orderByAsc(MetaObjectEntity::getApiCode));
  }


  private PublishedMeta loadPublished(String apiCode) {
    MetaObjectEntity obj = requireObject(apiCode);
    if (obj.getPublishedVersionId() == null) throw new ServiceException("对象尚未发布: " + apiCode);
    MetaObjectVersionEntity ver = versionMapper.selectById(obj.getPublishedVersionId());
    if (ver == null || !"published".equals(ver.getPublishStatus())) {
      throw new ServiceException("发布版本无效: " + apiCode);
    }
    PublishedMeta meta = new PublishedMeta();
    meta.setObject(obj);
    meta.setVersion(ver);
    List<MetaFieldEntity> fields = fieldMapper.selectList(Wrappers.<MetaFieldEntity>lambdaQuery()
      .eq(MetaFieldEntity::getVersionId, ver.getVersionId()).orderByAsc(MetaFieldEntity::getOrderNum));
    fields.sort(Comparator.comparing(f -> f.getOrderNum() == null ? 0 : f.getOrderNum()));
    meta.setFields(fields);
    meta.setRelations(relationMapper.selectList(Wrappers.<MetaRelationEntity>lambdaQuery()
      .eq(MetaRelationEntity::getVersionId, ver.getVersionId()).orderByAsc(MetaRelationEntity::getOrderNum)));
    meta.setActions(actionMapper.selectList(Wrappers.<MetaActionEntity>lambdaQuery()
      .eq(MetaActionEntity::getVersionId, ver.getVersionId()).orderByAsc(MetaActionEntity::getOrderNum)));
    meta.setViews(viewMapper.selectList(Wrappers.<MetaViewEntity>lambdaQuery()
      .eq(MetaViewEntity::getVersionId, ver.getVersionId())));
    meta.setViewAssigns(viewAssignMapper.selectList(Wrappers.<MetaViewAssignEntity>lambdaQuery()
      .eq(MetaViewAssignEntity::getVersionId, ver.getVersionId())));
    return meta;
  }
}
