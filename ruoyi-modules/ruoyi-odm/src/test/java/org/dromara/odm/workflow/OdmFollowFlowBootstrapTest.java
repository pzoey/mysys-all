package org.dromara.odm.workflow;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.odm.domain.vo.OdmFollowFlowBootstrapVo;
import org.dromara.odm.ltc.OdmLtcObjectMap;
import org.dromara.warm.flow.core.dto.DefJson;
import org.dromara.warm.flow.core.dto.FlowCombine;
import org.dromara.warm.flow.core.entity.Skip;
import org.dromara.warm.flow.core.enums.SkipType;
import org.junit.jupiter.api.BeforeEach;
import org.dromara.warm.flow.core.dto.NodeJson;
import org.dromara.warm.flow.core.entity.Definition;
import org.dromara.warm.flow.core.entity.Node;
import org.dromara.warm.flow.core.enums.PublishStatus;
import org.dromara.warm.flow.core.enums.NodeType;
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
import static org.mockito.Mockito.doReturn;

@ExtendWith(MockitoExtension.class)
class OdmFollowFlowBootstrapTest {

    @Mock
    private DefService defService;
    @Mock
    private NodeService nodeService;
    @Mock
    private FlwDefinitionServiceImpl flwDefinitionService;

    @BeforeEach
    void graphEdges() {
        FlowCombine graph = mock(FlowCombine.class);
        lenient().doReturn(List.of(
            skip("start", OdmLtcObjectMap.FOLLOW_NODE_EXECUTE),
            skip(OdmLtcObjectMap.FOLLOW_NODE_EXECUTE, OdmLtcObjectMap.FOLLOW_NODE_ACCEPT),
            skip(OdmLtcObjectMap.FOLLOW_NODE_ACCEPT, "end"))).when(graph).getAllSkips();
        lenient().when(defService.getFlowCombineNoDef(any())).thenReturn(graph);
    }

