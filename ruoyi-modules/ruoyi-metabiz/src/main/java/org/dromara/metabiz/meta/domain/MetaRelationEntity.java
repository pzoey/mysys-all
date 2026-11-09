package org.dromara.metabiz.meta.domain;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.io.Serial; import java.io.Serializable;
@Data @TableName("meta_relation")
public class MetaRelationEntity implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  @TableId("relation_id") private Long relationId;
  private Long versionId; private String relationCode; private String targetApiCode;
  private String relationType; private String localField; private String targetField;
  private Integer orderNum; private String remark;
}
