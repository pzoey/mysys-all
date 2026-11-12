package org.dromara.odm.domain.bo;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 CustomerContact输入；审计人员由服务端确定。 */
@Data @io.github.linpeilie.annotations.AutoMapper(target=org.dromara.odm.domain.OdmCustomerContact.class, reverseConvertGenerate=false)
public class OdmCustomerContactBo implements Serializable {
    private Long contactId;
    private Long customerId;
    private String contactName;
    private String email;
    private String phone;
    private String position;
    private String status;
}
