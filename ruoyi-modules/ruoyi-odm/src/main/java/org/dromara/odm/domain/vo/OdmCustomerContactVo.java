package org.dromara.odm.domain.vo;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.dromara.odm.domain.OdmCustomerContact;
/** D19 CustomerContact展示数据。 */
@Data @AutoMapper(target = OdmCustomerContact.class)
public class OdmCustomerContactVo implements Serializable {
    private Long contactId;
    private Long customerId;
    private String contactName;
    private String email;
    private String phone;
    private String position;
    private String status; 
    private LocalDateTime createTime;
}
