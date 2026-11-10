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

    @Override
    public List<OdmBizFileVo> listByBiz(String bizType, Long bizId) {
        return fileMapper.selectVoList(Wrappers.<OdmBizFile>lambdaQuery()
            .eq(OdmBizFile::getBizType, bizType)
            .eq(OdmBizFile::getBizId, bizId)
            .orderByAsc(OdmBizFile::getSortNum)
            .orderByDesc(OdmBizFile::getFileId));
    }

    @Override
    public Boolean insertByBo(OdmBizFileBo bo) {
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
        return fileMapper.deleteByIds(ids) > 0;
    }
}
