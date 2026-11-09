package org.dromara.metabiz.permission;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.lang.Dict;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.runtime.model.PublishedMeta;
import org.dromara.system.api.domain.RoleDTO;
import org.dromara.system.api.model.LoginUser;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 对象权限对接 Sa-Token；字段权限按 ext_json 的 viewRoles/editRoles 或 viewPerm/editPerm；
 * 记录范围 none/self/dept（完整规则引擎不做）。
 */
@Service
public class MetaPermissionService {

    public void checkObject(String apiCode, String action) {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        StpUtil.checkPermission("metabiz:" + apiCode + ":" + action);
    }

    public boolean canViewField(PublishedMeta meta, String fieldCode) {
        if (LoginHelper.isSuperAdmin()) return true;
        MetaFieldEntity f = meta.fieldByCode(fieldCode);
        if (f == null) return false;
        return checkFieldAccess(f, true);
    }

    public boolean canEditField(PublishedMeta meta, String fieldCode) {
        if (LoginHelper.isSuperAdmin()) return true;
        MetaFieldEntity f = meta.fieldByCode(fieldCode);
        if (f == null) return false;
        return checkFieldAccess(f, false);
    }

    @SuppressWarnings("unchecked")
    private boolean checkFieldAccess(MetaFieldEntity f, boolean view) {
        Dict ext = parseExt(f.getExtJson());
        if (ext == null || ext.isEmpty()) return true;
        String permKey = view ? "viewPerm" : "editPerm";
        String rolesKey = view ? "viewRoles" : "editRoles";
        Object permObj = ext.get(permKey);
        if (permObj != null && !String.valueOf(permObj).isBlank()) {
            return StpUtil.hasPermission(String.valueOf(permObj));
        }
        Object rolesObj = ext.get(rolesKey);
        if (rolesObj instanceof Collection<?> need) {
            if (need.isEmpty()) return true;
            for (Object r : need) {
                if ("*".equals(String.valueOf(r))) return true;
            }
            Set<String> mine = currentRoleKeys();
            for (Object r : need) {
                if (mine.contains(String.valueOf(r))) return true;
            }
            return false;
        }
        return true;
    }

    private Set<String> currentRoleKeys() {
        Set<String> keys = new HashSet<>();
        try {
            LoginUser user = LoginHelper.getLoginUser();
            if (user == null) return keys;
            if (user.getRolePermission() != null) keys.addAll(user.getRolePermission());
            if (user.getRoles() != null) {
                for (RoleDTO r : user.getRoles()) {
                    if (r.getRoleKey() != null) keys.add(r.getRoleKey());
                }
            }
        } catch (Exception ignored) {
        }
        return keys;
    }

    private Dict parseExt(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return JsonUtils.parseMap(raw);
        } catch (Exception e) {
            return null;
        }
    }

    public boolean canAccessRecord(PublishedMeta meta, Map<String, Object> row) {
        if (LoginHelper.isSuperAdmin()) return true;
        String scope = meta.getObject().getRecordScope();
        if (scope == null || scope.isBlank() || "none".equalsIgnoreCase(scope)) return true;
        if ("self".equalsIgnoreCase(scope)) {
            Object by = row.get("createBy");
            if (by == null) by = row.get("create_by");
            Long uid = LoginHelper.getUserId();
            return uid != null && String.valueOf(uid).equals(String.valueOf(by));
        }
        if ("dept".equalsIgnoreCase(scope)) {
            Object dept = row.get("createDept");
            if (dept == null) dept = row.get("create_dept");
            Long did = LoginHelper.getDeptId();
            return did != null && String.valueOf(did).equals(String.valueOf(dept));
        }
        return true;
    }

    /** 追加记录范围条件到 WHERE（仅白名单列 create_by / create_dept）。 */
    public void appendRecordScope(PublishedMeta meta, StringBuilder where, Map<String, Object> params) {
        if (LoginHelper.isSuperAdmin()) return;
        String scope = meta.getObject().getRecordScope();
        if (scope == null || scope.isBlank() || "none".equalsIgnoreCase(scope)) return;
        if ("self".equalsIgnoreCase(scope)) {
            where.append(" AND ").append("`create_by`").append(" = :_scope_uid");
            params.put("_scope_uid", Optional.ofNullable(LoginHelper.getUserId()).orElse(-1L));
        } else if ("dept".equalsIgnoreCase(scope)) {
            where.append(" AND ").append("`create_dept`").append(" = :_scope_dept");
            params.put("_scope_dept", Optional.ofNullable(LoginHelper.getDeptId()).orElse(-1L));
        }
    }

    /** 当前用户角色 ID，升序；供视图分配解析使用。 */
    public List<Long> currentRoleIdsSorted() {
        Set<Long> ids = new TreeSet<>();
        try {
            LoginUser user = LoginHelper.getLoginUser();
            if (user == null) return List.of();
            if (user.getRoles() != null) {
                for (RoleDTO r : user.getRoles()) {
                    if (r.getRoleId() != null) ids.add(r.getRoleId());
                }
            }
            if (user.getRoleId() != null) ids.add(user.getRoleId());
        } catch (Exception ignored) {
        }
        return new ArrayList<>(ids);
    }

}
