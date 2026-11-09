package org.dromara.metabiz.runtime.model;
import lombok.Data;
import java.util.HashMap; import java.util.Map;
@Data
public class MetaActionRequest {
  private Object id;
  private Map<String, Object> params = new HashMap<>();
}
