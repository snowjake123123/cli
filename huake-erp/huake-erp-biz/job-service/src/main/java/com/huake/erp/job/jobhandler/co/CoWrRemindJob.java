package com.huake.erp.job.jobhandler.co;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.co.dao.report.CoWrRecordMapper;
import com.huake.erp.co.dao.report.CoWrRuleMapper;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.enums.report.RecordStatusEnum;
import com.huake.erp.co.enums.report.ReportTypeEnum;
import com.huake.erp.co.service.report.engine.PeriodCalc;
import com.huake.erp.co.service.report.engine.RecordNotifier;
import com.huake.erp.co.service.report.engine.RuleMatchEngine;
import com.huake.erp.co.vo.resp.report.CoWrPeriodRangeVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 工作报告中心-提交提醒定时任务（每 5 分钟）
 * <p>
 * 按启用规则的适用范围解析命中人员，对当前周期未提交（无记录/草稿/退回修改）的汇报人，
 * 依据规则勾选的提醒节点（24H/2H/30M/DEADLINE/OVERDUE）推送截止前/逾期提醒；
 * 汇报人在同一报告类型下命中多条规则时只按实际遵循的一条提醒（与报告命中规则同口径），避免范围重叠重复推送；
 * 节点级幂等（规则 + 人员 + 节点 + 周期），逾期按规则间隔小时与最大次数推送，推送失败仅记录不回滚。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Component
public class CoWrRemindJob {

    /**
     * 逾期节点名
     */
    private static final String NODE_OVERDUE = "OVERDUE";

    /**
     * 默认逾期提醒间隔（小时）
     */
    private static final int DEFAULT_OVERDUE_INTERVAL_HOURS = 24;

    /**
     * 默认逾期提醒最大次数
     */
    private static final int DEFAULT_OVERDUE_MAX_TIMES = 3;

    /**
     * 幂等键前缀
     */
    private static final String REMIND_KEY_PREFIX = "wr:remind:rule:";

    /**
     * 幂等键过期秒数（覆盖月报/季报周期）
     */
    private static final long REMIND_KEY_EXPIRE_SECONDS = 604800L;

    @Resource
    private CoWrRecordMapper coWrRecordMapper;

    @Resource
    private CoWrRuleMapper coWrRuleMapper;

    @Resource
    private RecordNotifier recordNotifier;

    @Resource
    private PeriodCalc periodCalc;

    @Resource
    private RuleMatchEngine ruleMatchEngine;

    /**
     * 执行提交提醒
     */
    @XxlJob("coWrRemindJob")
    public void coWrRemindJob() {
        XxlJobHelper.log("工作报告中心-提交提醒任务开始");
        try {
            // 定时任务没有登录上下文，跨租户扫描规则需忽略租户过滤，租户与组织由规则自身携带
            TenantIgnoreContext.setIgnore(true);
            Date now = new Date();
            List<CoWrRule> rules = coWrRuleMapper.selectList(new LambdaQueryWrapper<CoWrRule>()
                    .eq(CoWrRule::getStatus, 1)
                    .eq(CoWrRule::getDeleteFlag, 0)
                    .in(CoWrRule::getReportType, ReportTypeEnum.DAILY.getCode(), ReportTypeEnum.WEEKLY.getCode(),
                            ReportTypeEnum.MONTHLY.getCode(), ReportTypeEnum.QUARTER.getCode(),
                            ReportTypeEnum.ANNUAL.getCode()));
            int pushSuccess = 0;
            if (CollUtil.isNotEmpty(rules)) {
                // 汇报人在同一报告类型下只遵循一条规则（与报告命中规则同口径），命中人员按规则缓存避免逐周期重复解析
                Map<Long, List<CoWrRuleMemberRespVo>> membersByRule = new HashMap<>();
                Map<Long, Set<Long>> followerIdsByRule = resolveFollowers(rules, membersByRule);
                for (CoWrRule rule : rules) {
                    try {
                        pushSuccess += remindRule(rule, now, membersByRule.get(rule.getRuleId()),
                                followerIdsByRule.get(rule.getRuleId()));
                    } catch (Exception ex) {
                        log.error("工作报告提交提醒失败，ruleId={}", rule.getRuleId(), ex);
                        XxlJobHelper.log("工作报告提交提醒失败，ruleId=" + rule.getRuleId());
                    }
                }
            }
            XxlJobHelper.log("工作报告中心-提交提醒任务结束：成功 {} 次", pushSuccess);
        } finally {
            TenantIgnoreContext.clear();
        }
    }

