package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmMessageAccount;
/** D19 MessageAccount展示数据。 */
@Data @AutoMapper(target = OdmMessageAccount.class)
public class OdmMessageAccountVo implements Serializable {
    private Long accountId;
    private String accountName;
    private String channel;
    private String host;
    private Integer port;
    private String username;
    private String folderName;
    private Long ownerUserId;
    private Long ownerDeptId;
    private Boolean enabled;
    private String cursor;
    private String uidValidity; 
    private LocalDateTime createTime;
}
