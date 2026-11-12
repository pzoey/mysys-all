package org.dromara.odm.message;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import org.dromara.odm.domain.OdmMessageAccount;
import org.springframework.stereotype.Component;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
/** IMAPS只读接收；不改已读、不删除邮件、不发送。 */
@Component
public class ImapMessageChannelAdapter implements MessageChannelAdapter {
    private static final int MAX_RAW=25*1024*1024;
    public String channel(){return "EMAIL";}
    public Batch receive(OdmMessageAccount a) throws Exception {
        String secret=System.getenv(a.getCredentialRef());
        if(secret==null||secret.isBlank())throw new MessagingException("CREDENTIAL_NOT_CONFIGURED");
        Properties props=new Properties();
        props.setProperty("mail.imaps.connectiontimeout","10000");props.setProperty("mail.imaps.timeout","20000");props.setProperty("mail.imaps.writetimeout","20000");
        props.setProperty("mail.imaps.ssl.checkserveridentity","true");
        props.setProperty("mail.imaps.peek","true");
        Store store=Session.getInstance(props).getStore("imaps");Folder folder=null;
        try {
            store.connect(a.getHost(),a.getPort(),a.getUsername(),secret);
            folder=store.getFolder(a.getFolderName());folder.open(Folder.READ_ONLY);
            if(!(folder instanceof UIDFolder uid))throw new MessagingException("UID_FOLDER_REQUIRED");
            String validity=Long.toString(uid.getUIDValidity());
            long previous=Objects.equals(validity,a.getUidValidity())&&a.getCursor()!=null?Long.parseLong(a.getCursor()):0;
            var found=uid.getMessagesByUID(previous+1,UIDFolder.LASTUID);
            List<Message> selected=new ArrayList<>(Arrays.asList(found));selected.sort(Comparator.comparingLong(m->{try{return uid.getUID(m);}catch(MessagingException e){throw new IllegalStateException(e);}}));
            List<Inbound> messages=new ArrayList<>();
            for(Message m:selected.stream().limit(50).toList()) {
                long value=uid.getUID(m);if(value<=previous)continue;
                byte[] raw=raw(m);var parts=new ArrayList<Participant>();
                participants(parts,"FROM",m.getFrom());participants(parts,"TO",m.getRecipients(Message.RecipientType.TO));participants(parts,"CC",m.getRecipients(Message.RecipientType.CC));
                var files=new ArrayList<Attachment>();StringBuilder text=new StringBuilder(),html=new StringBuilder();parse(m,text,html,files,0,new long[]{0});
                Date received=m.getReceivedDate();if(received==null)received=m.getSentDate();
                messages.add(new Inbound(validity+":"+value,header(m,"Message-ID"),header(m,"In-Reply-To"),header(m,"References"),m.getSubject(),text.toString(),html.toString(),received==null?LocalDateTime.now():LocalDateTime.ofInstant(received.toInstant(),ZoneId.of("Asia/Shanghai")),raw,parts,files,Long.toString(value)));
            }
            return new Batch(validity,messages);
        } finally {if(folder!=null&&folder.isOpen())folder.close(false);if(store.isConnected())store.close();}
    }
    private static String header(Message m,String name)throws MessagingException {var h=m.getHeader(name);return h==null?null:String.join(" ",h);}
    static byte[] raw(Message m)throws IOException,MessagingException {
        if(m.getSize()>MAX_RAW)throw new MessagingException("MESSAGE_SIZE_LIMIT");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        m.writeTo(new FilterOutputStream(bytes){private int size;public void write(int b)throws IOException{if(++size>MAX_RAW)throw new IOException("MESSAGE_SIZE_LIMIT");out.write(b);}public void write(byte[] b,int off,int len)throws IOException{if((long)size+len>MAX_RAW)throw new IOException("MESSAGE_SIZE_LIMIT");size+=len;out.write(b,off,len);}});
        return bytes.toByteArray();
    }
    private static void participants(List<Participant> target,String role,Address[] addresses) {
        if(addresses==null)return;for(Address a:addresses){if(a instanceof InternetAddress i)target.add(new Participant(role,i.getAddress(),i.getPersonal()));else target.add(new Participant(role,a.toString(),null));}
    }
    static void parse(Part part,StringBuilder text,StringBuilder html,List<Attachment> files,int depth,long[] total)throws Exception {
        if(depth>20||files.size()>50)throw new MessagingException("MIME_PART_LIMIT");
        if(part.isMimeType("multipart/*")){Multipart mp=(Multipart)part.getContent();for(int i=0;i<mp.getCount();i++)parse(mp.getBodyPart(i),text,html,files,depth+1,total);return;}
        String filename=part.getFileName();boolean attachment=filename!=null||Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())||Part.INLINE.equalsIgnoreCase(part.getDisposition());
        if(!attachment&&part.isMimeType("text/plain")){text.append(part.getContent()).append('\n');return;}
        if(!attachment&&part.isMimeType("text/html")){html.append(part.getContent()).append('\n');return;}
        try(InputStream in=part.getInputStream()) {
            byte[] data=in.readNBytes(20*1024*1024+1);total[0]+=data.length;
            if(data.length>20*1024*1024||total[0]>MAX_RAW)throw new MessagingException("ATTACHMENT_SIZE_LIMIT");
            String name=filename==null?"attachment":MimeUtility.decodeText(filename);name=name.replaceAll("[\\\\/\\r\\n]","_");
            var cid=part.getHeader("Content-ID");
            files.add(new Attachment(name,part.getContentType(),cid==null?null:String.join(" ",cid),data));
        }
    }
}
