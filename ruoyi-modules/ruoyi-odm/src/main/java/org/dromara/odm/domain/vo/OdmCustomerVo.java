package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmCustomer;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
@AutoMapper(target = OdmCustomer.class)
public class OdmCustomerVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long customerId;
    private String customerCode;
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
    private Date createTime;
}
