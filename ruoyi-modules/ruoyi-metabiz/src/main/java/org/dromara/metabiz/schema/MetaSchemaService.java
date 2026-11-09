package org.dromara.metabiz.schema;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.utils.IdGeneratorUtil;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.metabiz.meta.domain.MetaFieldEntity;
import org.dromara.metabiz.meta.domain.MetaObjectEntity;
import org.dromara.metabiz.meta.domain.MetaSchemaPlanEntity;
import org.dromara.metabiz.meta.mapper.MetaFieldMapper;
import org.dromara.metabiz.meta.mapper.MetaSchemaPlanMapper;
import org.dromara.metabiz.meta.service.MetaDefinitionService;
import org.dromara.metabiz.runtime.sql.SqlIdentifiers;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Schema Manager：比对物理表 → 生成 DDL 计划 → 人工确认 → 执行 → 记历史。
 * 禁止静默改表；执行仅允许白名单 DDL（CREATE TABLE / ALTER TABLE ADD|MODIFY COLUMN）。
 */
@Service
@RequiredArgsConstructor
public class MetaSchemaService {

    private final JdbcTemplate jdbcTemplate;
    private final MetaSchemaPlanMapper planMapper;
    private final MetaFieldMapper fieldMapper;
    private final MetaDefinitionService definitionService;

    @Data
    public static class ColumnDiff {
        private String changeType; // ADD / MODIFY / MISSING_IN_META / CREATE_TABLE
        private String columnName;
        private String metaType;
        private String physicalType;
        private String ddlFragment;
        private String note;
    }

    @Data
    public static class SchemaPlanPreview {
        private String apiCode;
        private Long versionId;
        private String tableName;
        private boolean tableExists;
        private List<ColumnDiff> diffs = new ArrayList<>();
        private String ddlText;
        private Long planId;
    }

    public List<MetaSchemaPlanEntity> listPlans(String apiCode) {
        return planMapper.selectList(Wrappers.<MetaSchemaPlanEntity>lambdaQuery()
            .eq(apiCode != null && !apiCode.isBlank(), MetaSchemaPlanEntity::getApiCode, apiCode)
            .orderByDesc(MetaSchemaPlanEntity::getCreateTime));
    }

    public MetaSchemaPlanEntity getPlan(Long planId) {
        MetaSchemaPlanEntity p = planMapper.selectById(planId);
        if (p == null) throw new ServiceException("计划不存在");
        return p;
    }

