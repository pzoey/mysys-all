package org.dromara.odm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("odm_customer")
public class OdmCustomer extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "customer_id")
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
    @TableLogic
    private String delFlag;
}