    /**
     * 处理单个规则的提醒
     *
     * @param rule            规则
     * @param now             当前时间
     * @param members         规则命中人员
     * @param followerIds     以该规则为准的汇报人ID集合
     * @return 实际推送次数
     */
    private int remindRule(CoWrRule rule, Date now, List<CoWrRuleMemberRespVo> members, Set<Long> followerIds) {
        if (CharSequenceUtil.isBlank(rule.getRemindNodes())
                || CollUtil.isEmpty(members) || CollUtil.isEmpty(followerIds)) {
            return 0;
        }
        boolean hasOverdue = rule.getRemindNodes().contains(NODE_OVERDUE);
        // 日报最多补扫前 3 个周期，其他类型补扫前 1 个周期，覆盖 24/48/72 小时逾期提醒
        int maxPeriodOffset = hasOverdue
                ? (ReportTypeEnum.DAILY.getCode().equals(rule.getReportType()) ? 3 : 1) : 0;
        int pushCount = 0;
        for (int periodOffset = 0; periodOffset <= maxPeriodOffset; periodOffset++) {
            String periodParam = periodParam(rule.getReportType(), now, periodOffset);
            if (CharSequenceUtil.isNotBlank(periodParam)) {
                pushCount += remindRulePeriod(rule, now, periodParam, periodOffset == 0, members, followerIds);
            }
        }
        return pushCount;
    }

    /**
     * 解析每条规则实际约束的汇报人
     * <p>
     * 与报告命中规则口径一致（RuleMatchEngine#match）：同一组织、同一报告类型下命中多条启用规则时，
     * 只遵循更新时间最新（并列取规则ID最大）的一条；提醒仅发给以该规则为准的汇报人，避免规则范围重叠时重复提醒。
     *
     * @param rules         启用规则
     * @param membersByRule 输出：规则ID → 命中人员
     * @return 规则ID → 以该规则为准的汇报人ID集合
     */
    private Map<Long, Set<Long>> resolveFollowers(List<CoWrRule> rules,
                                                 Map<Long, List<CoWrRuleMemberRespVo>> membersByRule) {
        // 组织ID + 报告类型 → 汇报人ID → 当前应遵循的规则
        Map<String, Map<Long, CoWrRule>> latestByUser = new HashMap<>();
        for (CoWrRule rule : rules) {
            List<CoWrRuleMemberRespVo> members = ruleMatchEngine.hitMembers(rule);
            membersByRule.put(rule.getRuleId(), members == null ? Collections.emptyList() : members);
            String groupKey = rule.getOrgId() + ":" + rule.getReportType();
            Map<Long, CoWrRule> userRules = latestByUser.computeIfAbsent(groupKey, key -> new HashMap<>());
            for (CoWrRuleMemberRespVo member : members) {
                Long userId = member.getUserId();
                if (JHLongUtil.isNullOrZero(userId)) {
                    continue;
                }
                CoWrRule current = userRules.get(userId);
                if (current == null || isLater(rule, current)) {
                    userRules.put(userId, rule);
                }
            }
        }
        Map<Long, Set<Long>> followerIdsByRule = new HashMap<>();
        for (Map<Long, CoWrRule> userRules : latestByUser.values()) {
            userRules.forEach((userId, rule) ->
                    followerIdsByRule.computeIfAbsent(rule.getRuleId(), key -> new HashSet<>()).add(userId));
        }
        return followerIdsByRule;
    }

    /**
     * 判断候选规则是否优先于当前规则（更新时间最新，并列取规则ID最大）
     *
     * @param candidate 候选规则
     * @param current   当前规则
     * @return true-候选规则优先
     */
    private boolean isLater(CoWrRule candidate, CoWrRule current) {
        Date candidateTime = candidate.getUpdateTime();
        Date currentTime = current.getUpdateTime();
        if (candidateTime == null && currentTime == null) {
            return candidate.getRuleId() > current.getRuleId();
        }
        if (currentTime == null) {
            return true;
        }
        if (candidateTime == null) {
            return false;
        }
        int compare = candidateTime.compareTo(currentTime);
        return compare > 0 || (compare == 0 && candidate.getRuleId() > current.getRuleId());
    }