    /** 比对草稿（优先）或已发布版本与物理表，生成 draft 计划并落库。 */
    @Transactional(rollbackFor = Exception.class)
    public SchemaPlanPreview createPlan(String apiCode) {
        MetaObjectEntity obj = definitionService.requireObject(apiCode);
        Long versionId = obj.getDraftVersionId() != null ? obj.getDraftVersionId() : obj.getPublishedVersionId();
        if (versionId == null) throw new ServiceException("无可用版本可比对");
        List<MetaFieldEntity> fields = fieldMapper.selectList(Wrappers.<MetaFieldEntity>lambdaQuery()
            .eq(MetaFieldEntity::getVersionId, versionId)
            .orderByAsc(MetaFieldEntity::getOrderNum));

        String table = SqlIdentifiers.requireIdent(obj.getTableName(), "table");
        boolean exists = tableExists(table);
        Map<String, String> physical = exists ? loadPhysicalColumns(table) : Map.of();

        List<ColumnDiff> diffs = new ArrayList<>();
        List<String> ddlLines = new ArrayList<>();

        if (!exists) {
            ColumnDiff d = new ColumnDiff();
            d.setChangeType("CREATE_TABLE");
            d.setColumnName(table);
            d.setNote("物理表不存在，将生成 CREATE TABLE");
            diffs.add(d);
            ddlLines.add(buildCreateTable(obj, fields));
        } else {
            for (MetaFieldEntity f : fields) {
                if ("1".equals(f.getVirtualFlag())) continue;
                if (f.getColumnName() == null || f.getColumnName().isBlank()) continue;
                String col = SqlIdentifiers.requireIdent(f.getColumnName(), "column");
                String want = mapMysqlType(f);
                if (!physical.containsKey(col)) {
                    ColumnDiff d = new ColumnDiff();
                    d.setChangeType("ADD");
                    d.setColumnName(col);
                    d.setMetaType(want);
                    d.setDdlFragment("ADD COLUMN " + SqlIdentifiers.quote(col) + " " + want);
                    d.setNote(f.getFieldLabel());
                    diffs.add(d);
                    ddlLines.add("ALTER TABLE " + SqlIdentifiers.quote(table) + " " + d.getDdlFragment() + ";");
                } else {
                    String phys = physical.get(col);
                    if (!typeCompatible(want, phys)) {
                        ColumnDiff d = new ColumnDiff();
                        d.setChangeType("MODIFY");
                        d.setColumnName(col);
                        d.setMetaType(want);
                        d.setPhysicalType(phys);
                        d.setDdlFragment("MODIFY COLUMN " + SqlIdentifiers.quote(col) + " " + want);
                        d.setNote("物理类型 " + phys + " → " + want);
                        diffs.add(d);
                        ddlLines.add("ALTER TABLE " + SqlIdentifiers.quote(table) + " " + d.getDdlFragment() + ";");
                    }
                }
            }
            Set<String> metaCols = fields.stream()
                .filter(f -> !"1".equals(f.getVirtualFlag()) && f.getColumnName() != null && !f.getColumnName().isBlank())
                .map(f -> f.getColumnName().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
            for (String physCol : physical.keySet()) {
                if (!metaCols.contains(physCol.toLowerCase(Locale.ROOT))) {
                    ColumnDiff d = new ColumnDiff();
                    d.setChangeType("MISSING_IN_META");
                    d.setColumnName(physCol);
                    d.setPhysicalType(physical.get(physCol));
                    d.setNote("物理列存在但 meta 未声明（不会自动 DROP）");
                    diffs.add(d);
                }
            }
        }

        SchemaPlanPreview preview = new SchemaPlanPreview();
        preview.setApiCode(apiCode);
        preview.setVersionId(versionId);
        preview.setTableName(table);
        preview.setTableExists(exists);
        preview.setDiffs(diffs);
        preview.setDdlText(String.join("\n", ddlLines));

        MetaSchemaPlanEntity plan = new MetaSchemaPlanEntity();
        plan.setPlanId(IdGeneratorUtil.nextLongId());
        plan.setApiCode(apiCode);
        plan.setVersionId(versionId);
        plan.setPlanStatus("draft");
        plan.setPlanJson(JsonUtils.toJsonString(diffs));
        plan.setDdlText(preview.getDdlText());
        plan.setRemark(diffs.isEmpty() ? "无差异" : ("差异 " + diffs.size() + " 项"));
        plan.setDelFlag("0");
        planMapper.insert(plan);
        preview.setPlanId(plan.getPlanId());
        return preview;
    }

    @Transactional(rollbackFor = Exception.class)
    public MetaSchemaPlanEntity confirm(Long planId) {
        MetaSchemaPlanEntity plan = getPlan(planId);
        if (!"draft".equals(plan.getPlanStatus())) {
            throw new ServiceException("仅 draft 计划可确认，当前: " + plan.getPlanStatus());
        }
        if (plan.getDdlText() == null || plan.getDdlText().isBlank()) {
            throw new ServiceException("计划无 DDL，无需确认执行");
        }
        plan.setPlanStatus("confirmed");
        plan.setConfirmBy(LoginHelper.getUserId());
        plan.setConfirmTime(LocalDateTime.now());
        planMapper.updateById(plan);
        return plan;
    }

    @Transactional(rollbackFor = Exception.class)
    public MetaSchemaPlanEntity cancel(Long planId) {
        MetaSchemaPlanEntity plan = getPlan(planId);
        if ("executed".equals(plan.getPlanStatus())) {
            throw new ServiceException("已执行计划不可取消");
        }
        plan.setPlanStatus("cancelled");
        planMapper.updateById(plan);
        return plan;
    }

    /**
     * 仅 confirmed 可执行；逐条白名单校验后执行；禁止静默。
     */
    @Transactional(rollbackFor = Exception.class)
    public MetaSchemaPlanEntity execute(Long planId) {
        MetaSchemaPlanEntity plan = getPlan(planId);
        if (!"confirmed".equals(plan.getPlanStatus())) {
            throw new ServiceException("必须先人工确认计划（confirmed），当前: " + plan.getPlanStatus());
        }
        String ddl = plan.getDdlText();
        if (ddl == null || ddl.isBlank()) {
            throw new ServiceException("无 DDL 可执行");
        }
        StringBuilder log = new StringBuilder();
        for (String stmt : splitStatements(ddl)) {
            String s = stmt.trim();
            if (s.isEmpty()) continue;
            assertSafeDdl(s);
            try {
                jdbcTemplate.execute(s);
                log.append("OK: ").append(s).append('\n');
            } catch (Exception e) {
                log.append("FAIL: ").append(s).append(" -> ").append(e.getMessage()).append('\n');
                plan.setExecuteLog(log.toString());
                plan.setExecuteBy(LoginHelper.getUserId());
                plan.setExecuteTime(LocalDateTime.now());
                planMapper.updateById(plan);
                throw new ServiceException("DDL 执行失败: " + e.getMessage());
            }
        }
        plan.setPlanStatus("executed");
        plan.setExecuteBy(LoginHelper.getUserId());
        plan.setExecuteTime(LocalDateTime.now());
        plan.setExecuteLog(log.toString());
        planMapper.updateById(plan);
        return plan;
    }

    /** 保留旧入口：一律拒绝静默执行裸 DDL。 */
    public void executeDdl(String ddl) {
        throw new ServiceException("禁止静默执行 DDL，请走 Schema 计划：比对→确认→执行");
    }

    private boolean tableExists(String table) {
        Integer n = jdbcTemplate.queryForObject(
            "SELECT COUNT(1) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
            Integer.class, table);
        return n != null && n > 0;
    }

    private Map<String, String> loadPhysicalColumns(String table) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "SELECT column_name, column_type FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ?",
            table);
        Map<String, String> map = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            map.put(String.valueOf(r.get("column_name")), String.valueOf(r.get("column_type")));
        }
        return map;
    }

    private String buildCreateTable(MetaObjectEntity obj, List<MetaFieldEntity> fields) {
        String table = SqlIdentifiers.quote(obj.getTableName());
        String pk = SqlIdentifiers.requireIdent(obj.getPkColumn(), "pk");
        List<String> cols = new ArrayList<>();
        boolean hasPk = false;
        for (MetaFieldEntity f : fields) {
            if ("1".equals(f.getVirtualFlag())) continue;
            if (f.getColumnName() == null || f.getColumnName().isBlank()) continue;
            String col = SqlIdentifiers.requireIdent(f.getColumnName(), "column");
            String type = mapMysqlType(f);
            String line = SqlIdentifiers.quote(col) + " " + type;
            if (col.equalsIgnoreCase(pk)) {
                line += " NOT NULL";
                hasPk = true;
            }
            cols.add(line);
        }
        if (!hasPk) {
            cols.add(0, SqlIdentifiers.quote(pk) + " bigint NOT NULL");
        }
        // 审计列兜底（若 meta 未声明）
        Set<String> names = fields.stream().map(MetaFieldEntity::getColumnName)
            .filter(Objects::nonNull).map(s -> s.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        if (!names.contains("del_flag")) cols.add("`del_flag` char(1) DEFAULT '0'");
        if (!names.contains("create_time")) cols.add("`create_time` datetime DEFAULT NULL");
        if (!names.contains("update_time")) cols.add("`update_time` datetime DEFAULT NULL");
        cols.add("PRIMARY KEY (" + SqlIdentifiers.quote(pk) + ")");
        return "CREATE TABLE " + table + " (\n  " + String.join(",\n  ", cols) + "\n) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
    }


    /**
     * 为业务表补齐 wf_status / wf_flow_code / wf_instance_id 的 DDL 计划（不执行）。
     * 若三列已齐则返回 null；若已有未执行同类计划则复用。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> ensureWorkflowColumnsPlan(String apiCode) {
        MetaObjectEntity obj = definitionService.requireObject(apiCode);
        String table = SqlIdentifiers.requireIdent(obj.getTableName(), "table");
        if (!tableExists(table)) {
            throw new ServiceException("物理表不存在: " + table);
        }
        Map<String, String> physical = loadPhysicalColumns(table);
        List<ColumnDiff> diffs = new ArrayList<>();
        List<String> ddlLines = new ArrayList<>();
        record Col(String name, String type, String note) {}
        List<Col> need = List.of(
            new Col("wf_status", "varchar(32) DEFAULT 'draft'", "审批状态"),
            new Col("wf_flow_code", "varchar(64) DEFAULT NULL", "当前流程编码"),
            new Col("wf_instance_id", "bigint DEFAULT NULL", "当前流程实例ID")
        );
        for (Col c : need) {
            if (!physical.containsKey(c.name())) {
                ColumnDiff d = new ColumnDiff();
                d.setChangeType("ADD");
                d.setColumnName(c.name());
                d.setMetaType(c.type());
                d.setDdlFragment("ADD COLUMN " + SqlIdentifiers.quote(c.name()) + " " + c.type());
                d.setNote(c.note());
                diffs.add(d);
                ddlLines.add("ALTER TABLE " + SqlIdentifiers.quote(table) + " " + d.getDdlFragment() + ";");
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("apiCode", apiCode);
        result.put("tableName", table);
        result.put("missingCount", diffs.size());
        if (diffs.isEmpty()) {
            result.put("planId", null);
            result.put("message", "wf_* 三列已齐，无需计划");
            return result;
        }
        // 复用未执行的同类 draft/confirmed 计划
        List<MetaSchemaPlanEntity> existing = planMapper.selectList(Wrappers.<MetaSchemaPlanEntity>lambdaQuery()
            .eq(MetaSchemaPlanEntity::getApiCode, apiCode)
            .in(MetaSchemaPlanEntity::getPlanStatus, List.of("draft", "confirmed"))
            .orderByDesc(MetaSchemaPlanEntity::getCreateTime));
        for (MetaSchemaPlanEntity ep : existing) {
            if (ep.getDdlText() != null && ep.getDdlText().contains("wf_status")) {
                result.put("planId", ep.getPlanId());
                result.put("planStatus", ep.getPlanStatus());
                result.put("ddlText", ep.getDdlText());
                result.put("message", "复用已有 wf_* 计划");
                return result;
            }
        }
        MetaSchemaPlanEntity plan = new MetaSchemaPlanEntity();
        plan.setPlanId(IdGeneratorUtil.nextLongId());
        plan.setApiCode(apiCode);
        plan.setVersionId(obj.getPublishedVersionId() != null ? obj.getPublishedVersionId() : obj.getDraftVersionId());
        plan.setPlanStatus("draft");
        plan.setPlanJson(JsonUtils.toJsonString(diffs));
        plan.setDdlText(String.join("\n", ddlLines));
        plan.setRemark("W1 工作流 wf_* 列（人工确认后执行）");
        plan.setDelFlag("0");
        planMapper.insert(plan);
        result.put("planId", plan.getPlanId());
        result.put("planStatus", plan.getPlanStatus());
        result.put("ddlText", plan.getDdlText());
        result.put("message", "已生成 wf_* DDL 计划，请人工确认后执行");
        return result;
    }

    private String mapMysqlType(MetaFieldEntity f) {
        String dt = f.getDataType() == null ? "string" : f.getDataType().toLowerCase(Locale.ROOT);
        return switch (dt) {
            case "long", "bigint", "int64" -> "bigint";
            case "int", "integer" -> "int";
            case "decimal", "number", "money" -> "decimal(18,4)";
            case "bool", "boolean" -> "char(1)";
            case "date" -> "date";
            case "datetime", "timestamp" -> "datetime";
            case "text", "clob" -> "text";
            case "json" -> "json";
            default -> "varchar(255)";
        };
    }

    private boolean typeCompatible(String want, String physical) {
        if (want == null || physical == null) return false;
        String w = want.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        String p = physical.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        if (w.equals(p)) return true;
        // varchar(255) vs varchar(255) already equal; treat varchar(*) loosely if both varchar
        if (w.startsWith("varchar") && p.startsWith("varchar")) return true;
        if (w.equals("text") && (p.equals("text") || p.equals("mediumtext") || p.equals("longtext"))) return true;
        if (w.equals("bigint") && p.startsWith("bigint")) return true;
        if (w.equals("int") && (p.startsWith("int") || p.startsWith("integer"))) return true;
        if (w.startsWith("decimal") && p.startsWith("decimal")) return true;
        if (w.equals("datetime") && p.startsWith("datetime")) return true;
        if (w.equals("date") && p.equals("date")) return true;
        if (w.equals("json") && p.equals("json")) return true;
        if (w.equals("char(1)") && p.startsWith("char(")) return true;
        return false;
    }

    private List<String> splitStatements(String ddl) {
        // 简单按分号拆；本服务生成的 DDL 不含存储过程
        String[] parts = ddl.split(";");
        List<String> out = new ArrayList<>();
        for (String p : parts) {
            String t = p.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    private void assertSafeDdl(String stmt) {
        String s = stmt.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        boolean ok = s.startsWith("CREATE TABLE ")
            || s.startsWith("ALTER TABLE ") && (s.contains(" ADD COLUMN ") || s.contains(" MODIFY COLUMN ") || s.contains(" ADD ") || s.contains(" MODIFY "));
        if (!ok) {
            throw new ServiceException("DDL 不在白名单（仅 CREATE TABLE / ALTER ADD|MODIFY COLUMN）: " + stmt);
        }
        if (s.contains(" DROP ") || s.contains("TRUNCATE") || s.contains("DELETE ") || s.contains("UPDATE ") || s.contains("INSERT ")) {
            throw new ServiceException("DDL 含危险关键字，已拒绝: " + stmt);
        }
    }
}
