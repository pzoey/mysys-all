package org.dromara.metabiz.meta.domain;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.io.Serial;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("meta_schema_plan")
public class MetaSchemaPlanEntity extends BaseEntity {
  @Serial private static final long serialVersionUID = 1L;
  @TableId("plan_id") private Long planId;
  private String apiCode;
  private Long versionId;
  private String planStatus;
  private String planJson;
  private String ddlText;
  private Long confirmBy;
  private LocalDateTime confirmTime;
  private Long executeBy;
  private LocalDateTime executeTime;
  private String executeLog;
  private String remark;
  @TableLogic private String delFlag;
}
