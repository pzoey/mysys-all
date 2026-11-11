package org.dromara.odm.workflow;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.odm.domain.vo.OdmFollowFlowBootstrapVo;
import org.dromara.odm.ltc.OdmLtcObjectMap;
import org.dromara.warm.flow.core.dto.DefJson;
import org.dromara.warm.flow.core.dto.NodeJson;
import org.dromara.warm.flow.core.entity.Definition;
import org.dromara.warm.flow.core.entity.Node;
import org.dromara.warm.flow.core.enums.PublishStatus;
import org.dromara.warm.flow.core.service.DefService;
import org.dromara.warm.flow.core.service.NodeService;
import org.dromara.workflow.service.impl.FlwDefinitionServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OdmFollowFlowBootstrapTest {

    @Mock
    private DefService defService;
    @Mock
    private NodeService nodeService;
    @Mock
    private FlwDefinitionServiceImpl flwDefinitionService;

    @Test
    void publishedCurrentGraphShortCircuitsWithoutAnotherDefinition() {
        Definition published = published(9L, OdmLtcObjectMap.FOLLOW_GRAPH_EXT);
        Node execute = node(OdmLtcObjectMap.FOLLOW_NODE_EXECUTE);
        Node accept = node(OdmLtcObjectMap.FOLLOW_NODE_ACCEPT);
        when(defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE)).thenReturn(published);
        when(nodeService.getByDefId(9L)).thenReturn(List.of(execute, accept));

        OdmFollowFlowBootstrap bootstrap = bootstrap();
        OdmFollowFlowBootstrapVo first = bootstrap.bootstrap(false);
        OdmFollowFlowBootstrapVo second = bootstrap.bootstrap(true);

        assertEquals(OdmFollowFlowBootstrap.ACTION_SKIPPED, first.getAction());
        assertEquals(OdmFollowFlowBootstrap.ACTION_SKIPPED, second.getAction());
        assertEquals(9L, first.getDefinitionId());
        verify(defService, never()).importDef(any());
        verify(flwDefinitionService, never()).publish(any());
    }

    @Test
    void mismatchRefusesOverwriteUntilUpgrade() {
        Definition published = published(3L, "odm-follow-graph:v0");
        when(defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE)).thenReturn(published);
        OdmFollowFlowBootstrap bootstrap = bootstrap();

        ServiceException ex = assertThrows(ServiceException.class, () -> bootstrap.bootstrap(false));
        assertTrue(ex.getMessage().contains("upgrade=true"));
        verify(defService, never()).importDef(any());
    }

    @Test
    void importsAndPublishesWhenNothingIsPublished() {
        Definition imported = published(11L, null);
        Definition after = published(11L, OdmLtcObjectMap.FOLLOW_GRAPH_EXT);
        Node execute = node(OdmLtcObjectMap.FOLLOW_NODE_EXECUTE);
        Node accept = node(OdmLtcObjectMap.FOLLOW_NODE_ACCEPT);
        when(defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE)).thenReturn(null, after);
        when(defService.importDef(any())).thenReturn(imported);
        when(nodeService.getByDefId(11L)).thenReturn(List.of(execute, accept));

        OdmFollowFlowBootstrapVo result = bootstrap().bootstrap(false);

        ArgumentCaptor<DefJson> graph = ArgumentCaptor.forClass(DefJson.class);
        verify(defService).importDef(graph.capture());
        verify(flwDefinitionService).publish(11L);
        assertEquals(OdmFollowFlowBootstrap.ACTION_PUBLISHED, result.getAction());
        assertEquals(OdmLtcObjectMap.FOLLOW_GRAPH_EXT, graph.getValue().getExt());
        assertEquals(OdmLtcObjectMap.FOLLOW_FORM_PATH, graph.getValue().getFormPath());
        NodeJson acceptNode = graph.getValue().getNodeList().stream()
            .filter(item -> OdmLtcObjectMap.FOLLOW_NODE_ACCEPT.equals(item.getNodeCode()))
            .findFirst()
            .orElseThrow();
        assertEquals(OdmLtcObjectMap.FOLLOW_ACCEPTOR_PLACEHOLDER, acceptNode.getPermissionFlag());
        assertTrue(acceptNode.getPermissionFlag() != null && !acceptNode.getPermissionFlag().isBlank());
    }

    @Test
    void publishFailureIsLoggedAndDoesNotStopStartup() {
        Definition imported = published(12L, null);
        when(defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE)).thenReturn(null);
        when(defService.importDef(any())).thenReturn(imported);
        when(flwDefinitionService.publish(12L)).thenThrow(new ServiceException("节点【验收】未配置办理人"));
        OdmFollowFlowBootstrap bootstrap = bootstrap();
        assertThrows(ServiceException.class, () -> bootstrap.bootstrap(false));

        Logger logger = (Logger) LoggerFactory.getLogger(OdmFollowFlowBootstrapRunner.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            OdmFollowFlowBootstrapRunner runner = new OdmFollowFlowBootstrapRunner(bootstrap);
            ApplicationArguments args = mock(ApplicationArguments.class);
            assertDoesNotThrow(() -> runner.run(args));
        } finally {
            logger.detachAppender(appender);
        }
        assertTrue(appender.list.stream().anyMatch(event ->
            event.getLevel() == Level.ERROR && event.getFormattedMessage().contains("自动初始化失败")));
    }

    private OdmFollowFlowBootstrap bootstrap() {
        return new OdmFollowFlowBootstrap(defService, nodeService, flwDefinitionService);
    }

    private static Definition published(Long id, String ext) {
        Definition definition = mock(Definition.class);
        lenient().when(definition.getId()).thenReturn(id);
        lenient().when(definition.getExt()).thenReturn(ext);
        lenient().when(definition.getIsPublish()).thenReturn(PublishStatus.PUBLISHED.getKey());
        return definition;
    }

    private static Node node(String code) {
        Node node = mock(Node.class);
        lenient().when(node.getNodeCode()).thenReturn(code);
        return node;
    }
}
