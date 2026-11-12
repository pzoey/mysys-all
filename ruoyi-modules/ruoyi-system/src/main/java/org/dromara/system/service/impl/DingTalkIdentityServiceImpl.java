package org.dromara.system.service.impl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.system.api.DingTalkIdentityService;
import org.dromara.system.api.model.LoginUser;
import org.dromara.system.api.domain.RoleDTO;
import org.dromara.system.domain.SysSocial;
import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysSocialMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.dingtalk.support.DingTalkSocials;
import org.dromara.system.service.ISysRoleService;
import org.dromara.system.service.ISysPermissionService;
/** 复用 DingTalkOrgSyncServiceImpl 的 userid/accessCode 绑定口径。 */
@Service @RequiredArgsConstructor
public class DingTalkIdentityServiceImpl implements DingTalkIdentityService {
    private final SysSocialMapper socialMapper;
    private final SysUserMapper userMapper;
    private final ISysRoleService roleService;
    private final ISysPermissionService permissionService;
    public LoginUser resolve(String dingUserId) {
        if (dingUserId == null || dingUserId.isBlank() || dingUserId.length() > 100)
            throw new ServiceException("钉钉员工ID不能为空或超长");
        var bindings = socialMapper.selectList(Wrappers.<SysSocial>lambdaQuery()
            .in(SysSocial::getSource, DingTalkSocials.SOURCES)
            .and(q -> q.eq(SysSocial::getAccessCode, dingUserId)
                .or().eq(SysSocial::getAuthId, DingTalkSocials.authId(dingUserId))));
        var ids = bindings.stream().map(SysSocial::getUserId).distinct().toList();
        if (ids.size() != 1) throw new ServiceException("钉钉员工未绑定或绑定冲突，请先同步通讯录");
        return resolveSystemUser(ids.getFirst());
    }
    public LoginUser resolveSystemUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || !"0".equals(user.getStatus())) throw new ServiceException("系统用户不存在或已停用");
        LoginUser login = new LoginUser();
        login.setUserId(user.getUserId()); login.setDeptId(user.getDeptId());
        login.setUsername(user.getUserName()); login.setNickname(user.getNickName()); login.setUserType(user.getUserType());
        login.setMenuPermission(permissionService.getMenuPermission(user.getUserId()));
        login.setRolePermission(permissionService.getRolePermission(user.getUserId()));
        var roles = roleService.selectRolesByUserId(user.getUserId()).stream()
            .map(role -> cn.hutool.core.bean.BeanUtil.copyProperties(role, RoleDTO.class)).toList();
        login.setRoles(roles); login.setDataScopeRoleMap(permissionService.getDataScopeRoleMap(roles));
        return login;
    }
}
