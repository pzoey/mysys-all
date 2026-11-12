package org.dromara.odm.service.impl;
import org.dromara.odm.message.MessageChannelAdapter.Inbound;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class OdmMessageThreadTest {
    private Inbound mail(String id,String reply,String refs){return new Inbound("1:1",id,reply,refs,"subject","body",null,null,new byte[0],List.of(),List.of(),"1");}
    @Test void referencesShareRootWithoutSubjectMatching(){
        String root=OdmMessageSyncService.threadRoot(mail("<root>",null,null));
        assertEquals(root,OdmMessageSyncService.threadRoot(mail("<reply>","<root>","<root> <middle>")));
        assertNotEquals(root,OdmMessageSyncService.threadRoot(mail("<other>",null,null)));
    }
}
