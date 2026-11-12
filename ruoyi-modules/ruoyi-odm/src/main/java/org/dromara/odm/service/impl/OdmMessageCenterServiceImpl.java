package org.dromara.odm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.odm.domain.*;
import org.dromara.odm.domain.bo.*;
import org.dromara.odm.domain.vo.*;
import org.dromara.odm.mapper.*;
import org.dromara.odm.service.*;
import org.dromara.system.api.OssService;
import org.dromara.system.api.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** D19 核心业务。原始消息不可编辑/删除，所有关联均校验客户归属与数据范围。 */
@Service @RequiredArgsConstructor
public class OdmMessageCenterServiceImpl implements IOdmMessageCenterService {
    private final OdmCustomerMessageMapper messageMapper;
    private final OdmCustomerCommunicationMapper communicationMapper;
    private final OdmCustomerContactMapper contactMapper;
    private final OdmMessageAccountMapper accountMapper;
    private final OdmMessageParticipantMapper participantMapper;
    private final OdmMessageRelationMapper relationMapper;
    private final OdmCommunicationMessageMapper cmMapper;
    private final OdmMessageAnalysisMapper analysisMapper;
    private final OdmMessageProcessingMapper processingMapper;
    private final OdmMessageSyncMapper syncMapper;
    private final OdmMessageAccessMapper accessMapper;
    private final OdmCustomerMapper customerMapper;
    private final OdmBrandMapper brandMapper;
    private final OdmProjectMapper projectMapper;
    private final OdmTaskMapper taskMapper;
    private final IOdmTaskService taskService;
    private final IOdmBizFileService fileService;
    private final OdmBizFileMapper fileMapper;
    private final OdmMessageAttachmentMapper attachmentMapper;
    private final OssService ossService;
    private final UserService userService;

