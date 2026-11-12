package org.dromara.system.api;
/** 外部渠道文件入现有 OSS 文件中心。 */
public interface BusinessFileIngress {
    /** 返回文件中心ID，不创建另一份文件表。 */
    Long upload(byte[] content, String filename, String contentType);
}
