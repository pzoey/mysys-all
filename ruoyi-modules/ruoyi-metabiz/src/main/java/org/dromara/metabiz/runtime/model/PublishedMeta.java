package org.dromara.metabiz.runtime.model;
import lombok.Data;
import org.dromara.metabiz.meta.domain.*;
import java.io.Serial; import java.io.Serializable; import java.util.*;
@Data
public class PublishedMeta implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  private MetaObjectEntity object;
  private MetaObjectVersionEntity version;
  private List<MetaFieldEntity> fields = new ArrayList<>();
  private List<MetaRelationEntity> relations = new ArrayList<>();
  private List<MetaActionEntity> actions = new ArrayList<>();
  private List<MetaViewEntity> views = new ArrayList<>();
  private List<MetaViewAssignEntity> viewAssigns = new ArrayList<>();

  public MetaFieldEntity fieldByCode(String code) {
    return fields.stream().filter(f -> Objects.equals(f.getFieldCode(), code)).findFirst().orElse(null);
  }
  public Set<String> physicalColumns() {
    Set<String> cols = new LinkedHashSet<>();
    for (MetaFieldEntity f : fields) {
      if (!"1".equals(f.getVirtualFlag()) && f.getColumnName() != null && !f.getColumnName().isBlank()) {
        cols.add(f.getColumnName());
      }
    }
    return cols;
  }
  public Map<String, String> fieldCodeToColumn() {
    Map<String, String> map = new LinkedHashMap<>();
    for (MetaFieldEntity f : fields) {
      if (!"1".equals(f.getVirtualFlag()) && f.getColumnName() != null && !f.getColumnName().isBlank()) {
        map.put(f.getFieldCode(), f.getColumnName());
      }
    }
    return map;
  }
}
