package org.dromara.odm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.enums.PushSourceEnum;
import org.dromara.common.core.enums.PushTypeEnum;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.odm.domain.OdmNotifyLog;
import org.dromara.odm.domain.OdmProject;
import org.dromara.odm.domain.OdmTask;
import org.dromara.odm.domain.OdmTaskFollow;
import org.dromara.odm.mapper.OdmNotifyLogMapper;
import org.dromara.odm.mapper.OdmProjectMapper;
import org.dromara.odm.mapper.OdmTaskFollowMapper;
import org.dromara.odm.mapper.OdmTaskMapper;
import org.dromara.odm.service.IOdmNotifyService;
import org.dromara.odm.util.OdmOverdueUtils;
import org.dromara.system.api.MessageService;
import org.dromara.system.api.domain.PushPayloadDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@RequiredArgsConstructor
@Service
public class OdmNotifyServiceImpl implements IOdmNotifyService {
    private final MessageService messageService;
    private final OdmNotifyLogMapper notifyLogMapper;
    private final OdmTaskMapper taskMapper;
    private final OdmTaskFollowMapper followMapper;
    private final OdmProjectMapper projectMapper;
    private final Environment environment;

    @Value("${odm.notify.public-base-url:}")
    private String publicBaseUrl;

    @Override
    public void notifyUsers(String eventCode, String bizType, Long bizId, List<Long> userIds,
                            String title, String content, String path) {
        if (userIds == null || userIds.isEmpty()) return;
        for (Long userId : userIds) {
            if (userId == null) continue;
            String dedupe = eventCode + ":" + bizType + ":" + bizId + ":" + userId + ":" + LocalDate.now();
            Long exists = notifyLogMapper.selectCount(Wrappers.<OdmNotifyLog>lambdaQuery()
                .eq(OdmNotifyLog::getDedupeKey, dedupe)
                .eq(OdmNotifyLog::getSendStatus, "1"));
            if (exists != null && exists > 0) continue;

            // 站内
            try {
                PushPayloadDTO payload = PushPayloadDTO.of(PushTypeEnum.MESSAGE, PushSourceEnum.BACKEND, content,
                    Map.of("title", title, "bizType", bizType, "bizId", bizId), path);
                messageService.publishMessage(List.of(userId), payload);
                saveLog(dedupe, "site", eventCode, bizType, bizId, userId, "1", null, null, title + "|" + path);
            } catch (Exception e) {
                log.warn("ODM站内消息失败 userId={} err={}", userId, e.getMessage());
                saveLog(dedupe + ":site-fail", "site", eventCode, bizType, bizId, userId, "0", e.getMessage(), null, null);
            }

            // 钉钉骨架
            trySendDingTalk(dedupe, eventCode, bizType, bizId, userId, title, content, path);
        }
    }

