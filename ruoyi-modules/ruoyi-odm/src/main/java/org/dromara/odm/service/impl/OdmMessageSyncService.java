package org.dromara.odm.service.impl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.redisson.api.RedissonClient;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.odm.message.MessageChannelAdapter;
import org.dromara.odm.domain.*;
import org.dromara.odm.domain.bo.OdmMessageAnalysisBo;
import org.dromara.odm.domain.vo.OdmMessageSyncVo;
import org.dromara.odm.mapper.*;
import org.dromara.system.api.BusinessFileIngress;
import java.time.LocalDateTime;
import java.util.*;
/** 账户级互斥；逐封事务保存原文/附件关联后推进游标，失败从原游标重试。 */
@Service @RequiredArgsConstructor
public class OdmMessageSyncService {
    private final List<MessageChannelAdapter> adapters;
    private final OdmMessageAccountMapper accountMapper;
    private final OdmCustomerMessageMapper messageMapper;
    private final OdmMessageThreadMapper threadMapper;
    private final OdmMessageParticipantMapper participantMapper;
    private final OdmCustomerContactMapper contactMapper;
    private final OdmMessageAnalysisMapper analysisMapper;
    private final OdmMessageProcessingMapper processingMapper;
    private final OdmBizFileMapper fileMapper;
    private final OdmMessageAttachmentMapper attachmentMapper;
    private final OdmMessageSyncMapper syncMapper;
    private final OdmMessageCenterServiceImpl service;
    private final TransactionTemplate transaction;
    private final RedissonClient redisson;
    private final BusinessFileIngress files;
    public OdmMessageSyncVo sync(Long accountId) {
        OdmMessageCenterServiceImpl.require("odm:messageAccount:sync");service.account(accountId);
        var lock=redisson.getLock("odm:mail:sync:"+accountId);if(!lock.tryLock())throw new ServiceException("该账户正在同步，请稍后重试");
        var log=new OdmMessageSync();log.setAccountId(accountId);log.setStartedAt(LocalDateTime.now());log.setSyncStatus("RUNNING");log.setReceivedCount(0);log.setDuplicateCount(0);log.setFailedCount(0);
        try {
            var account=accountMapper.selectById(accountId);if(!Boolean.TRUE.equals(account.getEnabled()))throw new ServiceException("账户尚未启用");
            log.setCursorBefore(account.getCursor());syncMapper.insert(log);
            var adapter=adapters.stream().filter(x->x.channel().equals(account.getChannel())).findFirst().orElseThrow(()->new ServiceException("不支持的渠道"));
            var batch=adapter.receive(account);
            for(var inbound:batch.messages()) {
                Boolean inserted=transaction.execute(status->archive(account,batch.uidValidity(),inbound));
                if(Boolean.TRUE.equals(inserted))log.setReceivedCount(log.getReceivedCount()+1);else log.setDuplicateCount(log.getDuplicateCount()+1);
                log.setCursorAfter(inbound.cursor());
            }
            log.setSyncStatus("SUCCESS");
        } catch(Exception e) {
            log.setSyncStatus("FAILED");log.setFailedCount(log.getFailedCount()+1);
            // 不保存异常消息，以免连接凭据或原文进入同步日志。
            log.setErrorCode(e.getClass().getSimpleName());
            if(log.getSyncId()==null)syncMapper.insert(log);
        } finally {
            log.setFinishedAt(LocalDateTime.now());syncMapper.updateById(log);lock.unlock();
        }
        return syncMapper.selectVoById(log.getSyncId());
    }
    private Boolean archive(OdmMessageAccount account,String validity,MessageChannelAdapter.Inbound in) {
        String contentHash=OdmMessageCenterServiceImpl.digest(Base64.getEncoder().encodeToString(in.raw()));
        if(!messageMapper.selectList(Wrappers.<OdmCustomerMessage>lambdaQuery().eq(OdmCustomerMessage::getAccountId,account.getAccountId()).and(q->q.eq(OdmCustomerMessage::getExternalId,in.externalId()).or().eq(OdmCustomerMessage::getContentHash,contentHash))).isEmpty()) {cursor(account,validity,in.cursor());return false;}
        String root=threadRoot(in);
        var threads=threadMapper.selectList(Wrappers.<OdmMessageThread>lambdaQuery().eq(OdmMessageThread::getAccountId,account.getAccountId()).eq(OdmMessageThread::getThreadKey,root));
        Long threadId;
        if(threads.isEmpty()) {var t=new OdmMessageThread();t.setAccountId(account.getAccountId());t.setThreadKey(root);t.setSubject(in.subject());threadMapper.insert(t);threadId=t.getThreadId();}else threadId=threads.getFirst().getThreadId();
        var m=new OdmCustomerMessage();m.setAccountId(account.getAccountId());m.setExternalId(in.externalId());m.setThreadId(threadId);m.setRfcMessageId(in.rfcMessageId());m.setInReplyTo(in.inReplyTo());m.setReferencesText(in.references());m.setSubject(in.subject());m.setBodyText(in.text());m.setBodyHtml(in.html());m.setChannel(account.getChannel());m.setReceivedAt(in.receivedAt());m.setStatus("NEW");m.setAssigneeId(account.getOwnerUserId());
        // base64保留字节级RFC822，不受正文字符集转换影响。
        m.setContentHash(contentHash);m.setRawContent(Base64.getEncoder().encodeToString(in.raw()));m.setRawOssId(files.upload(in.raw(),"original.eml","message/rfc822"));
        m.setSender(in.participants().stream().filter(p->"FROM".equals(p.role())).map(MessageChannelAdapter.Participant::address).findFirst().orElse(null));
        m.setCreateBy(account.getOwnerUserId());m.setUpdateBy(account.getOwnerUserId());m.setCreateDept(account.getOwnerDeptId());messageMapper.insert(m);
        for(var p:in.participants()){var e=new OdmMessageParticipant();e.setMessageId(m.getMessageId());e.setParticipantRole(p.role());e.setAddress(p.address());e.setDisplayName(p.displayName());participantMapper.insert(e);}
        int sort=0;
        for(var attachment:in.attachments()){
            Long oid=files.upload(attachment.bytes(),attachment.name(),attachment.contentType());
            var f=new OdmBizFile();f.setBizType("message");f.setBizId(m.getMessageId());f.setOssId(oid);f.setFileNameSnapshot(attachment.name());f.setSortNum(sort++);fileMapper.insert(f);
            var meta=new OdmMessageAttachment();meta.setMessageId(m.getMessageId());meta.setOssId(oid);meta.setContentType(attachment.contentType());meta.setFileSize((long)attachment.bytes().length);meta.setContentId(attachment.contentId());attachmentMapper.insert(meta);
        }
        if(m.getSender()!=null){var contacts=contactMapper.selectList(Wrappers.<OdmCustomerContact>lambdaQuery().eq(OdmCustomerContact::getEmail,m.getSender().toLowerCase(Locale.ROOT)).eq(OdmCustomerContact::getStatus,"ACTIVE"));
            if(!contacts.isEmpty()){var a=new OdmMessageAnalysis();a.setMessageId(m.getMessageId());a.setSummary("联系人邮箱精确匹配，待外部审批或人工确认");a.setSuggestedRelations(JsonUtils.toJsonString(contacts.stream().map(x->Map.of("customerId",x.getCustomerId(),"contactId",x.getContactId())).toList()));a.setState("SUGGESTED");analysisMapper.insert(a);}}
        var event=new OdmMessageProcessing();event.setMessageId(m.getMessageId());event.setAction("RECEIVED");event.setOperatorId(LoginHelper.getUserId());event.setDingUserId(OdmMessageCaller.dingUserId());event.setDetail("channel="+account.getChannel());processingMapper.insert(event);
        cursor(account,validity,in.cursor());return true;
    }
    static String threadRoot(MessageChannelAdapter.Inbound in) {
        String key=in.rfcMessageId();
        if(in.references()!=null&&!in.references().isBlank())key=in.references().trim().split("\\s+")[0];
        else if(in.inReplyTo()!=null&&!in.inReplyTo().isBlank())key=in.inReplyTo().trim();
        if(key==null||key.isBlank())key="external:"+in.externalId();
        return OdmMessageCenterServiceImpl.digest(key);
    }
    private void cursor(OdmMessageAccount account,String validity,String value){var u=new OdmMessageAccount();u.setAccountId(account.getAccountId());u.setUidValidity(validity);u.setCursor(value);accountMapper.updateById(u);}
}