    /** Web/MCP 都在此校验功能权限，MCP 不依赖 Controller 注解。 */
    public static void require(String permission) {
        var user = LoginHelper.getLoginUser();
        if (user == null) throw new ServiceException("未建立系统用户身份");
        var perms = user.getMenuPermission();
        if (!LoginHelper.isSuperAdmin() && (perms == null || !(perms.contains("*:*:*") || perms.contains(permission))))
            throw new ServiceException("无权限：" + permission);
    }
    public static String digest(String text) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private static void text(String value, String name, int limit) {
        if (value == null || value.isBlank() || value.length() > limit) throw new ServiceException(name + "不能为空或超长");
    }
    private static void oneOf(String value, String name, String... options) {
        if (value == null || !List.of(options).contains(value)) throw new ServiceException(name + "无效");
    }
    private static PageQuery bounded(PageQuery page) {
        if (page == null) page = new PageQuery();
        page.setPageNum(page.getPageNum() == null ? 1 : Math.max(1, page.getPageNum()));
        page.setPageSize(page.getPageSize() == null ? 20 : Math.max(1, Math.min(200, page.getPageSize())));
        page.setOrderByColumn(null); page.setIsAsc(null);
        return page;
    }
    private void customer(Long id) {
        if (id == null || accessMapper.customer(id) == 0) throw new ServiceException("客户不存在或不在数据范围");
    }
    private void user(Long id) {
        if (id != null && userService.selectById(id) == null) throw new ServiceException("责任人不存在");
    }
    private void object(String type, Long id, Long customerId) {
        if (id == null) return;
        if ("brand".equals(type)) {
            require("odm:brand:query");
            var b = brandMapper.selectById(id);
            if (accessMapper.brand(id) == 0 || b == null || !Objects.equals(b.getCustomerId(), customerId)) throw new ServiceException("品牌不属于客户或无权访问");
        } else if ("project".equals(type)) {
            require("odm:project:query");
            var p = projectMapper.selectById(id);
            if (accessMapper.project(id) == 0 || p == null || !Objects.equals(p.getCustomerId(), customerId)) throw new ServiceException("项目不属于客户或无权访问");
        } else if ("task".equals(type)) {
            require("odm:task:query");
            var t = taskMapper.selectById(id);
            if (accessMapper.task(id) == 0 || t == null || !Objects.equals(t.getCustomerId(), customerId)) throw new ServiceException("任务不属于客户或无权访问");
        } else if (!"customer".equals(type)) throw new ServiceException("不支持的对象类型");
    }
    private void validateRelations(OdmMessageRelationBo r, Long cid) {
        customer(cid);
        if (r.getCustomerId() != null && !cid.equals(r.getCustomerId())) throw new ServiceException("不允许跨客户关联");
        object("brand", r.getBrandId(), cid); object("project", r.getProjectId(), cid); object("task", r.getLeadTaskId(), cid);
        if (r.getLeadTaskId() != null) {
            var task = taskMapper.selectById(r.getLeadTaskId());
            if (r.getProjectId() != null && !r.getProjectId().equals(task.getProjectId())) throw new ServiceException("任务不属于指定项目");
            if (r.getBrandId() != null && !r.getBrandId().equals(task.getBrandId())) throw new ServiceException("任务不属于指定品牌");
        }
        if (r.getProjectId() != null && r.getBrandId() != null && !r.getBrandId().equals(projectMapper.selectById(r.getProjectId()).getBrandId()))
            throw new ServiceException("项目不属于指定品牌");
    }
    @Override public PageResult<OdmCustomerMessageVo> messages(OdmMessageQueryBo q, PageQuery page) {
        require("odm:customerMessage:list");
        var w = Wrappers.<OdmCustomerMessage>lambdaQuery()
            .eq(q.getCustomerId()!=null,OdmCustomerMessage::getCustomerId,q.getCustomerId())
            .eq(q.getChannel()!=null,OdmCustomerMessage::getChannel,q.getChannel())
            .eq(q.getStatus()!=null,OdmCustomerMessage::getStatus,q.getStatus())
            .eq(q.getAssigneeId()!=null,OdmCustomerMessage::getAssigneeId,q.getAssigneeId())
            .eq(q.getThreadId()!=null,OdmCustomerMessage::getThreadId,q.getThreadId())
            .ge(q.getStartTime()!=null,OdmCustomerMessage::getReceivedAt,q.getStartTime())
            .le(q.getEndTime()!=null,OdmCustomerMessage::getReceivedAt,q.getEndTime())
            .orderByDesc(OdmCustomerMessage::getReceivedAt).orderByDesc(OdmCustomerMessage::getMessageId)
            .select(OdmCustomerMessage::getMessageId,OdmCustomerMessage::getAccountId,OdmCustomerMessage::getThreadId,OdmCustomerMessage::getChannel,OdmCustomerMessage::getSender,OdmCustomerMessage::getSubject,OdmCustomerMessage::getReceivedAt,OdmCustomerMessage::getStatus,OdmCustomerMessage::getCustomerId,OdmCustomerMessage::getAssigneeId);
        if (q.getKeyword()!=null && !q.getKeyword().isBlank()) w.and(x -> x.like(OdmCustomerMessage::getSubject,q.getKeyword()).or().like(OdmCustomerMessage::getBodyText,q.getKeyword()).or().like(OdmCustomerMessage::getSender,q.getKeyword()));
        var p = messageMapper.scopedPage(bounded(page).build(),w);
        fillMessageNames(p.getRecords());
        return PageResult.build(p.getRecords(),p.getTotal());
    }
    private void fillMessageNames(List<OdmCustomerMessageVo> rows) {
        if(rows.isEmpty())return;
        var customerIds=rows.stream().map(OdmCustomerMessageVo::getCustomerId).filter(Objects::nonNull).distinct().toList();
        var userIds=rows.stream().map(OdmCustomerMessageVo::getAssigneeId).filter(Objects::nonNull).distinct().toList();
        var customers=new HashMap<Long,String>();
        if(!customerIds.isEmpty())for(var c:customerMapper.selectByIds(customerIds))customers.put(c.getCustomerId(),c.getCustomerName());
        var users=userIds.isEmpty()?Map.<Long,String>of():userService.selectUserNicksByIds(userIds);
        var links=relationMapper.selectList(Wrappers.<OdmMessageRelation>lambdaQuery().eq(OdmMessageRelation::getSourceType,"message").in(OdmMessageRelation::getSourceId,rows.stream().map(OdmCustomerMessageVo::getMessageId).toList()).eq(OdmMessageRelation::getActive,true));
        var projectIds=links.stream().filter(x->"project".equals(x.getObjectType())).map(OdmMessageRelation::getObjectId).distinct().toList();
        var taskIds=links.stream().filter(x->"task".equals(x.getObjectType())).map(OdmMessageRelation::getObjectId).distinct().toList();
        var projects=new HashMap<Long,String>();var tasks=new HashMap<Long,String>();
        if(!projectIds.isEmpty())for(var p:projectMapper.selectByIds(projectIds))projects.put(p.getProjectId(),p.getProjectName());
        if(!taskIds.isEmpty())for(var t:taskMapper.selectByIds(taskIds))tasks.put(t.getTaskId(),t.getTaskName());
        for(var row:rows){row.setCustomerName(customers.get(row.getCustomerId()));row.setAssigneeName(users.get(row.getAssigneeId()));
            row.setProjectNames(links.stream().filter(x->x.getSourceId().equals(row.getMessageId())&&"project".equals(x.getObjectType())).map(x->projects.get(x.getObjectId())).filter(Objects::nonNull).distinct().collect(java.util.stream.Collectors.joining("、")));
            row.setLeadTaskNames(links.stream().filter(x->x.getSourceId().equals(row.getMessageId())&&"task".equals(x.getObjectType())).map(x->tasks.get(x.getObjectId())).filter(Objects::nonNull).distinct().collect(java.util.stream.Collectors.joining("、")));
        }
    }
    @Override public OdmCustomerMessageVo message(Long id) {
        require("odm:customerMessage:query");
        var rows = messageMapper.scopedList(Wrappers.<OdmCustomerMessage>lambdaQuery().eq(OdmCustomerMessage::getMessageId,id));
        if (rows.isEmpty()) throw new ServiceException("消息不存在或不在数据范围");
        fillMessageNames(rows);return rows.getFirst();
    }
    @Override public List<OdmCustomerMessageVo> thread(Long tid, Long mid) {
        require("odm:customerMessage:query");
        Long id = mid == null ? tid : message(mid).getThreadId();
        if (id == null) throw new ServiceException("线程ID或消息ID必填");
        return messageMapper.scopedList(Wrappers.<OdmCustomerMessage>lambdaQuery().eq(OdmCustomerMessage::getThreadId,id)
            .orderByAsc(OdmCustomerMessage::getReceivedAt).orderByAsc(OdmCustomerMessage::getMessageId)
            .select(OdmCustomerMessage::getMessageId,OdmCustomerMessage::getThreadId,OdmCustomerMessage::getSender,OdmCustomerMessage::getSubject,OdmCustomerMessage::getBodyText,OdmCustomerMessage::getReceivedAt,OdmCustomerMessage::getCustomerId,OdmCustomerMessage::getStatus));
    }
    private List<OdmMessageRelationVo> relations(String source, Long id) {
        return relationMapper.selectVoList(Wrappers.<OdmMessageRelation>lambdaQuery().eq(OdmMessageRelation::getSourceType,source).eq(OdmMessageRelation::getSourceId,id).eq(OdmMessageRelation::getActive,true));
    }
    @Override public OdmMessageDetailVo detail(Long id, boolean includeThread, boolean includeAttachments) {
        var m = message(id);
        var q = new OdmMessageQueryBo(); q.setMessageId(id);
        return new OdmMessageDetailVo(m,
            participantMapper.selectVoList(Wrappers.<OdmMessageParticipant>lambdaQuery().eq(OdmMessageParticipant::getMessageId,id)),
            includeThread ? thread(m.getThreadId(),id) : List.of(), includeAttachments ? attachments("message",id) : List.of(),
            relations("message",id), analysisMapper.selectVoList(Wrappers.<OdmMessageAnalysis>lambdaQuery().eq(OdmMessageAnalysis::getMessageId,id).orderByDesc(OdmMessageAnalysis::getAnalysisId)),
            processingMapper.selectVoList(Wrappers.<OdmMessageProcessing>lambdaQuery().eq(OdmMessageProcessing::getMessageId,id).orderByDesc(OdmMessageProcessing::getProcessingId)),
            LoginHelper.getLoginUser().getMenuPermission().contains("odm:communication:list") || LoginHelper.isSuperAdmin() ? communications(q,new PageQuery()) : PageResult.build(List.of(),0), context(m));
    }
    @Override public void assertSourceAccess(String type, Long id, String permission) { require(permission); source(type,id); }
    @Override public void assertFileAccess(Long ossId) {
        require("odm:file:add");if (ossId==null || accessMapper.file(ossId)==0) throw new ServiceException("文件不存在或不在数据范围");
    }
    private boolean permitted(String permission) {
        var user=LoginHelper.getLoginUser();return user!=null && (LoginHelper.isSuperAdmin() || user.getMenuPermission()!=null && (user.getMenuPermission().contains("*:*:*") || user.getMenuPermission().contains(permission)));
    }
    private OdmMessageBusinessContextVo context(OdmCustomerMessageVo message) {
        if(message.getCustomerId()==null || !permitted("odm:customer:query"))return new OdmMessageBusinessContextVo(null,List.of(),List.of(),100);
        var previous=org.dromara.common.mybatis.helper.DataPermissionHelper.getAccess();
        try {
            org.dromara.common.mybatis.helper.DataPermissionHelper.setAccess(new org.dromara.common.mybatis.core.domain.DataPermissionAccess(Set.of("odm:customer:query"),Set.of()));
            if(accessMapper.customer(message.getCustomerId())==0)return new OdmMessageBusinessContextVo(null,List.of(),List.of(),100);
            var customer=customerMapper.selectVoById(message.getCustomerId());
            List<OdmProjectVo> projects=List.of();
            if(permitted("odm:project:query")) {
                org.dromara.common.mybatis.helper.DataPermissionHelper.setAccess(new org.dromara.common.mybatis.core.domain.DataPermissionAccess(Set.of("odm:project:query"),Set.of()));
                projects=accessMapper.recentProjects(message.getCustomerId());
            }
            var tasks=new ArrayList<OdmTaskVo>();
            if(permitted("odm:task:query")) {
                org.dromara.common.mybatis.helper.DataPermissionHelper.setAccess(new org.dromara.common.mybatis.core.domain.DataPermissionAccess(Set.of("odm:task:query"),Set.of()));
                for(var rel:relations("message",message.getMessageId()))if("task".equals(rel.getObjectType()) && accessMapper.task(rel.getObjectId())>0)tasks.add(taskMapper.selectVoById(rel.getObjectId()));
            }
            return new OdmMessageBusinessContextVo(customer,projects,tasks,100);
        } finally {org.dromara.common.mybatis.helper.DataPermissionHelper.setAccess(previous);}
    }
    private void source(String type, Long id) {
        if ("message".equals(type)) message(id);
        else if ("communication".equals(type)) communicationRow(id);
        else throw new ServiceException("无效附件业务类型");
    }
    @Override public List<OdmMessageFileVo> attachments(String type, Long id) {
        source(type,id); require("odm:file:list");
        return fileService.listByBiz(type,id).stream().map(f -> {
            var info = ossService.selectByIds(String.valueOf(f.getOssId()));
            var o = info.isEmpty() ? null : info.getFirst();
            var metadata = "message".equals(type) ? attachmentMapper.selectList(Wrappers.<OdmMessageAttachment>lambdaQuery().eq(OdmMessageAttachment::getMessageId,id).eq(OdmMessageAttachment::getOssId,f.getOssId())) : java.util.List.<OdmMessageAttachment>of();
            var meta = metadata.isEmpty()?null:metadata.getFirst();
            return new OdmMessageFileVo(f.getFileId(),f.getOssId(),f.getFileNameSnapshot(),meta==null?(o==null?null:o.getFileSuffix()):meta.getContentType(),meta==null?null:meta.getFileSize(),o==null?null:o.getUrl());
        }).toList();
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public void addAttachment(String type, Long id, Long ossId) {
        source(type,id); assertFileAccess(ossId);
        var info = ossService.selectByIds(String.valueOf(ossId));
        if (info == null || info.isEmpty()) throw new ServiceException("文件不存在");
        if (!fileMapper.selectList(Wrappers.<OdmBizFile>lambdaQuery().eq(OdmBizFile::getBizType,type).eq(OdmBizFile::getBizId,id).eq(OdmBizFile::getOssId,ossId)).isEmpty()) return;
        var bo = new OdmBizFileBo(); bo.setBizType(type);bo.setBizId(id);bo.setOssId(ossId);bo.setFileNameSnapshot(info.getFirst().getOriginalName());fileService.insertByBo(bo);
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public void removeAttachment(String type, Long id, Long fileId) {
        source(type,id); require("odm:file:remove");
        var f = fileMapper.selectById(fileId);
        if (f == null || !type.equals(f.getBizType()) || !id.equals(f.getBizId())) throw new ServiceException("附件不属于该记录");
        if ("message".equals(type)) throw new ServiceException("原始消息附件不允许移除");
        fileService.deleteWithValidByIds(List.of(fileId),true);
    }
    private void event(Long id, String action, Object detail) {
        var e = new OdmMessageProcessing();e.setMessageId(id);e.setAction(action);e.setOperatorId(LoginHelper.getUserId());
        e.setDingUserId(OdmMessageCaller.dingUserId());e.setDetail(JsonUtils.toJsonString(detail));processingMapper.insert(e);
    }
    private void relation(String source, Long sid, String type, Long oid, Long aid) {
        if (oid == null) return;
        var old = relationMapper.selectList(Wrappers.<OdmMessageRelation>lambdaQuery().eq(OdmMessageRelation::getSourceType,source).eq(OdmMessageRelation::getSourceId,sid).eq(OdmMessageRelation::getObjectType,type).eq(OdmMessageRelation::getObjectId,oid));
        if (!old.isEmpty()) { var e=old.getFirst();if(!Boolean.TRUE.equals(e.getActive())){e.setActive(true);e.setAnalysisId(aid);relationMapper.updateById(e);}return; }
        var r=new OdmMessageRelation();r.setSourceType(source);r.setSourceId(sid);r.setObjectType(type);r.setObjectId(oid);r.setAnalysisId(aid);r.setActive(true);relationMapper.insert(r);
    }
    private void writeRelations(String source, Long id, OdmMessageRelationBo r, Long aid) {
        relation(source,id,"customer",r.getCustomerId(),aid);relation(source,id,"brand",r.getBrandId(),aid);
        relation(source,id,"project",r.getProjectId(),aid);relation(source,id,"task",r.getLeadTaskId(),aid);
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public List<OdmMessageRelationVo> link(Long id, OdmMessageRelationBo r) {
        require("odm:customerMessage:link");var m=message(id);lockMessage(id);m=message(id);
        Long cid = r.getCustomerId()==null ? m.getCustomerId() : r.getCustomerId();
        if (m.getCustomerId()!=null && !m.getCustomerId().equals(cid)) throw new ServiceException("请先解除原客户及业务关联");
        validateRelations(r,cid);r.setCustomerId(cid);
        var update=new OdmCustomerMessage();update.setMessageId(id);update.setCustomerId(cid);messageMapper.updateById(update);
        writeRelations("message",id,r,null);event(id,"LINK",r);return relations("message",id);
    }
    private void lockMessage(Long id) {
        messageMapper.selectOne(Wrappers.<OdmCustomerMessage>lambdaQuery().eq(OdmCustomerMessage::getMessageId,id).last("FOR UPDATE"));
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public void unlink(Long id,Long relationId) {
        require("odm:customerMessage:link");message(id);lockMessage(id);
        var r=relationMapper.selectById(relationId);
        if(r==null || !"message".equals(r.getSourceType()) || !id.equals(r.getSourceId())) throw new ServiceException("关系不属于消息");
        if("customer".equals(r.getObjectType())) {
            if(relations("message",id).stream().anyMatch(x->!"customer".equals(x.getObjectType()))) throw new ServiceException("请先解除品牌、项目和任务关联");
            if(cmMapper.selectCount(Wrappers.<OdmCommunicationMessage>lambdaQuery().eq(OdmCommunicationMessage::getMessageId,id))>0) throw new ServiceException("已有沟通记录，不允许解除客户");
            messageMapper.update(null,Wrappers.<OdmCustomerMessage>lambdaUpdate().eq(OdmCustomerMessage::getMessageId,id).set(OdmCustomerMessage::getCustomerId,null));
        }
        r.setActive(false);relationMapper.updateById(r);event(id,"UNLINK",relationId);
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public OdmCustomerMessageVo status(OdmMessageStatusBo r) {
        require("odm:customerMessage:edit");message(r.getMessageId());lockMessage(r.getMessageId());oneOf(r.getStatus(),"处理状态","NEW","PROCESSING","DONE","IGNORED");user(r.getAssigneeId());
        var m=new OdmCustomerMessage();m.setMessageId(r.getMessageId());m.setStatus(r.getStatus());m.setAssigneeId(r.getAssigneeId());messageMapper.updateById(m);event(r.getMessageId(),"STATUS",r);return message(r.getMessageId());
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public OdmMessageAnalysisVo analysis(OdmMessageAnalysisBo r) {
        require("odm:customerMessage:analyze");message(r.getMessageId());lockMessage(r.getMessageId());
        String requestHash=digest(JsonUtils.toJsonString(r));
        var existing=analysisMapper.selectList(Wrappers.<OdmMessageAnalysis>lambdaQuery().eq(OdmMessageAnalysis::getMessageId,r.getMessageId()).eq(OdmMessageAnalysis::getCreateBy,LoginHelper.getUserId()).eq(OdmMessageAnalysis::getRequestHash,requestHash));
        if(!existing.isEmpty())return analysisMapper.selectVoById(existing.getFirst().getAnalysisId());
        if(r.getConfidence()!=null && (r.getConfidence().signum()<0 || r.getConfidence().compareTo(java.math.BigDecimal.ONE)>0)) throw new ServiceException("置信度必须在0到1之间");
        var a=MapstructUtils.convert(r,OdmMessageAnalysis.class);a.setRequestHash(requestHash);a.setState("SUGGESTED");analysisMapper.insert(a);event(r.getMessageId(),"AI_ANALYSIS",a.getAnalysisId());return analysisMapper.selectVoById(a.getAnalysisId());
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public OdmMessageAnalysisVo confirm(OdmMessageConfirmationBo r) {
        require("odm:customerMessage:confirm");text(r.getApprovalSource(),"审批来源",100);text(r.getApprovalId(),"审批编号",150);oneOf(r.getApprovalResult(),"审批结果","APPROVED");
        var a=analysisMapper.selectById(r.getAnalysisId());if(a==null)throw new ServiceException("分析不存在");message(a.getMessageId());lockMessage(a.getMessageId());a=analysisMapper.selectById(r.getAnalysisId());
        String hash=digest(JsonUtils.toJsonString(r));
        if("CONFIRMED".equals(a.getState())) {if(!hash.equals(a.getApprovalHash()))throw new ServiceException("已确认分析不允许覆盖；相同审批重试须相同内容");return analysisMapper.selectVoById(a.getAnalysisId());}
        if(r.getConfirmedRelations()!=null) {require("odm:customerMessage:link");link(a.getMessageId(),r.getConfirmedRelations());
            for(var rel : relations("message",a.getMessageId())) {
                var update = new OdmMessageRelation();update.setRelationId(rel.getRelationId());update.setAnalysisId(a.getAnalysisId());relationMapper.updateById(update);
            }}
        a.setApprovalSource(r.getApprovalSource());a.setApprovalId(r.getApprovalId());a.setApprovalHash(hash);
        a.setConfirmedSummary(r.getConfirmedSummary());a.setConfirmedRequirements(r.getConfirmedRequirements());a.setConfirmedBy(LoginHelper.getUserId());a.setConfirmedDingUserId(OdmMessageCaller.dingUserId());a.setConfirmedAt(LocalDateTime.now());a.setState("CONFIRMED");analysisMapper.updateById(a);event(a.getMessageId(),"APPROVAL_CONFIRMED",r);return analysisMapper.selectVoById(a.getAnalysisId());
    }
    @Override public PageResult<OdmCustomerCommunicationVo> communications(OdmMessageQueryBo q,PageQuery page) {
        require("odm:communication:list");
        var w=Wrappers.<OdmCustomerCommunication>lambdaQuery().eq(q.getCustomerId()!=null,OdmCustomerCommunication::getCustomerId,q.getCustomerId())
            .eq(q.getContactId()!=null,OdmCustomerCommunication::getContactId,q.getContactId()).eq(q.getChannel()!=null,OdmCustomerCommunication::getCommunicationType,q.getChannel())
            .ge(q.getStartTime()!=null,OdmCustomerCommunication::getOccurredAt,q.getStartTime()).le(q.getEndTime()!=null,OdmCustomerCommunication::getOccurredAt,q.getEndTime())
            .orderByDesc(OdmCustomerCommunication::getOccurredAt).orderByDesc(OdmCustomerCommunication::getCommunicationId);
        if(q.getKeyword()!=null&&!q.getKeyword().isBlank())w.and(x->x.like(OdmCustomerCommunication::getSubject,q.getKeyword()).or().like(OdmCustomerCommunication::getContent,q.getKeyword()));
        if(q.getObjectId()!=null) {
            oneOf(q.getObjectType(),"业务对象","customer","brand","project","task");
            var ids=relationMapper.selectList(Wrappers.<OdmMessageRelation>lambdaQuery().eq(OdmMessageRelation::getSourceType,"communication").eq(OdmMessageRelation::getObjectType,q.getObjectType()).eq(OdmMessageRelation::getObjectId,q.getObjectId()).eq(OdmMessageRelation::getActive,true)).stream().map(OdmMessageRelation::getSourceId).toList();
            if(ids.isEmpty())return PageResult.build(List.of(),0);w.in(OdmCustomerCommunication::getCommunicationId,ids);
        }
        if(q.getMessageId()!=null) {
            message(q.getMessageId());var ids=cmMapper.selectList(Wrappers.<OdmCommunicationMessage>lambdaQuery().eq(OdmCommunicationMessage::getMessageId,q.getMessageId())).stream().map(OdmCommunicationMessage::getCommunicationId).toList();
            if(ids.isEmpty())return PageResult.build(List.of(),0);w.in(OdmCustomerCommunication::getCommunicationId,ids);
        }
        var p=communicationMapper.scopedPage(bounded(page).build(),w);fillCommunicationNames(p.getRecords());return PageResult.build(p.getRecords(),p.getTotal());
    }
    private void fillCommunicationNames(List<OdmCustomerCommunicationVo> rows) {
        if(rows.isEmpty())return;
        var cids=rows.stream().map(OdmCustomerCommunicationVo::getCustomerId).filter(Objects::nonNull).distinct().toList();
        var tids=rows.stream().map(OdmCustomerCommunicationVo::getContactId).filter(Objects::nonNull).distinct().toList();
        var uids=rows.stream().map(OdmCustomerCommunicationVo::getNextOwnerId).filter(Objects::nonNull).distinct().toList();
        var cs=new HashMap<Long,String>();var ts=new HashMap<Long,String>();
        if(!cids.isEmpty())for(var c:customerMapper.selectByIds(cids))cs.put(c.getCustomerId(),c.getCustomerName());
        if(!tids.isEmpty())for(var t:contactMapper.selectByIds(tids))ts.put(t.getContactId(),t.getContactName());
        var us=uids.isEmpty()?Map.<Long,String>of():userService.selectUserNicksByIds(uids);
        for(var row:rows){row.setCustomerName(cs.get(row.getCustomerId()));row.setContactName(ts.get(row.getContactId()));row.setNextOwnerName(us.get(row.getNextOwnerId()));}
    }
    private OdmCustomerCommunicationVo communicationRow(Long id) {
        require("odm:communication:query");var rows=communicationMapper.scopedList(Wrappers.<OdmCustomerCommunication>lambdaQuery().eq(OdmCustomerCommunication::getCommunicationId,id));if(rows.isEmpty())throw new ServiceException("沟通不存在或不在数据范围");fillCommunicationNames(rows);return rows.getFirst();
    }
    @Override public OdmCommunicationDetailVo communication(Long id) {
        var c=communicationRow(id);
        var ms=cmMapper.selectList(Wrappers.<OdmCommunicationMessage>lambdaQuery().eq(OdmCommunicationMessage::getCommunicationId,id)).stream().map(x->message(x.getMessageId())).toList();
        return new OdmCommunicationDetailVo(c,ms,relations("communication",id),attachments("communication",id));
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public OdmCustomerCommunicationVo createCommunication(OdmCustomerCommunicationBo r) {
        require("odm:communication:add");text(r.getRequestKey(),"幂等请求编号",100);text(r.getSubject(),"主题",500);text(r.getContent(),"沟通内容",2000000);
        oneOf(r.getCommunicationType(),"沟通方式","EMAIL","DINGTALK","PHONE","MEETING","OTHER");oneOf(r.getDirection(),"沟通方向","INBOUND","OUTBOUND");
        if(r.getOccurredAt()==null)throw new ServiceException("沟通时间必填");customer(r.getCustomerId());
        var c=customerMapper.selectOne(Wrappers.<OdmCustomer>lambdaQuery().eq(OdmCustomer::getCustomerId,r.getCustomerId()).last("FOR UPDATE"));
        String hash=digest(JsonUtils.toJsonString(r));var old=communicationMapper.selectList(Wrappers.<OdmCustomerCommunication>lambdaQuery().eq(OdmCustomerCommunication::getCreateBy,LoginHelper.getUserId()).eq(OdmCustomerCommunication::getRequestKey,r.getRequestKey()));
        if(!old.isEmpty()){if(!hash.equals(old.getFirst().getRequestHash()))throw new ServiceException("幂等编号已用于其他内容");return communicationRow(old.getFirst().getCommunicationId());}
        if(r.getContactId()!=null){var ct=contactMapper.selectById(r.getContactId());if(ct==null||!r.getCustomerId().equals(ct.getCustomerId()))throw new ServiceException("联系人不属于客户");}
        user(r.getNextOwnerId());
        if(r.getParticipantUserIds()!=null && !r.getParticipantUserIds().isBlank()) {
            text(r.getParticipantUserIds(),"沟通人员",2000);
            for(String uid:r.getParticipantUserIds().split(",")) {try{user(Long.valueOf(uid.trim()));}catch(NumberFormatException ex){throw new ServiceException("沟通人员格式错误");}}
        }
        if((r.getNextAt()!=null || r.getNextPlan()!=null && !r.getNextPlan().isBlank()) && r.getNextOwnerId()==null)throw new ServiceException("下一步计划必须指定责任人");
        if(r.getMessageIds()!=null)for(Long mid:new java.util.TreeSet<>(r.getMessageIds())){lockMessage(mid);var m=message(mid);if(!r.getCustomerId().equals(m.getCustomerId()))throw new ServiceException("请先将原始消息关联到同一客户");}
        if(r.getRelatedObjects()!=null)for(var rel:r.getRelatedObjects())validateRelations(rel,r.getCustomerId());
        var e=MapstructUtils.convert(r,OdmCustomerCommunication.class);e.setCommunicationCode("COM-"+UUID.randomUUID());e.setRequestHash(hash);communicationMapper.insert(e);
        relation("communication",e.getCommunicationId(),"customer",r.getCustomerId(),null);
        if(r.getRelatedObjects()!=null)for(var rel:r.getRelatedObjects())writeRelations("communication",e.getCommunicationId(),rel,null);
        if(r.getMessageIds()!=null)for(Long mid:new LinkedHashSet<>(r.getMessageIds())){var cm=new OdmCommunicationMessage();cm.setMessageId(mid);cm.setCommunicationId(e.getCommunicationId());cmMapper.insert(cm);event(mid,"COMMUNICATION_CREATED",e.getCommunicationId());}
        if(r.getAttachments()!=null)for(Long id:new LinkedHashSet<>(r.getAttachments()))addAttachment("communication",e.getCommunicationId(),id);
        event(0L,"COMMUNICATION_ARCHIVED",java.util.Map.of("communicationId",e.getCommunicationId(),"requestKey",r.getRequestKey()));
        return communicationRow(e.getCommunicationId());
    }
    @Override public List<OdmCustomerContactVo> contacts(Long cid) {require("odm:contact:list");customer(cid);return contactMapper.scopedList(Wrappers.<OdmCustomerContact>lambdaQuery().eq(OdmCustomerContact::getCustomerId,cid));}
    @Override @Transactional(rollbackFor=Exception.class)
    public OdmCustomerContactVo saveContact(OdmCustomerContactBo r) {
        require(r.getContactId()==null?"odm:contact:add":"odm:contact:edit");customer(r.getCustomerId());text(r.getContactName(),"联系人姓名",100);
        if(r.getEmail()!=null&&!r.getEmail().isBlank()){if(r.getEmail().length()>254||!r.getEmail().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))throw new ServiceException("邮箱格式无效");r.setEmail(r.getEmail().trim().toLowerCase(Locale.ROOT));}
        if(r.getStatus()==null)r.setStatus("ACTIVE");oneOf(r.getStatus(),"联系人状态","ACTIVE","INACTIVE");
        var e=MapstructUtils.convert(r,OdmCustomerContact.class);
        if(e.getContactId()==null)contactMapper.insert(e);else{var old=contactMapper.scopedList(Wrappers.<OdmCustomerContact>lambdaQuery().eq(OdmCustomerContact::getContactId,e.getContactId()));if(old.isEmpty()||!old.getFirst().getCustomerId().equals(r.getCustomerId()))throw new ServiceException("联系人不存在或不允许改归属");contactMapper.updateById(e);}
        return contactMapper.selectVoById(e.getContactId());
    }
    @Override public List<OdmMessageAccountVo> accounts() {require("odm:messageAccount:list");return accountMapper.scopedList(Wrappers.<OdmMessageAccount>lambdaQuery().orderByAsc(OdmMessageAccount::getAccountId));}
    @Override @Transactional(rollbackFor=Exception.class)
    public OdmMessageAccountVo saveAccount(OdmMessageAccountBo r) {
        require("odm:messageAccount:edit");text(r.getAccountName(),"账户名称",100);text(r.getHost(),"IMAP主机",255);text(r.getUsername(),"邮箱用户名",254);
        oneOf(r.getChannel(),"渠道","EMAIL");if(r.getPort()==null)r.setPort(993);if(r.getPort()<1||r.getPort()>65535)throw new ServiceException("端口无效");
        if(r.getCredentialRef()==null||!r.getCredentialRef().matches("ODM_MAIL_[A-Z0-9_]+"))throw new ServiceException("凭据必须引用ODM_MAIL_前缀环境变量");user(r.getOwnerUserId());if(r.getOwnerUserId()==null)throw new ServiceException("接收处理人必填");
        if(r.getFolderName()==null||r.getFolderName().isBlank())r.setFolderName("INBOX");
        var e=MapstructUtils.convert(r,OdmMessageAccount.class);e.setOwnerDeptId(userService.selectById(r.getOwnerUserId()).getDeptId());if(e.getEnabled()==null)e.setEnabled(false);
        if(e.getAccountId()==null)accountMapper.insert(e);else{
            account(e.getAccountId());var original=accountMapper.selectById(e.getAccountId());
            if(original.getCursor()!=null && (!Objects.equals(original.getHost(),e.getHost()) || !Objects.equals(original.getUsername(),e.getUsername()) || !Objects.equals(original.getFolderName(),e.getFolderName()) || !Objects.equals(original.getChannel(),e.getChannel())))
                throw new ServiceException("已同步账户不能更换服务器、邮箱或文件夹，请新建渠道账户");
            accountMapper.updateById(e);
        }return accountMapper.selectVoById(e.getAccountId());
    }
    public OdmMessageAccountVo account(Long id) {
        require("odm:messageAccount:list");var rows=accountMapper.scopedList(Wrappers.<OdmMessageAccount>lambdaQuery().eq(OdmMessageAccount::getAccountId,id));if(rows.isEmpty())throw new ServiceException("渠道账户不存在或不在数据范围");return rows.getFirst();
    }
    @Override public List<OdmMessageSyncVo> syncStatus(Long id,LocalDateTime start,LocalDateTime end) {
        account(id);return syncMapper.selectVoList(Wrappers.<OdmMessageSync>lambdaQuery().eq(OdmMessageSync::getAccountId,id).ge(start!=null,OdmMessageSync::getStartedAt,start).le(end!=null,OdmMessageSync::getStartedAt,end).orderByDesc(OdmMessageSync::getSyncId).last("LIMIT 200"));
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public Long createLeadTask(OdmMessageLeadTaskBo r) {
        require("odm:task:add");var m=message(r.getMessageId());lockMessage(r.getMessageId());m=message(r.getMessageId());
        if(m.getOriginTaskId()!=null){
            object("task",m.getOriginTaskId(),m.getCustomerId());var old=taskMapper.selectById(m.getOriginTaskId());
            if(!Objects.equals(old.getProjectId(),r.getProjectId()) || !Objects.equals(old.getTaskName(),r.getProductName()) || !Objects.equals(old.getTaskType(),r.getBusinessType()) || !Objects.equals(old.getDemandDesc(),r.getRequirements()))
                throw new ServiceException("该消息已创建线索任务，重复调用内容必须一致");
            return m.getOriginTaskId();
        }if(m.getCustomerId()==null)throw new ServiceException("消息尚未确认客户");object("project",r.getProjectId(),m.getCustomerId());
        if(r.getProjectId()==null)throw new ServiceException("必须指定现有ODM项目");text(r.getProductName(),"产品名称",200);oneOf(r.getBusinessType(),"业务类型","1","2","3");
        var bo=new OdmTaskBo();bo.setProjectId(r.getProjectId());bo.setTaskName(r.getProductName());bo.setTaskType(r.getBusinessType());bo.setDemandDesc(r.getRequirements());
        bo.setTaskCode("MSG-"+r.getMessageId());taskService.insertByBo(bo);
        var u=new OdmCustomerMessage();u.setMessageId(r.getMessageId());u.setOriginTaskId(bo.getTaskId());messageMapper.updateById(u);
        relation("message",r.getMessageId(),"task",bo.getTaskId(),null);relation("message",r.getMessageId(),"project",r.getProjectId(),null);event(r.getMessageId(),"CREATE_LEAD_TASK",bo.getTaskId());return bo.getTaskId();
    }
}
