package org.dromara.odm.workflow;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.odm.domain.vo.OdmFollowFlowBootstrapVo;
import org.dromara.workflow.common.ConditionalOnEnable;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 应用启动后初始化跟进流程。失败只记日志，不中断启动。
 */
@ConditionalOnEnable
@Slf4j
@RequiredArgsConstructor
@Component
public class OdmFollowFlowBootstrapRunner implements ApplicationRunner {

    private final OdmFollowFlowBootstrap bootstrap;

    @Override
    public void run(ApplicationArguments args) {
        try {
            OdmFollowFlowBootstrapVo result = bootstrap.bootstrap(false);
            log.info("ODM跟进流程初始化完成：action={}，definitionId={}，{}", result.getAction(), result.getDefinitionId(), result.getMessage());
        } catch (Exception ex) {
            log.error("ODM跟进流程自动初始化失败，应用继续启动。未发布时新建跟进会整单回滚。原因：{}", ex.getMessage(), ex);
        }
    }
}
