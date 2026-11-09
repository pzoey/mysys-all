package org.dromara.metabiz.ext;
import org.dromara.metabiz.runtime.model.MetaActionRequest;
import org.dromara.metabiz.runtime.model.PublishedMeta;
public interface MetaActionHandler {
  String handlerKey();
  Object handle(PublishedMeta meta, MetaActionRequest request);
}
