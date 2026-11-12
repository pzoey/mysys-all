package org.dromara.system.service.impl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.dromara.system.api.BusinessFileIngress;
import org.dromara.system.service.ISysOssService;
import java.io.*;
/** 复用现有上传及存储配置。 */
@Service @RequiredArgsConstructor
public class BusinessFileIngressImpl implements BusinessFileIngress {
    private final ISysOssService ossService;
    public Long upload(byte[] content, String filename, String contentType) {
        MultipartFile file = new MultipartFile() {
            public String getName() { return "file"; }
            public String getOriginalFilename() { return filename; }
            public String getContentType() { return contentType; }
            public boolean isEmpty() { return content.length == 0; }
            public long getSize() { return content.length; }
            public byte[] getBytes() { return content.clone(); }
            public InputStream getInputStream() { return new ByteArrayInputStream(content); }
            public void transferTo(File destination) throws IOException {
                java.nio.file.Files.write(destination.toPath(), content);
            }
        };
        return ossService.upload(file, null).getOssId();
    }
}
