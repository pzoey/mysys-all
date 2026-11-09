package org.dromara.metabiz.ext.registry;
import org.dromara.metabiz.ext.MetaActionHandler;
import org.dromara.metabiz.ext.MetaFieldHandler;
import org.dromara.metabiz.ext.MetaRecordHandler;
import org.springframework.stereotype.Component;
import java.util.HashMap; import java.util.List; import java.util.Map;
@Component
public class MetaHandlerRegistry {
  private final Map<String, MetaFieldHandler> fieldHandlers = new HashMap<>();
  private final Map<String, MetaActionHandler> actionHandlers = new HashMap<>();
  private final Map<String, MetaRecordHandler> recordHandlers = new HashMap<>();
  public MetaHandlerRegistry(List<MetaFieldHandler> fields, List<MetaActionHandler> actions, List<MetaRecordHandler> records) {
    if (fields != null) for (MetaFieldHandler h : fields) fieldHandlers.put(h.handlerKey(), h);
    if (actions != null) for (MetaActionHandler h : actions) actionHandlers.put(h.handlerKey(), h);
    if (records != null) for (MetaRecordHandler h : records) recordHandlers.put(h.handlerKey(), h);
  }
  public MetaFieldHandler field(String key) { return key == null ? null : fieldHandlers.get(key); }
  public MetaActionHandler action(String key) { return key == null ? null : actionHandlers.get(key); }
  public MetaRecordHandler record(String key) { return key == null ? null : recordHandlers.get(key); }
}
