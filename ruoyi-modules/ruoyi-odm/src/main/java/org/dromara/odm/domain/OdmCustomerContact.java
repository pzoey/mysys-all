package org.dromara.odm.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 CustomerContact，原始记录不提供物理删除入口。 */
@Data @EqualsAndHashCode(callSuper = true) @TableName("odm_customer_contact")
public class OdmCustomerContact extends BaseEntity {
    /** contactId。 */
    @TableId("contact_id")
    private Long contactId;
    /** customerId。 */
    private Long customerId;
    /** contactName。 */
    private String contactName;
    /** email。 */
    private String email;
    /** phone。 */
    private String phone;
    /** position。 */
    private String position;
    /** status。 */
    private String status;
}
