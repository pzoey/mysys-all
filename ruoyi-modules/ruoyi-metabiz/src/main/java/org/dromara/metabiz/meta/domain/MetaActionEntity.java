package org.dromara.metabiz.meta.domain;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.io.Serial; import java.io.Serializable;
@Data @TableName("meta_action")
public class MetaActionEntity implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  @TableId("action_id") private Long actionId;
  private Long versionId; private String actionCode; private String actionName;
  private String actionType; private String handlerKey; private String permSuffix;
  private Integer orderNum; private String remark; private String extJson;
}
