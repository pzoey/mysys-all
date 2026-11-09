package org.dromara.metabiz.ext.handler;
import lombok.RequiredArgsConstructor;
import org.dromara.metabiz.ext.MetaActionHandler;
import org.dromara.metabiz.runtime.model.MetaActionRequest;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.dromara.metabiz.runtime.service.MetaRuntimeService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import java.util.Map;
@Component
@RequiredArgsConstructor
public class ItemAlbumRefreshActionHandler implements MetaActionHandler {
  private final ItemAlbumFieldHandler itemAlbumFieldHandler;
  private final ObjectProvider<MetaRuntimeService> runtimeService;
  @Override public String handlerKey() { return "itemAlbumRefresh"; }
  @Override
  public Object handle(PublishedMeta meta, MetaActionRequest request) {
    Map<String, Object> row = runtimeService.getObject().get(meta.getObject().getApiCode(), request.getId());
    itemAlbumFieldHandler.enrichLoad(meta, row);
    return row.get("imageOssIds");
  }
}
