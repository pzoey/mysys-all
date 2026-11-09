package org.dromara.metabiz.meta.domain;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.io.Serial; import java.io.Serializable;
@Data @TableName("meta_field")
public class MetaFieldEntity implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  @TableId("field_id") private Long fieldId;
  private Long versionId; private String fieldCode; private String columnName; private String fieldLabel;
  private String dataType; private String widget; private String handlerKey; private String dictType;
  private String refApiCode; private String refLabelField; private String requiredFlag;
  private String searchable; private String sortable; private String listShow; private String formShow;
  private String virtualFlag; private String defaultValue; private Integer orderNum;
  private String extJson; private String remark;
}