    private void trySendDingTalk(String dedupe, String eventCode, String bizType, Long bizId, Long userId,
                                 String title, String content, String path) {
        String agentId = environment.getProperty("dingtalk.agent-id",
            environment.getProperty("justauth.type.dingtalk.agent-id", ""));
        String appKey = environment.getProperty("dingtalk.app-key",
            environment.getProperty("justauth.type.dingtalk.client-id", ""));
        String appSecret = environment.getProperty("dingtalk.app-secret",
            environment.getProperty("justauth.type.dingtalk.client-secret", ""));
        if (StringUtils.isBlank(agentId) || StringUtils.isBlank(appKey) || StringUtils.isBlank(appSecret)) {
            log.info("ODM钉钉跳过：agent-id/app-key 未配 event={} user={}", eventCode, userId);
            saveLog(dedupe + ":ding-skip", "dingtalk", eventCode, bizType, bizId, userId, "2", "未配置钉钉工作通知凭证", null, null);
            return;
        }
        String text = title + "\n" + content;
        // 公网域名未配：只发文本，不带跳转
        boolean withLink = StringUtils.isNotBlank(publicBaseUrl) && StringUtils.isNotBlank(path);
        Map<String, Object> payload = new HashMap<>();
        payload.put("agent_id", agentId);
        payload.put("userid_list", String.valueOf(userId)); // 实际应映射钉钉 userid；骨架先记系统 userId
        payload.put("to_all_user", false);
        Map<String, Object> msg = new HashMap<>();
        msg.put("msgtype", "text");
        msg.put("text", Map.of("content", withLink ? (text + "\n" + publicBaseUrl + path) : text));
        payload.put("msg", msg);
        try {
            // 骨架：取 token 并调用 asyncsend_v2；失败记日志不抛
            RestClient client = RestClient.create();
            String tokenUrl = "https://oapi.dingtalk.com/gettoken?appkey=" + appKey + "&appsecret=" + appSecret;
            Map<?, ?> tokenResp = client.get().uri(tokenUrl).retrieve().body(Map.class);
            String token = tokenResp == null ? null : String.valueOf(tokenResp.get("access_token"));
            if (StringUtils.isBlank(token) || "null".equals(token)) {
                saveLog(dedupe + ":ding-token", "dingtalk", eventCode, bizType, bizId, userId, "0", "无 access_token", null, String.valueOf(payload));
                return;
            }
            Map<?, ?> resp = client.post()
                .uri("https://oapi.dingtalk.com/topapi/message/corpconversation/asyncsend_v2?access_token=" + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(Map.class);
            Object errcode = resp == null ? null : resp.get("errcode");
            boolean ok = errcode != null && "0".equals(String.valueOf(errcode));
            saveLog(dedupe, "dingtalk", eventCode, bizType, bizId, userId, ok ? "1" : "0",
                ok ? null : String.valueOf(resp), ok ? String.valueOf(resp.get("task_id")) : null, String.valueOf(payload));
        } catch (Exception e) {
            log.warn("ODM钉钉发送失败 user={} err={}", userId, e.getMessage());
            saveLog(dedupe + ":ding-ex", "dingtalk", eventCode, bizType, bizId, userId, "0", e.getMessage(), null, String.valueOf(payload));
        }
    }

    private void saveLog(String dedupe, String channel, String event, String bizType, Long bizId, Long userId,
                         String status, String err, String dingTaskId, String req) {
        OdmNotifyLog logRow = new OdmNotifyLog();
        logRow.setDedupeKey(dedupe);
        logRow.setChannel(channel);
        logRow.setEventCode(event);
        logRow.setBizType(bizType);
        logRow.setBizId(bizId);
        logRow.setUserId(userId);
        logRow.setSendStatus(status);
        logRow.setRetryCount(0);
        logRow.setLastError(err);
        logRow.setDingtalkTaskId(dingTaskId);
        logRow.setRequestPayload(req);
        try {
            notifyLogMapper.insert(logRow);
        } catch (Exception e) {
            // 唯一键冲突视为已发
            log.debug("notify log skip: {}", e.getMessage());
        }
    }

    @Override
    public int sendOverdueDingTalkDaily() {
        int sent = 0;
        List<OdmTask> tasks = taskMapper.selectList(Wrappers.<OdmTask>lambdaQuery()
            .notIn(OdmTask::getManageStatus, "3", "4", "5")
            .eq(OdmTask::getStatus, "0"));
        Map<Long, OdmProject> projectCache = new HashMap<>();
        Set<String> notified = new HashSet<>();
        for (OdmTask t : tasks) {
            OdmProject p = projectCache.computeIfAbsent(t.getProjectId(), id -> id == null ? null : projectMapper.selectById(id));
            if (p != null && ("3".equals(p.getManageStatus()) || "5".equals(p.getManageStatus()))) continue;
            boolean projectPaused = p != null && "3".equals(p.getManageStatus());
            boolean taskPaused = "3".equals(t.getManageStatus());
            var pv = OdmOverdueUtils.mergePause(projectPaused, p == null ? null : p.getPauseAt(), p == null ? null : p.getPauseDaysAccum(),
                taskPaused, t.getPauseAt(), t.getPauseDaysAccum());
            if (pv.paused()) continue;
            Integer od = OdmOverdueUtils.calcOverdueDays(t.getPlanEndDate(), t.getActualEndDate(), false, null, pv.pauseDaysAccum(), false);
            if (od == null || od <= 0) continue;
            Long uid = t.getOwnerUserId();
            if (uid == null) continue;
            String key = "overdue:task:" + t.getTaskId() + ":" + uid + ":" + LocalDate.now();
            if (!notified.add(key)) continue;
            notifyUsers("overdue_daily", "task", t.getTaskId(), List.of(uid),
                "ODM线索任务逾期", "任务「" + t.getTaskName() + "」已逾期 " + od + " 天",
                "/odm/task-detail/" + t.getTaskId());
            sent++;
        }
        List<OdmTaskFollow> follows = followMapper.selectList(Wrappers.<OdmTaskFollow>lambdaQuery()
            .notIn(OdmTaskFollow::getExecStatus, "5", "6")
            .eq(OdmTaskFollow::getStatus, "0"));
        for (OdmTaskFollow f : follows) {
            OdmTask t = taskMapper.selectById(f.getTaskId());
            if (t == null) continue;
            OdmProject p = projectCache.computeIfAbsent(t.getProjectId(), id -> id == null ? null : projectMapper.selectById(id));
            if (p != null && ("3".equals(p.getManageStatus()) || "5".equals(p.getManageStatus()))) continue;
            if ("3".equals(t.getManageStatus()) || "5".equals(t.getManageStatus()) || "4".equals(t.getManageStatus())) continue;
            boolean projectPaused = p != null && "3".equals(p.getManageStatus());
            boolean taskPaused = "3".equals(t.getManageStatus());
            var pv = OdmOverdueUtils.mergePause(projectPaused, p == null ? null : p.getPauseAt(), p == null ? null : p.getPauseDaysAccum(),
                taskPaused, t.getPauseAt(), t.getPauseDaysAccum());
            if (pv.paused()) continue;
            Integer od = OdmOverdueUtils.calcOverdueDays(f.getPlanCompleteDate(), f.getCompleteDate(), false, null, pv.pauseDaysAccum(), false);
            if (od == null || od <= 0) continue;
            Long uid = f.getMainUserId() != null ? f.getMainUserId() : f.getOwnerUserId();
            if (uid == null) continue;
            String key = "overdue:follow:" + f.getFollowId() + ":" + uid + ":" + LocalDate.now();
            if (!notified.add(key)) continue;
            notifyUsers("overdue_daily", "follow", f.getFollowId(), List.of(uid),
                "ODM跟进逾期", "跟进「" + f.getFollowTitle() + "」已逾期 " + od + " 天",
                "/odm/follow-detail/" + f.getFollowId());
            sent++;
        }
        return sent;
    }
}
