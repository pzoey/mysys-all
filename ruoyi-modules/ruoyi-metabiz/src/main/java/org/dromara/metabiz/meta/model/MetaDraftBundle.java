package org.dromara.metabiz.meta.model;
import lombok.Data;
import org.dromara.metabiz.meta.domain.*;
import java.util.ArrayList;
import java.util.List;

@Data
public class MetaDraftBundle {
  private MetaObjectEntity object;
  private MetaObjectVersionEntity version;
  private List<MetaFieldEntity> fields = new ArrayList<>();
  private List<MetaRelationEntity> relations = new ArrayList<>();
  private List<MetaActionEntity> actions = new ArrayList<>();
  private List<MetaViewEntity> views = new ArrayList<>();
  private List<MetaViewAssignEntity> viewAssigns = new ArrayList<>();
}
