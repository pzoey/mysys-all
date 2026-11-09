package org.dromara.metabiz.ext;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import java.util.Map;
public interface MetaFieldHandler {
  String handlerKey();
  default void enrichLoad(PublishedMeta meta, Map<String, Object> row) {}
  default void beforePersist(PublishedMeta meta, Map<String, Object> row, boolean insert) {}
  default void afterPersist(PublishedMeta meta, Map<String, Object> row, boolean insert) {}
}
