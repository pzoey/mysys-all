package org.dromara.odm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.odm.domain.OdmCustomer;

import java.io.Serial;
import java.io.Serializable;

@Data
@AutoMapper(target = OdmCustomer.class, reverseConvertGenerate = false)
public class OdmCustomerBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    @NotNull(message = "客户ID不能为空", groups = EditGroup.class)
    private Long customerId;
    @NotBlank(message = "客户代码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String customerCode;
    @NotBlank(message = "客户名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String customerName;
    private String customerLevel;
    private String customerStatus;
    private Long parentCustomerId;
    private Long ownerUserId;
    private String phone;
    private String address;
    private String region;
    private String currency;
    private Long countryId;
    private String countryName;
    private String status;
    private String remark;
}
