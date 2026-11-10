package org.dromara.odm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.odm.domain.OdmBizParty;
import org.dromara.odm.domain.bo.OdmBizPartyBo;
import org.dromara.odm.domain.vo.OdmBizPartyVo;
import org.dromara.odm.mapper.OdmBizPartyMapper;
import org.dromara.odm.service.IOdmBizPartyService;
import org.dromara.system.api.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class OdmBizPartyServiceImpl implements IOdmBizPartyService {
    private final OdmBizPartyMapper partyMapper;
    private final UserService userService;

    @Override
    public List<OdmBizPartyVo> listByBiz(String bizType, Long bizId) {
        List<OdmBizPartyVo> list = partyMapper.selectVoList(Wrappers.<OdmBizParty>lambdaQuery()
            .eq(OdmBizParty::getBizType, bizType)
            .eq(OdmBizParty::getBizId, bizId)
            .orderByAsc(OdmBizParty::getRoleType)
            .orderByAsc(OdmBizParty::getPartyId));
        fillUserNames(list);
        return list;
    }

    private void fillUserNames(List<OdmBizPartyVo> list) {
        if (list == null || list.isEmpty()) return;
        Set<Long> ids = new HashSet<>();
        for (OdmBizPartyVo v : list) {
            if (v.getUserId() != null) ids.add(v.getUserId());
        }
        if (ids.isEmpty()) return;
        List<org.dromara.system.api.domain.UserDTO> users = userService.selectListByIds(ids);
        if (users == null) return;
        Map<Long, String> names = new java.util.HashMap<>();
        for (org.dromara.system.api.domain.UserDTO u : users) {
            if (u != null && u.getUserId() != null) {
                String n = u.getNickName() != null ? u.getNickName() : u.getUserName();
                names.put(u.getUserId(), n);
            }
        }
        for (OdmBizPartyVo v : list) {
            v.setUserName(names.get(v.getUserId()));
        }
    }

    @Override
    public Boolean insertByBo(OdmBizPartyBo bo) {
        if (StringUtils.isBlank(bo.getBizType()) || bo.getBizId() == null || bo.getUserId() == null || StringUtils.isBlank(bo.getRoleType())) {
            throw new ServiceException("干系人参数不完整");
        }
        Long cnt = partyMapper.selectCount(Wrappers.<OdmBizParty>lambdaQuery()
            .eq(OdmBizParty::getBizType, bo.getBizType())
            .eq(OdmBizParty::getBizId, bo.getBizId())
            .eq(OdmBizParty::getRoleType, bo.getRoleType())
            .eq(OdmBizParty::getUserId, bo.getUserId()));
        if (cnt != null && cnt > 0) {
            throw new ServiceException("该干系人已存在");
        }
        return partyMapper.insert(MapstructUtils.convert(bo, OdmBizParty.class)) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return partyMapper.deleteByIds(ids) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean replaceCollaborators(String bizType, Long bizId, List<Long> userIds) {
        partyMapper.delete(Wrappers.<OdmBizParty>lambdaQuery()
            .eq(OdmBizParty::getBizType, bizType)
            .eq(OdmBizParty::getBizId, bizId)
            .eq(OdmBizParty::getRoleType, "collaborator"));
        if (userIds == null || userIds.isEmpty()) return true;
        for (Long uid : userIds) {
            if (uid == null) continue;
            OdmBizParty p = new OdmBizParty();
            p.setBizType(bizType);
            p.setBizId(bizId);
            p.setRoleType("collaborator");
            p.setUserId(uid);
            partyMapper.insert(p);
        }
        return true;
    }
}