    /**
     * 处理单个规则在指定周期的提醒
     *
     * @param rule               规则
     * @param now                当前时间
     * @param periodParam        周期参数
     * @param includeBeforeNodes 是否包含截止前及截止时节点
     * @param members            规则命中人员
     * @param followerIds        以该规则为准的汇报人ID集合
     * @return 实际推送次数
     */
    private int remindRulePeriod(CoWrRule rule, Date now, String periodParam, boolean includeBeforeNodes,
                                 List<CoWrRuleMemberRespVo> members, Set<Long> followerIds) {
        CoWrPeriodRangeVo range = periodCalc.calc(rule.getReportType(), periodParam);
        Date deadline = periodCalc.calcDeadline(range.getPeriodEnd(), rule.getDeadlineOffsetDays(), rule.getDeadlineTime());
        List<String> nodes = recordNotifier.hitNodes(deadline, now, rule.getRemindNodes(), overdueIntervalHours(rule));
        if (!includeBeforeNodes) {
            nodes.removeIf(node -> !NODE_OVERDUE.equals(node));
        }
        if (CollUtil.isEmpty(nodes)) {
            return 0;
        }
        Set<Long> submittedIds = submittedReporterIds(rule, range.getPeriodStart());
        int pushCount = 0;
        for (CoWrRuleMemberRespVo member : members) {
            Long userId = member.getUserId();
            if (JHLongUtil.isNullOrZero(userId) || !followerIds.contains(userId) || submittedIds.contains(userId)) {
                continue;
            }
            for (String node : nodes) {
                if (!acquireIdempotentKey(rule, userId, node, range.getPeriodKey(), deadline, now)) {
                    continue;
                }
                if (pushRemind(rule, userId, range, deadline, node)) {
                    pushCount++;
                }
            }
        }
        return pushCount;
    }

