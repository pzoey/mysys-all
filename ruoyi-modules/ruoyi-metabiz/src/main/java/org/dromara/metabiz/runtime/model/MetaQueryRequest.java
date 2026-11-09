package org.dromara.metabiz.runtime.model;
import lombok.Data;
import java.util.ArrayList; import java.util.List;
@Data
public class MetaQueryRequest {
  private List<Filter> filters = new ArrayList<>();
  private List<Sort> sorts = new ArrayList<>();
  private Integer pageNum = 1;
  private Integer pageSize = 10;
  @Data public static class Filter { private String field; private String op; private Object value; private Object valueTo; }
  @Data public static class Sort { private String field; private String order; }
}
