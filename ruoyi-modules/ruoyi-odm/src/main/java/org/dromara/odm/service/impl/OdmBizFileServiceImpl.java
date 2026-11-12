package org.dromara.odm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.odm.domain.OdmBizFile;
import org.dromara.odm.domain.bo.OdmBizFileBo;
import org.dromara.odm.domain.vo.OdmBizFileVo;
import org.dromara.odm.mapper.OdmBizFileMapper;
import org.dromara.odm.service.IOdmBizFileService;
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.OssDTO;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
@Service
public class OdmBizFileServiceImpl implements IOdmBizFileService {
    private final OdmBizFileMapper fileMapper;
    private final OssService ossService;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private org.dromara.odm.service.IOdmMessageCenterService messageCenter;
    private boolean messageSource(String type) { return "message".equals(type) || "communication".equals(type); }

    @Override
    public List<OdmBizFileVo> listByBiz(String bizType, Long bizId) {
        if (messageSource(bizType)) messageCenter.assertSourceAccess(bizType,bizId,"odm:file:list");
        return fileMapper.selectVoList(Wrappers.<OdmBizFile>lambdaQuery()
            .eq(OdmBizFile::getBizType, bizType)
            .eq(OdmBizFile::getBizId, bizId)
            .orderByAsc(OdmBizFile::getSortNum)
            .orderByDesc(OdmBizFile::getFileId));
    }

    @Override
    public Boolean insertByBo(OdmBizFileBo bo) {
        if (messageSource(bo.getBizType())) {
            messageCenter.assertSourceAccess(bo.getBizType(),bo.getBizId(),"odm:file:add");
            messageCenter.assertFileAccess(bo.getOssId());
            if ("message".equals(bo.getBizType())) throw new ServiceException("原始消息附件不可修改");
        }
        if (StringUtils.isBlank(bo.getBizType()) || bo.getBizId() == null || bo.getOssId() == null) {
            throw new ServiceException("附件参数不完整");
        }
        if (StringUtils.isBlank(bo.getFileNameSnapshot())) {
            try {
                List<OssDTO> ossList = ossService.selectByIds(String.valueOf(bo.getOssId()));
                if (ossList != null && !ossList.isEmpty() && ossList.get(0) != null) {
                    bo.setFileNameSnapshot(ossList.get(0).getOriginalName());
                }
            } catch (Exception ignored) {
            }
        }
        if (bo.getSortNum() == null) bo.setSortNum(0);
        return fileMapper.insert(MapstructUtils.convert(bo, OdmBizFile.class)) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        for (var row : fileMapper.selectByIds(ids)) {
            if (messageSource(row.getBizType())) {
                messageCenter.assertSourceAccess(row.getBizType(),row.getBizId(),"odm:file:remove");
                if ("message".equals(row.getBizType())) throw new ServiceException("原始消息附件不可删除");
            }
        }
        return fileMapper.deleteByIds(ids) > 0;
    }
}

