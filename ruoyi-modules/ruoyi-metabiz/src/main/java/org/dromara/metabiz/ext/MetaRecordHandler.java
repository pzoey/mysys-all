package org.dromara.metabiz.ext;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import java.util.Map;
public interface MetaRecordHandler {
  String handlerKey();
  default void beforePersist(PublishedMeta meta, Map<String, Object> row, boolean insert) {}
  default void afterPersist(PublishedMeta meta, Map<String, Object> row, boolean insert) {}
  default void afterLoad(PublishedMeta meta, Map<String, Object> row) {}
}
