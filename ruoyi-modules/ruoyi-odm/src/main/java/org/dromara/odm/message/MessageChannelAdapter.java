package org.dromara.odm.message;
import org.dromara.odm.domain.OdmMessageAccount;
import java.time.LocalDateTime;
import java.util.List;
/** 渠道接收与ODM业务隔离；供应商API可实现同一接口。 */
public interface MessageChannelAdapter {
    String channel();
    /** 批次在账户游标之后，禁止移动游标越过未成功归档的消息。 */
    Batch receive(OdmMessageAccount account) throws Exception;
    record Participant(String role,String address,String displayName) {}
    record Attachment(String name,String contentType,String contentId,byte[] bytes) {}
    record Inbound(String externalId,String rfcMessageId,String inReplyTo,String references,
        String subject,String text,String html,LocalDateTime receivedAt,byte[] raw,
        List<Participant> participants,List<Attachment> attachments,String cursor) {}
    record Batch(String uidValidity,List<Inbound> messages) {}
}
