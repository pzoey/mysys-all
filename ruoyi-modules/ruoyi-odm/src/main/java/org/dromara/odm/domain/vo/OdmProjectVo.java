package org.dromara.odm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.odm.domain.OdmProject;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@Data
@AutoMapper(target = OdmProject.class)
public class OdmProjectVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    private Long projectId;
    private String projectCode;
    private String projectName;
    private String projectDesc;
    private Long customerId;
    private String customerName;
    private Long brandId;
    private String brandName;
    private Long arUserId;
    private Long srUserId;
    private Long frUserId;
    private Long ownerUserId;
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "arUserId")
    private String arUserName;
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "srUserId")
    private String srUserName;
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "frUserId")
    private String frUserName;
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "ownerUserId")
    private String ownerUserName;
    private String projectStage;
    private String manageStatus;
    private String projectYear;
    private String currency;
    private Long salesCountryId;
    private String salesCountryName;
    private String salesToCountry;
    private BigDecimal targetQty;
    private BigDecimal targetAmount;
    private LocalDate planCompleteDate;
    private LocalDateTime pauseAt;
    private Integer pauseDaysAccum;
    private String status;
    private String remark;
    private Date createTime;
    /** 是否有下属线索任务（详情编辑客户禁用） */
    private Boolean hasTasks;
    private Long taskCount;
    private Long completedTaskCount;
    private Long inProgressTaskCount;
    private Long pendingAcceptFollowCount;
    private Long overdueTaskCount;
    /** 阶段进度估算 0-100，非工作量完成率 */
    private BigDecimal stageProgressPct;
}
