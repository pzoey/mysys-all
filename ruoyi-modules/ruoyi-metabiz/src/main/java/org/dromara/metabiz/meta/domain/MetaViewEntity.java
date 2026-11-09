package org.dromara.metabiz.meta.domain;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.io.Serial; import java.io.Serializable;
@Data @TableName("meta_view")
public class MetaViewEntity implements Serializable {
  @Serial private static final long serialVersionUID = 1L;
  @TableId("view_id") private Long viewId;
  private Long versionId;
  private String viewCode;
  private String viewType;
  /** 同一 version_id + view_type 下有且仅一个为 "1" */
  private String isDefault;
  private String layoutJson;
  private String remark;
}
