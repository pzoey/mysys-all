package org.dromara.odm.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 有效逾期天数计算（V1.2 §8.3–8.4）。
 * <p>扣减已结束暂停累计天 pauseDaysAccum；当前处于暂停时逾期冻结在 pauseAt 当日，避免暂停区间重复增长。
 * 项目暂停联动：调用方把项目级 pauseAt/accum 与任务级合并后再传入（取日历并集口径由 Service 负责），本工具不做双重扣减。
 */
public final class OdmOverdueUtils {

    private OdmOverdueUtils() {
    }

    /**
     * @param planEnd          计划结束日，空则返回 null
     * @param actualEnd        实际完成日（未完成传 null）
     * @param paused           当前是否暂停
     * @param pauseAt          进入暂停时刻
     * @param pauseDaysAccum   已结束暂停段累计整天数
     * @param terminal         已取消/已终止等不再计逾期
     */
    public static Integer calcOverdueDays(LocalDate planEnd, LocalDate actualEnd,
                                         boolean paused, LocalDateTime pauseAt,
                                         Integer pauseDaysAccum, boolean terminal) {
        if (terminal || planEnd == null) {
            return null;
        }
        int accum = pauseDaysAccum == null ? 0 : Math.max(0, pauseDaysAccum);
        if (actualEnd != null) {
            long raw = ChronoUnit.DAYS.between(planEnd, actualEnd);
            return (int) Math.max(0, raw - accum);
        }
        if (paused && pauseAt != null) {
            LocalDate freezeDay = pauseAt.toLocalDate();
            long raw = ChronoUnit.DAYS.between(planEnd, freezeDay);
            return (int) Math.max(0, raw - accum);
        }
        long raw = ChronoUnit.DAYS.between(planEnd, LocalDate.now());
        return (int) Math.max(0, raw - accum);
    }

    /** 恢复暂停时累加整天数：不足一日记 0，满一日及以上按日历日差。 */
    public static int accumulatePauseDays(LocalDateTime pauseAt, LocalDateTime resumeAt) {
        if (pauseAt == null || resumeAt == null) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(pauseAt.toLocalDate(), resumeAt.toLocalDate());
        return (int) Math.max(0, days);
    }

    /**
     * 合并项目与任务暂停对「有效逾期」的影响：若任一层级暂停则视为 paused；
     * accum 取两者之和（项目暂停段与任务自身暂停段分开记账，调用方保证不把同一段算两次）。
     */
    public static PauseView mergePause(boolean projectPaused, LocalDateTime projectPauseAt, Integer projectAccum,
                                       boolean taskPaused, LocalDateTime taskPauseAt, Integer taskAccum) {
        int accum = (projectAccum == null ? 0 : projectAccum) + (taskAccum == null ? 0 : taskAccum);
        boolean paused = projectPaused || taskPaused;
        LocalDateTime pauseAt = null;
        if (taskPaused && taskPauseAt != null) {
            pauseAt = taskPauseAt;
        } else if (projectPaused && projectPauseAt != null) {
            pauseAt = projectPauseAt;
        }
        return new PauseView(paused, pauseAt, accum);
    }

    public record PauseView(boolean paused, LocalDateTime pauseAt, int pauseDaysAccum) {
    }
}
