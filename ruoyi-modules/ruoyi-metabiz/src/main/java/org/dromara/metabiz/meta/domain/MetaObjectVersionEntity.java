package org.dromara.metabiz.meta.domain;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data; import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.io.Serial; import java.time.LocalDateTime;
@Data @EqualsAndHashCode(callSuper = true) @TableName("meta_object_version")
public class MetaObjectVersionEntity extends BaseEntity {
  @Serial private static final long serialVersionUID = 1L;
  @TableId("version_id") private Long versionId;
  private Long objectId; private Integer versionNo; private String publishStatus;
  private Long basedOnVersionId; private LocalDateTime publishedAt; private Long publishedBy;
  private String remark; @TableLogic private String delFlag;
}
