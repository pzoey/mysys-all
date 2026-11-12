package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageAccount，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_message_account")
public class OdmMessageAccount extends BaseEntity {
    /** accountId。 */
    @TableId("account_id")
    private Long accountId;
    /** accountName。 */
    private String accountName;
    /** channel。 */
    private String channel;
    /** host。 */
    private String host;
    /** port。 */
    private Integer port;
    /** username。 */
    private String username;
    /** credentialRef。 */
    private String credentialRef;
    /** folderName。 */
    private String folderName;
    /** ownerUserId。 */
    private Long ownerUserId;
    private Long ownerDeptId;
    /** enabled。 */
    private Boolean enabled;
    /** cursor。 */
    @TableField("`cursor`")
    private String cursor;
    /** uidValidity。 */
    private String uidValidity;
}