    /**
     * 查询当前周期已提交（非草稿）的汇报人ID集合
     *
     * @param rule        规则
     * @param periodStart 周期开始
     * @return 已提交人员ID集合
     */
    private Set<Long> submittedReporterIds(CoWrRule rule, Date periodStart) {
        List<CoWrRecord> submitted = coWrRecordMapper.selectList(new LambdaQueryWrapper<CoWrRecord>()
                .select(CoWrRecord::getReporterId)
                .eq(CoWrRecord::getOrgId, rule.getOrgId())
                .eq(CoWrRecord::getReportType, rule.getReportType())
                .eq(CoWrRecord::getPeriodStart, periodStart)
                .eq(CoWrRecord::getDeleteFlag, 0)
                .gt(CoWrRecord::getStatus, RecordStatusEnum.DRAFT.getCode()));
        if (CollUtil.isEmpty(submitted)) {
            return Collections.emptySet();
        }
        return submitted.stream().map(CoWrRecord::getReporterId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
    }

    /**
     * 获取有效逾期间隔，非法配置回退为 24 小时
     *
     * @param rule 规则
     * @return 逾期间隔小时
     */
    private int overdueIntervalHours(CoWrRule rule) {
        Integer intervalHours = rule.getOverdueIntervalHours();
        return intervalHours == null || intervalHours <= 0 ? DEFAULT_OVERDUE_INTERVAL_HOURS : intervalHours;
    }

    /**
     * 获取节点级幂等键（规则 + 人员 + 节点 + 周期）
     *
     * @param rule      规则
     * @param userId    汇报人
     * @param node      节点
     * @param periodKey 周期标识
     * @param deadline  截止时间
     * @param now       当前时间
     * @return true-可推送
     */
    private boolean acquireIdempotentKey(CoWrRule rule, Long userId, String node,
                                         String periodKey, Date deadline, Date now) {
        String key;
        if (NODE_OVERDUE.equals(node)) {
            long intervalMillis = overdueIntervalHours(rule) * 60L * 60L * 1000L;
            int maxTimes = rule.getOverdueMaxTimes() == null
                    ? DEFAULT_OVERDUE_MAX_TIMES : Math.min(rule.getOverdueMaxTimes(), DEFAULT_OVERDUE_MAX_TIMES);
            long elapsed = now.getTime() - deadline.getTime();
            if (elapsed < intervalMillis || maxTimes <= 0) {
                return false;
            }
            // 满 24/48/72 小时分别进入第 1/2/3 个桶；晚扫描只发当前桶，不补发历史桶
            long bucket = elapsed / intervalMillis;
            if (bucket > maxTimes) {
                return false;
            }
            key = REMIND_KEY_PREFIX + rule.getRuleId() + ":" + userId + ":OVERDUE:" + periodKey + ":" + bucket;
        } else {
            key = REMIND_KEY_PREFIX + rule.getRuleId() + ":" + userId + ":" + node + ":" + periodKey;
        }
        Boolean absent = RedisUtil.strSetIfAbsent(key, "1", REMIND_KEY_EXPIRE_SECONDS);
        return Boolean.TRUE.equals(absent);
    }

    /**
     * 推送提醒消息
     *
     * @param rule     规则
     * @param userId   汇报人
     * @param range    周期区间
     * @param deadline 截止时间
     * @param node     节点
     * @return 是否推送成功
     */
    private boolean pushRemind(CoWrRule rule, Long userId, CoWrPeriodRangeVo range, Date deadline, String node) {
        Set<Long> toIds = new HashSet<>(Collections.singletonList(userId));
        MessagePushParam pushParam = new MessagePushParam();
        pushParam.setToIds(toIds);
        pushParam.setOrgId(rule.getOrgId());
        pushParam.setTenantId(rule.getTenantId());
        pushParam.setBodyParam(new MessageBodyParam(new Object[]{
                buildPeriodShow(rule.getReportType(), range), buildTypeName(rule.getReportType()),
                deadline == null ? "" : DateUtil.formatDateTime(deadline)}));
        MessageKeyEnum messageKey;
        switch (node) {
            case "24H" -> messageKey = MessageKeyEnum.WR_DEADLINE_24H_REMIND_MSG;
            case "2H" -> messageKey = MessageKeyEnum.WR_DEADLINE_2H_REMIND_MSG;
            case "30M" -> messageKey = MessageKeyEnum.WR_DEADLINE_30M_REMIND_MSG;
            case "DEADLINE" -> messageKey = MessageKeyEnum.WR_DEADLINE_REMIND_MSG;
            default -> messageKey = MessageKeyEnum.WR_OVERDUE_REMIND_MSG;
        }
        try {
            MessagePushUtil.asyncPushMessage(messageKey, pushParam);
            return true;
        } catch (Exception ex) {
            log.warn("工作报告提醒消息推送失败，ruleId={}，userId={}，node={}", rule.getRuleId(), userId, node, ex);
            return false;
        }
    }

    /**
     * 周期参数（用于 PeriodCalc 计算周期区间）
     *
     * @param reportType   报告类型
     * @param now          当前时间
     * @param periodOffset 向前偏移周期数，0 为当前周期
     * @return 周期参数
     */
    private String periodParam(Integer reportType, Date now, int periodOffset) {
        ReportTypeEnum type = ReportTypeEnum.of(reportType);
        if (type == null) {
            return null;
        }
        switch (type) {
            case DAILY:
                return DateUtil.formatDate(DateUtil.offsetDay(now, -periodOffset));
            case WEEKLY:
                return DateUtil.formatDate(DateUtil.offsetDay(now, -7 * periodOffset));
            case MONTHLY:
                return DateUtil.format(DateUtil.offsetMonth(now, -periodOffset), "yyyy-MM");
            case QUARTER:
                Date quarterTime = DateUtil.offsetMonth(now, -3 * periodOffset);
                return DateUtil.year(quarterTime) + "-Q" + DateUtil.quarter(quarterTime);
            case ANNUAL:
                return String.valueOf(DateUtil.year(now) - periodOffset);
            default:
                return null;
        }
    }

    /**
     * 构建周期展示文案
     *
     * @param reportType 报告类型
     * @param range      周期区间
     * @return 文案
     */
    private String buildPeriodShow(Integer reportType, CoWrPeriodRangeVo range) {
        ReportTypeEnum type = ReportTypeEnum.of(reportType);
        if (type == null) {
            return range.getPeriodKey();
        }
        switch (type) {
            case DAILY:
                return DateUtil.formatDate(range.getPeriodStart());
            case WEEKLY:
                LocalDate weekStart = range.getPeriodStart().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                return weekStart.get(WeekFields.ISO.weekBasedYear()) + "年第"
                        + weekStart.get(WeekFields.ISO.weekOfWeekBasedYear()) + "周";
            case MONTHLY:
                return DateUtil.format(range.getPeriodStart(), "yyyy年M月");
            case QUARTER:
                return range.getPeriodKey().replace("-Q", "年Q");
            case ANNUAL:
                return range.getPeriodKey() + "年度";
            default:
                return range.getPeriodKey();
        }
    }

    /**
     * 报告类型名称
     *
     * @param reportType 报告类型
     * @return 名称
     */
    private String buildTypeName(Integer reportType) {
        ReportTypeEnum type = ReportTypeEnum.of(reportType);
        return type == null ? "" : type.getDesc();
    }
}
