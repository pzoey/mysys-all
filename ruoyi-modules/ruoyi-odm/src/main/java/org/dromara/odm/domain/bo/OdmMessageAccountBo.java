package org.dromara.odm.domain.bo;
import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
/** D19 MessageAccount输入；审计人员由服务端确定。 */
@Data @io.github.linpeilie.annotations.AutoMapper(target=org.dromara.odm.domain.OdmMessageAccount.class, reverseConvertGenerate=false)
public class OdmMessageAccountBo implements Serializable {
    @org.springframework.ai.tool.annotation.ToolParam(description="accountId", required=false)
    private Long accountId;
    @org.springframework.ai.tool.annotation.ToolParam(description="accountName", required=false)
    private String accountName;
    @org.springframework.ai.tool.annotation.ToolParam(description="channel", required=false)
    private String channel;
    @org.springframework.ai.tool.annotation.ToolParam(description="host", required=false)
    private String host;
    @org.springframework.ai.tool.annotation.ToolParam(description="port", required=false)
    private Integer port;
    @org.springframework.ai.tool.annotation.ToolParam(description="username", required=false)
    private String username;
    @org.springframework.ai.tool.annotation.ToolParam(description="credentialRef", required=false)
    private String credentialRef;
    @org.springframework.ai.tool.annotation.ToolParam(description="folderName", required=false)
    private String folderName;
    @org.springframework.ai.tool.annotation.ToolParam(description="ownerUserId", required=false)
    private Long ownerUserId;
    @org.springframework.ai.tool.annotation.ToolParam(description="enabled", required=false)
    private Boolean enabled;
}
