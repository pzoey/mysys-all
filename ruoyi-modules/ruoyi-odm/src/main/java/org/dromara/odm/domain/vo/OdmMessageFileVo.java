package org.dromara.odm.domain.vo;
/** 对外文件展示，与消息附件元数据持久化VO分开。 */
public record OdmMessageFileVo(Long fileId, Long ossId, String name, String type, Long size, String previewUrl) {}