    @Test
    void corruptedTransitionDoesNotCountAsInitialized() {
        Definition published = published(9L, OdmLtcObjectMap.FOLLOW_GRAPH_EXT);
        when(defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE)).thenReturn(published);
        doReturn(nodes(
            node(OdmLtcObjectMap.FOLLOW_NODE_EXECUTE), node(OdmLtcObjectMap.FOLLOW_NODE_ACCEPT))).when(nodeService).getByDefId(9L);
        FlowCombine graph = mock(FlowCombine.class);
        lenient().doReturn(List.of(skip("start", OdmLtcObjectMap.FOLLOW_NODE_EXECUTE),
            skip(OdmLtcObjectMap.FOLLOW_NODE_EXECUTE, "end"),
            skip(OdmLtcObjectMap.FOLLOW_NODE_ACCEPT, "end"))).when(graph).getAllSkips();
        when(defService.getFlowCombineNoDef(9L)).thenReturn(graph);
        assertThrows(ServiceException.class, () -> bootstrap().bootstrap(false));
        verify(defService, never()).importDef(any());
    }

    private List<Node> nodes(Node execute, Node accept) {
        Node start = mock(Node.class);
        when(start.getNodeCode()).thenReturn("start");
        when(start.getNodeType()).thenReturn(NodeType.START.getKey());
        Node end = mock(Node.class);
        when(end.getNodeCode()).thenReturn("end");
        when(end.getNodeType()).thenReturn(NodeType.END.getKey());
        return List.of(start, execute, accept, end);
    }

    private Skip skip(String from, String to) {
        Skip skip = mock(Skip.class);
        lenient().when(skip.getNowNodeCode()).thenReturn(from);
        lenient().when(skip.getNextNodeCode()).thenReturn(to);
        lenient().when(skip.getSkipType()).thenReturn(SkipType.PASS.getKey());
        return skip;
    }

    @Test
    void publishedCurrentGraphShortCircuitsWithoutAnotherDefinition() {
        Definition published = published(9L, OdmLtcObjectMap.FOLLOW_GRAPH_EXT);
        Node execute = node(OdmLtcObjectMap.FOLLOW_NODE_EXECUTE);
        Node accept = node(OdmLtcObjectMap.FOLLOW_NODE_ACCEPT);
        when(defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE)).thenReturn(published);
        doReturn(nodes(execute, accept)).when(nodeService).getByDefId(9L);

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
        when(flwDefinitionService.publish(11L)).thenReturn(true);
        doReturn(nodes(execute, accept)).when(nodeService).getByDefId(11L);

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

    @Test
    void wrongFormPathAndMissingAssigneeDoNotCountAsInitialized() {
        Definition published = published(9L, OdmLtcObjectMap.FOLLOW_GRAPH_EXT);
        when(published.getFormPath()).thenReturn("/wrong-form");
        when(defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE)).thenReturn(published);
        assertThrows(ServiceException.class, () -> bootstrap().bootstrap(false));

        when(published.getFormPath()).thenReturn(OdmLtcObjectMap.FOLLOW_FORM_PATH);
        Node accept = node(OdmLtcObjectMap.FOLLOW_NODE_ACCEPT);
        when(accept.getPermissionFlag()).thenReturn(null);
        doReturn(nodes(node(OdmLtcObjectMap.FOLLOW_NODE_EXECUTE), accept)).when(nodeService).getByDefId(9L);
        assertThrows(ServiceException.class, () -> bootstrap().requirePublishedFlow());
        verify(defService, never()).importDef(any());
    }

    @Test
    void unavailableDefinitionGivesBusinessErrorWithoutPublishingOnSave() {
        ServiceException ex = assertThrows(ServiceException.class, () -> bootstrap().requirePublishedFlow());
        assertTrue(ex.getMessage().contains("初始化"));
        verify(defService, never()).importDef(any());
        verify(flwDefinitionService, never()).publish(any());
    }

    @Test
    void falsePublishResultIsFailureEvenIfOldGraphIsStillPublished() {
        Definition imported = published(12L, null);
        when(defService.importDef(any())).thenReturn(imported);
        when(flwDefinitionService.publish(12L)).thenReturn(false);
        assertThrows(ServiceException.class, () -> bootstrap().bootstrap(false));
    }

    @Test
    void explicitUpgradePublishesOnceThenRepeatedInitializationSkips() {
        Definition old = published(3L, "odm-follow-graph:v0");
        Definition current = published(11L, OdmLtcObjectMap.FOLLOW_GRAPH_EXT);
        when(defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE)).thenReturn(old, current, current);
        when(defService.importDef(any())).thenReturn(current);
        when(flwDefinitionService.publish(11L)).thenReturn(true);
        doReturn(nodes(
            node(OdmLtcObjectMap.FOLLOW_NODE_EXECUTE), node(OdmLtcObjectMap.FOLLOW_NODE_ACCEPT))).when(nodeService).getByDefId(11L);
        OdmFollowFlowBootstrap bootstrap = bootstrap();
        assertEquals(OdmFollowFlowBootstrap.ACTION_PUBLISHED, bootstrap.bootstrap(true).getAction());
        assertEquals(OdmFollowFlowBootstrap.ACTION_SKIPPED, bootstrap.bootstrap(false).getAction());
        verify(defService).importDef(any());
        verify(flwDefinitionService).publish(11L);
    }

    private OdmFollowFlowBootstrap bootstrap() {
        return new OdmFollowFlowBootstrap(defService, nodeService, flwDefinitionService);
    }

    private static Definition published(Long id, String ext) {
        Definition definition = mock(Definition.class);
        lenient().when(definition.getId()).thenReturn(id);
        lenient().when(definition.getExt()).thenReturn(ext);
        lenient().when(definition.getIsPublish()).thenReturn(PublishStatus.PUBLISHED.getKey());
        lenient().when(definition.getFormCustom()).thenReturn("Y");
        lenient().when(definition.getFormPath()).thenReturn(OdmLtcObjectMap.FOLLOW_FORM_PATH);
        return definition;
    }

    private static Node node(String code) {
        Node node = mock(Node.class);
        lenient().when(node.getNodeCode()).thenReturn(code);
        lenient().when(node.getNodeType()).thenReturn(NodeType.BETWEEN.getKey());
        lenient().when(node.getFormCustom()).thenReturn("Y");
        lenient().when(node.getFormPath()).thenReturn(OdmLtcObjectMap.FOLLOW_FORM_PATH);
        lenient().when(node.getPermissionFlag()).thenReturn(OdmLtcObjectMap.FOLLOW_NODE_EXECUTE.equals(code)
            ? OdmLtcObjectMap.FOLLOW_EXECUTOR_PLACEHOLDER : OdmLtcObjectMap.FOLLOW_ACCEPTOR_PLACEHOLDER);
        return node;
    }
}

