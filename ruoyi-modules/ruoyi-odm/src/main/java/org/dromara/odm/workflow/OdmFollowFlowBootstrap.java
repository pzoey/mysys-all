package org.dromara.odm.workflow;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.odm.domain.vo.OdmFollowFlowBootstrapVo;
import org.dromara.odm.ltc.OdmLtcObjectMap;
import org.dromara.warm.flow.core.dto.DefJson;
import org.dromara.warm.flow.core.dto.NodeJson;
import org.dromara.warm.flow.core.dto.SkipJson;
import org.dromara.warm.flow.core.entity.Definition;
import org.dromara.warm.flow.core.entity.Node;
import org.dromara.warm.flow.core.enums.NodeType;
import org.dromara.warm.flow.core.enums.PublishStatus;
import org.dromara.warm.flow.core.enums.SkipType;
import org.dromara.warm.flow.core.service.DefService;
import org.dromara.warm.flow.core.service.NodeService;
import org.dromara.workflow.common.ConditionalOnEnable;
import org.dromara.workflow.service.impl.FlwDefinitionServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 启动时补齐并发布 odm_task_follow。已发布且图版本一致时直接返回。
 */
@ConditionalOnEnable
@RequiredArgsConstructor
@Service
public class OdmFollowFlowBootstrap {

    static final String ACTION_SKIPPED = "SKIPPED";
    static final String ACTION_PUBLISHED = "PUBLISHED";

    private final DefService defService;
    private final NodeService nodeService;
    private final FlwDefinitionServiceImpl flwDefinitionService;

    @Transactional(rollbackFor = Exception.class)
    public OdmFollowFlowBootstrapVo bootstrap(boolean upgrade) {
        Definition published = defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE);
        if (published != null) {
            if (matchesCurrentGraph(published)) {
                return result(ACTION_SKIPPED, published.getId(), "已发布定义与图版本一致，未再次导入");
            }
            if (!upgrade) {
                throw new ServiceException(mismatchMessage());
            }
        }
        Definition imported = defService.importDef(followGraph());
        if (imported == null || imported.getId() == null) {
            throw new ServiceException("跟进流程导入未返回定义主键，未执行发布");
        }
        flwDefinitionService.publish(imported.getId());
        Definition current = defService.getPublishByFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE);
        if (current == null || current.getId() == null
            || !PublishStatus.PUBLISHED.getKey().equals(current.getIsPublish())
            || !matchesCurrentGraph(current)) {
            throw new ServiceException("跟进流程发布后未查到唯一的当前图版本，请检查 flow_definition");
        }
        return result(ACTION_PUBLISHED, current.getId(), upgrade ? "已升级并发布跟进流程" : "已导入并发布跟进流程");
    }

    static DefJson followGraph() {
        String execute = OdmLtcObjectMap.FOLLOW_NODE_EXECUTE;
        String accept = OdmLtcObjectMap.FOLLOW_NODE_ACCEPT;
        List<NodeJson> nodes = new ArrayList<>();
        nodes.add(node(NodeType.START.getKey(), "start", "开始", null,
            pass("start", execute, "通过")));
        nodes.add(node(NodeType.BETWEEN.getKey(), execute, "执行", OdmLtcObjectMap.FOLLOW_EXECUTOR_PLACEHOLDER,
            pass(execute, accept, "通过")));
        nodes.add(node(NodeType.BETWEEN.getKey(), accept, "验收", OdmLtcObjectMap.FOLLOW_ACCEPTOR_PLACEHOLDER,
            pass(accept, "end", "通过")));
        nodes.add(node(NodeType.END.getKey(), "end", "结束", null));
        return new DefJson()
            .setFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE)
            .setFlowName("ODM线索任务跟进")
            .setModelValue("CLASSICS")
            .setFormCustom("Y")
            .setFormPath(OdmLtcObjectMap.FOLLOW_FORM_PATH)
            .setExt(OdmLtcObjectMap.FOLLOW_GRAPH_EXT)
            .setNodeList(nodes);
    }

    private boolean matchesCurrentGraph(Definition definition) {
        return definition.getId() != null
            && OdmLtcObjectMap.FOLLOW_GRAPH_EXT.equals(definition.getExt())
            && hasFollowNodes(definition.getId());
    }

    private boolean hasFollowNodes(Long definitionId) {
        List<Node> nodes = nodeService.getByDefId(definitionId);
        if (nodes == null || nodes.isEmpty()) {
            return false;
        }
        boolean execute = false;
        boolean accept = false;
        for (Node node : nodes) {
            if (node == null) {
                continue;
            }
            if (OdmLtcObjectMap.FOLLOW_NODE_EXECUTE.equals(node.getNodeCode())) {
                execute = true;
            } else if (OdmLtcObjectMap.FOLLOW_NODE_ACCEPT.equals(node.getNodeCode())) {
                accept = true;
            }
        }
        return execute && accept;
    }

    private static String mismatchMessage() {
        return "已发布的跟进流程 " + OdmLtcObjectMap.FOLLOW_FLOW_CODE
            + " 与图版本 " + OdmLtcObjectMap.FOLLOW_GRAPH_EXT
            + " 不一致，或缺少节点 " + OdmLtcObjectMap.FOLLOW_NODE_EXECUTE
            + "/" + OdmLtcObjectMap.FOLLOW_NODE_ACCEPT
            + "。默认不覆盖。确认升级请调用 POST /odm/follow/bootstrapFlow?upgrade=true";
    }

    private static OdmFollowFlowBootstrapVo result(String action, Long definitionId, String message) {
        OdmFollowFlowBootstrapVo vo = new OdmFollowFlowBootstrapVo();
        vo.setAction(action);
        vo.setDefinitionId(definitionId);
        vo.setFlowCode(OdmLtcObjectMap.FOLLOW_FLOW_CODE);
        vo.setExt(OdmLtcObjectMap.FOLLOW_GRAPH_EXT);
        vo.setMessage(message);
        return vo;
    }

    private static NodeJson node(Integer nodeType, String nodeCode, String nodeName, String permissionFlag, SkipJson... skips) {
        NodeJson node = new NodeJson()
            .setNodeType(nodeType)
            .setNodeCode(nodeCode)
            .setNodeName(nodeName)
            .setPermissionFlag(permissionFlag)
            .setFormCustom("Y")
            .setFormPath(OdmLtcObjectMap.FOLLOW_FORM_PATH);
        if (skips.length > 0) {
            node.setSkipList(List.of(skips));
        }
        return node;
    }

    private static SkipJson pass(String nowNodeCode, String nextNodeCode, String skipName) {
        return new SkipJson()
            .setNowNodeCode(nowNodeCode)
            .setNextNodeCode(nextNodeCode)
            .setSkipName(skipName)
            .setSkipType(SkipType.PASS.getKey());
    }
}
