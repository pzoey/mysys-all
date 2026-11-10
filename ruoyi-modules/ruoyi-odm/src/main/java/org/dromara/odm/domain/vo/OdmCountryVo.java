package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.odm.domain.OdmCountry;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
@AutoMapper(target = OdmCountry.class)
public class OdmCountryVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long countryId;
    private String countryCode;
    private String countryName;
    private String countryNameEn;
    private String phoneCode;
    private Integer orderNum;
    private String status;
    private String remark;
    private Date createTime;
}
