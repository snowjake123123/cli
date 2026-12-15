package com.huake.erp.co.service.report.engine;

import cn.hutool.core.text.CharSequenceUtil;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 工作报告中心-提醒计划计算器
 * <p>
 * 只做提醒节点命中的纯计算，不承担任何推送动作；推送由后续阶段按命中结果执行调度。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Component
public class RecordNotifier {

    /**
     * 提前 24 小时节点
     */
    private static final String NODE_24H = "24H";

    /**
     * 提前 2 小时节点
     */
    private static final String NODE_2H = "2H";

    /**
     * 提前 30 分钟节点
     */
    private static final String NODE_30M = "30M";

    /**
     * 截止时点节点
     */
    private static final String NODE_DEADLINE = "DEADLINE";

    /**
     * 逾期节点
     */
    private static final String NODE_OVERDUE = "OVERDUE";

    /**
     * 一小时的毫秒数
     */
    private static final long HOUR_MILLIS = 60L * 60L * 1000L;

    /**
     * 一分钟的毫秒数
     */
    private static final long MINUTE_MILLIS = 60L * 1000L;

    /**
     * 默认逾期提醒间隔（小时）
     */
    private static final int DEFAULT_OVERDUE_INTERVAL_HOURS = 24;

    /**
     * 计算当前时间命中的提醒节点
     * <p>
     * 截止前节点按阶段区间命中：从本节点触发时刻起，到下一个已配置节点触发时刻为止；
     * 无后续节点时到截止时点，保证任务晚启动或短暂中断后仍能补发当前阶段节点，
     * 同时同一时刻只命中一个截止前节点，不会一次补发多个历史节点；节点级幂等由调用方保证。
     *
     * @param deadline             提交截止时间
     * @param now                  当前时间
     * @param remindNodes          提醒节点配置（逗号分隔）
     * @param overdueIntervalHours 逾期间隔小时
     * @return 命中的节点名列表
     */
    public List<String> hitNodes(Date deadline, Date now, String remindNodes, int overdueIntervalHours) {
        if (deadline == null || now == null || CharSequenceUtil.isBlank(remindNodes)) {
            return Collections.emptyList();
        }
        Set<String> configured = splitNodes(remindNodes);
        long deadlineMillis = deadline.getTime();
        long nowMillis = now.getTime();
        long overdueIntervalMillis = (overdueIntervalHours > 0 ? overdueIntervalHours : DEFAULT_OVERDUE_INTERVAL_HOURS) * HOUR_MILLIS;
        long trigger24 = deadlineMillis - 24 * HOUR_MILLIS;
        long trigger2 = deadlineMillis - 2 * HOUR_MILLIS;
        long trigger30 = deadlineMillis - 30 * MINUTE_MILLIS;
        long deadlineUpper = deadlineMillis + overdueIntervalMillis;
        // 阶段上界取下一个已配置节点的触发时刻，没有后续节点时到截止时点（配置逾期时再多留一个逾期间隔）
        long upper24 = configured.contains(NODE_2H) ? trigger2
                : configured.contains(NODE_30M) ? trigger30
                : configured.contains(NODE_DEADLINE) ? deadlineMillis : deadlineUpper;
        long upper2 = configured.contains(NODE_30M) ? trigger30
                : configured.contains(NODE_DEADLINE) ? deadlineMillis : deadlineUpper;
        long upper30 = configured.contains(NODE_DEADLINE) ? deadlineMillis : deadlineUpper;
        List<String> hit = new ArrayList<>();
        if (configured.contains(NODE_24H) && inStage(nowMillis, trigger24, upper24)) {
            hit.add(NODE_24H);
        }
        if (configured.contains(NODE_2H) && inStage(nowMillis, trigger2, upper2)) {
            hit.add(NODE_2H);
        }
        if (configured.contains(NODE_30M) && inStage(nowMillis, trigger30, upper30)) {
            hit.add(NODE_30M);
        }
        if (configured.contains(NODE_DEADLINE) && inStage(nowMillis, deadlineMillis, deadlineUpper)) {
            hit.add(NODE_DEADLINE);
        }
        if (configured.contains(NODE_OVERDUE) && nowMillis >= deadlineMillis + overdueIntervalMillis) {
            hit.add(NODE_OVERDUE);
        }
        return hit;
    }

    /**
     * 判断当前时间是否落在节点阶段区间内
     *
     * @param nowMillis  当前毫秒数
     * @param trigger    节点触发毫秒数
     * @param upperBound 阶段上界（不含）
     * @return true-处于区间内
     */
    private boolean inStage(long nowMillis, long trigger, long upperBound) {
        return nowMillis >= trigger && nowMillis < upperBound;
    }

    /**
     * 拆分提醒节点配置并去重（保持顺序）
     *
     * @param remindNodes 提醒节点配置
     * @return 节点名集合
     */
    private Set<String> splitNodes(String remindNodes) {
        Set<String> nodes = new LinkedHashSet<>();
        Arrays.stream(remindNodes.split(","))
                .map(CharSequenceUtil::trim)
                .filter(CharSequenceUtil::isNotBlank)
                .forEach(nodes::add);
        return nodes;
    }
}
