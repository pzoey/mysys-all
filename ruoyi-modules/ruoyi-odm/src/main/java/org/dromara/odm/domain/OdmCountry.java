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
@TableName("odm_country")
public class OdmCountry extends BaseEntity {
    @Serial private static final long serialVersionUID = 1L;
    @TableId(value = "country_id")
    private Long countryId;
    private String countryCode;
    private String countryName;
    private String countryNameEn;
    private String phoneCode;
    private Integer orderNum;
    private String status;
    private String remark;
    @TableLogic
    private String delFlag;
}
