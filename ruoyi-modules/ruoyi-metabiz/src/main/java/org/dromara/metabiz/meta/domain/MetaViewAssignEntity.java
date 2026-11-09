package org.dromara.metabiz.meta.domain;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.io.Serial; import java.io.Serializable;
@Data @TableName("meta_view_assign")
public class MetaViewAssignEntity implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  @TableId("assign_id") private Long assignId;
  private Long versionId;
  private Long roleId;
  private String viewType;
  private String viewCode;
  private String remark;
}
