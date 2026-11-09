package org.dromara.metabiz.meta.domain;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.io.Serial;
@Data @EqualsAndHashCode(callSuper = true) @TableName("meta_object")
public class MetaObjectEntity extends BaseEntity {
  @Serial private static final long serialVersionUID = 1L;
  @TableId("object_id") private Long objectId;
  private String apiCode; private String objectName; private String tableName; private String pkColumn;
  private String logicDeleteColumn; private String logicDeleteValue; private String logicNotDeleteValue;
  private String status; private Long publishedVersionId; private Long draftVersionId;
  private String recordHandlers;
  private String recordScope; private String remark; @TableLogic private String delFlag;
}
