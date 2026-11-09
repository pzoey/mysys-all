package org.dromara.metabiz.meta.model;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class MetaPublishResult {
  private Long versionId;
  private List<String> warnings = new ArrayList<>();
  private List<String> errors = new ArrayList<>();
  public boolean ok() { return errors == null || errors.isEmpty(); }
}
