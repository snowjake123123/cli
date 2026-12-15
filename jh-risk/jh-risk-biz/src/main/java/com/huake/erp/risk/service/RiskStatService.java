package com.huake.erp.risk.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.entity.RiskLimitOverride;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.entity.RiskWhitelist;
import com.huake.erp.risk.model.vo.resp.RiskOverviewVo;
import com.huake.erp.risk.dao.RiskBrowseStatMapper;
import com.huake.erp.risk.dao.RiskEventMapper;
import com.huake.erp.risk.dao.RiskLimitOverrideMapper;
import com.huake.erp.risk.dao.RiskModuleMapper;
import com.huake.erp.risk.dao.RiskUnlockLogMapper;
import com.huake.erp.risk.dao.RiskWhitelistMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 风控-概览统计服务
 * <p>为风控总览页提供指标卡、趋势与 Top10 排行数据</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskStatService {

    /**
     * 默认趋势天数
     */
    private static final int DEFAULT_TREND_DAYS = 7;
    /**
     * 最大趋势天数
     */
    private static final int MAX_TREND_DAYS = 90;
    /**
     * 排行取数条数
     */
    private static final int RANK_TOP_N = 10;

    @Resource
    private RiskEventMapper riskEventMapper;

    @Resource
    private RiskModuleMapper riskModuleMapper;

    @Resource
    private RiskUnlockLogMapper riskUnlockLogMapper;

    @Resource
    private RiskWhitelistMapper riskWhitelistMapper;

    @Resource
    private RiskLimitOverrideMapper riskLimitOverrideMapper;

    @Resource
    private RiskBrowseStatMapper riskBrowseStatMapper;

    /**
     * 概览最近事件取数条数
     */
    private static final int RECENT_EVENT_N = 5;

    /**
     * 风控总览统计
     *
     * @param days 趋势天数，默认 7 天，最大 90 天
     * @return 概览数据
     */
    public BaseResult<RiskOverviewVo> overview(Integer days) {
        int trendDays = ObjectUtil.defaultIfNull(days, DEFAULT_TREND_DAYS);
        trendDays = Math.min(Math.max(trendDays, 1), MAX_TREND_DAYS);
        Date now = new Date();
        Date todayStart = DateUtil.beginOfDay(now);
        Date todayEnd = DateUtil.endOfDay(now);
        Date trendStart = DateUtil.beginOfDay(DateUtil.offsetDay(now, -(trendDays - 1)));
        // 组织隔离：概览全部统计仅统计当前登录组织的数据
        Long orgId = SecurityUtil.getCurrentOrgId();

        RiskOverviewVo overviewVo = new RiskOverviewVo();
        // 受控模块
        overviewVo.setModuleTotal(Convert.toInt(riskModuleMapper.selectCount(
                new LambdaQueryWrapper<RiskModule>()
                        .eq(Objects.nonNull(orgId), RiskModule::getOrgId, orgId)), 0));
        overviewVo.setModuleEnabled(Convert.toInt(riskModuleMapper.selectCount(
                new LambdaQueryWrapper<RiskModule>()
                        .eq(RiskModule::getEnabled, 1)
                        .eq(Objects.nonNull(orgId), RiskModule::getOrgId, orgId)), 0));
        // 今日事件/拦截/拦截中人数
        Map<String, Object> countMap = riskEventMapper.selectOverviewCount(todayStart, todayEnd, now, orgId);
        if (Objects.nonNull(countMap)) {
            overviewVo.setTodayEventCount(Convert.toInt(countMap.get("eventCount"), 0));
            overviewVo.setTodayBlockCount(Convert.toInt(countMap.get("blockCount"), 0));
            overviewVo.setBlockingUserCount(Convert.toInt(countMap.get("blockingUserCount"), 0));
            overviewVo.setBlockingEventCount(Convert.toInt(countMap.get("blockingEventCount"), 0));
        }
        // 今日解锁次数
        overviewVo.setTodayUnlockCount(riskUnlockLogMapper.countByTime(todayStart, todayEnd, orgId));
        // 白名单/覆盖限额配置数
        overviewVo.setWhitelistCount(Convert.toInt(riskWhitelistMapper.selectCount(
                new LambdaQueryWrapper<RiskWhitelist>()
                        .eq(RiskWhitelist::getStatus, 1)
                        .eq(Objects.nonNull(orgId), RiskWhitelist::getOrgId, orgId)), 0));
        overviewVo.setOverrideCount(Convert.toInt(riskLimitOverrideMapper.selectCount(
                new LambdaQueryWrapper<RiskLimitOverride>()
                        .eq(Objects.nonNull(orgId), RiskLimitOverride::getOrgId, orgId)), 0));
        // 趋势与排行
        overviewVo.setTrend(riskEventMapper.selectTrend(trendStart, todayEnd, orgId));
        overviewVo.setModuleRank(riskEventMapper.selectRank("MODULE", trendStart, todayEnd, RANK_TOP_N, orgId));
        overviewVo.setUserRank(riskEventMapper.selectRank("USER", trendStart, todayEnd, RANK_TOP_N, orgId));
        overviewVo.setDeptRank(riskEventMapper.selectRank("DEPT", trendStart, todayEnd, RANK_TOP_N, orgId));
        // 模块覆盖率
        int moduleTotal = ObjectUtil.defaultIfNull(overviewVo.getModuleTotal(), 0);
        int moduleEnabled = ObjectUtil.defaultIfNull(overviewVo.getModuleEnabled(), 0);
        overviewVo.setModuleCoverage(moduleTotal > 0 ? NumberUtil.round(moduleEnabled * 100.0D / moduleTotal, 1).doubleValue() : 0D);
        // 最近风控事件
        overviewVo.setRecentEvents(riskEventMapper.selectRecentEvents(RECENT_EVENT_N, orgId));
        // 各模块使用率（取最高用户）
        overviewVo.setModuleUsage(computeModuleUsage(todayStart, orgId));
        return BaseResult.ofSuccess(overviewVo);
    }

    /**
     * 各模块使用率（当日最高用户使用量 / 模块默认限额）
     */
    private List<RiskOverviewVo.RiskModuleUsageVo> computeModuleUsage(Date statDate, Long orgId) {
        List<RiskModule> modules = riskModuleMapper.selectList(
                new LambdaQueryWrapper<RiskModule>()
                        .eq(RiskModule::getEnabled, 1)
                        .eq(Objects.nonNull(orgId), RiskModule::getOrgId, orgId));
        if (CollUtil.isEmpty(modules)) {
            return new ArrayList<>();
        }
        Map<Long, Integer> defaultLimitMap = new HashMap<>();
        for (RiskModule module : modules) {
            defaultLimitMap.put(module.getModuleId(),
                    ObjectUtil.defaultIfNull(module.getDefaultLimit(), 0));
        }
        List<Map<String, Object>> maxUsage = riskBrowseStatMapper.selectModuleMaxUsage(statDate, orgId);
        Map<Long, Map<String, Object>> maxUsageMap = new HashMap<>();
        if (CollUtil.isNotEmpty(maxUsage)) {
            for (Map<String, Object> row : maxUsage) {
                Long moduleId = Convert.toLong(row.get("moduleId"));
                if (moduleId != null) {
                    maxUsageMap.put(moduleId, row);
                }
            }
        }
        List<RiskOverviewVo.RiskModuleUsageVo> result = new ArrayList<>(modules.size());
        for (RiskModule module : modules) {
            RiskOverviewVo.RiskModuleUsageVo usage = new RiskOverviewVo.RiskModuleUsageVo();
            usage.setModuleId(module.getModuleId());
            usage.setModuleName(module.getModuleName());
            Map<String, Object> cell = maxUsageMap.get(module.getModuleId());
            int maxCount = 0;
            if (CollUtil.isNotEmpty(cell)) {
                maxCount = ObjectUtil.defaultIfNull(Convert.toInt(cell.get("maxCount"), 0), 0);
                usage.setMaxUserName(Convert.toStr(cell.get("maxUserName")));
            }
            int limit = ObjectUtil.defaultIfNull(defaultLimitMap.get(module.getModuleId()), 0);
            usage.setUsageRate(limit > 0 ? NumberUtil.round(maxCount * 100.0D / limit, 1).doubleValue() : 0D);
            result.add(usage);
        }
        // 使用率从高到低排序（概览页「各模块使用率」使用量高的排在上面）
        result.sort(Comparator
                .comparingDouble((RiskOverviewVo.RiskModuleUsageVo u) -> ObjectUtil.defaultIfNull(u.getUsageRate(), 0D))
                .reversed());
        return result;
    }

}
