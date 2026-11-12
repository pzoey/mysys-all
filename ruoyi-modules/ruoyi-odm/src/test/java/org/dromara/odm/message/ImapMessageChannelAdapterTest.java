package org.dromara.odm.message;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import jakarta.mail.util.ByteArrayDataSource;
import jakarta.activation.DataHandler;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class ImapMessageChannelAdapterTest {
    @Test void preservesMimeBodyAttachmentAndRawBytes()throws Exception{
        var message=new MimeMessage(Session.getInstance(new Properties()));
        message.setSubject("客户需求", "UTF-8");
        var multi=new MimeMultipart();var body=new MimeBodyPart();body.setText("需要新产品", "UTF-8");multi.addBodyPart(body);
        var attachment=new MimeBodyPart();byte[] content={0,1,2,(byte)255};attachment.setDataHandler(new DataHandler(new ByteArrayDataSource(content,"application/octet-stream")));attachment.setFileName("sample.bin");multi.addBodyPart(attachment);message.setContent(multi);message.saveChanges();
        var text=new StringBuilder();var html=new StringBuilder();var files=new ArrayList<MessageChannelAdapter.Attachment>();
        ImapMessageChannelAdapter.parse(message,text,html,files,0,new long[]{0});
        assertTrue(text.toString().contains("需要新产品"));assertEquals(1,files.size());assertArrayEquals(content,files.getFirst().bytes());
        var raw=ImapMessageChannelAdapter.raw(message);var restored=new MimeMessage(Session.getInstance(new Properties()),new java.io.ByteArrayInputStream(raw));assertEquals("客户需求",restored.getSubject());
    }
    @Test void refusesExcessiveMimeDepth()throws Exception{
        var part=new MimeBodyPart();part.setText("test");
        assertThrows(MessagingException.class,()->ImapMessageChannelAdapter.parse(part,new StringBuilder(),new StringBuilder(),new ArrayList<>(),21,new long[]{0}));
    }
}
