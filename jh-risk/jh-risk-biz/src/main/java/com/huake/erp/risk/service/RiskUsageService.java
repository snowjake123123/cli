package com.huake.erp.risk.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.entity.RiskBrowseStat;
import com.huake.erp.risk.model.entity.RiskEvent;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.entity.RiskWhitelist;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskUsageReqVo;
import com.huake.erp.risk.model.vo.resp.RiskUsageCellVo;
import com.huake.erp.risk.model.vo.resp.RiskUsageMatrixVo;
import com.huake.erp.risk.model.vo.resp.RiskUsageRowVo;
import com.huake.erp.risk.dao.RiskBrowseStatMapper;
import com.huake.erp.risk.dao.RiskEventMapper;
import com.huake.erp.risk.dao.RiskLimitOverrideMapper;
import com.huake.erp.risk.dao.RiskWhitelistMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 风控-使用量查看服务
 * <p>PRD P0：用户 × 模块 使用量矩阵，单元格展示 当日浏览量/生效限额/使用率/状态；
 * 计数优先取 Redis，Redis 不可用时降级取数据库计数</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskUsageService {

    /**
     * 日期格式（Redis 计数 key 后缀）
     */
    private static final String DAY_PATTERN = "yyyyMMdd";

    @Resource
    private RiskModuleService riskModuleService;

    @Resource
    private RiskBrowseStatMapper riskBrowseStatMapper;

    @Resource
    private RiskLimitOverrideMapper riskLimitOverrideMapper;

    @Resource
    private RiskWhitelistMapper riskWhitelistMapper;

    @Resource
    private RiskEventMapper riskEventMapper;

    /**
     * 使用量矩阵查询
     *
     * @param reqVo 查询条件
     * @return 矩阵数据
     */
    public BaseResult<RiskUsageMatrixVo> matrix(RiskUsageReqVo reqVo) {
        Date now = new Date();
        Date statDate = DateUtil.beginOfDay(now);
        // 行数据按当前租户+组织隔离，避免把其他组织/租户的同名用户也查出来
        reqVo.setTenantId(SecurityUtil.getCurrentTenantId());
        reqVo.setOrgId(SecurityUtil.getCurrentOrgId());
        RiskUsageMatrixVo matrixVo = new RiskUsageMatrixVo();
        matrixVo.setStatDate(statDate);
        matrixVo.setDegrade(Boolean.FALSE);

        // 列头：启用中的受控模块（支持按 moduleIds 筛选展示列）
        List<RiskModule> modules = riskModuleService.listMonitoredModules();
        if (CollUtil.isNotEmpty(reqVo.getModuleIds())) {
            Set<Long> filterModuleIds = new HashSet<>(reqVo.getModuleIds());
            modules = modules.stream().filter(m -> filterModuleIds.contains(m.getModuleId()))
                    .collect(Collectors.toList());
        }
        List<RiskUsageMatrixVo.RiskUsageColumnVo> columns = modules.stream().map(module -> {
            RiskUsageMatrixVo.RiskUsageColumnVo column = new RiskUsageMatrixVo.RiskUsageColumnVo();
            column.setModuleId(module.getModuleId());
            column.setModuleName(module.getModuleName());
            column.setDefaultLimit(module.getDefaultLimit());
            return column;
        }).collect(Collectors.toList());
        matrixVo.setColumns(columns);

        // 行数据：用户分页
        Page<RiskUsageRowVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<RiskUsageRowVo> rows = riskBrowseStatMapper.selectUsageUserPage(page, reqVo, statDate);
        matrixVo.setRows(rows);
        if (CollUtil.isEmpty(rows.getRecords()) || CollUtil.isEmpty(modules)) {
            return BaseResult.ofSuccess(matrixVo);
        }

        List<Long> userIds = rows.getRecords().stream().map(RiskUsageRowVo::getUserId).collect(Collectors.toList());
        List<Long> moduleIds = modules.stream().map(RiskModule::getModuleId).collect(Collectors.toList());
        Map<String, Integer> limitMap = loadEffectiveLimits(userIds, moduleIds);
        Map<String, Integer> countMap = loadBrowseCount(userIds, moduleIds, statDate, matrixVo);
        Set<String> whitelistKeys = loadWhitelistKeys(userIds, moduleIds);
        Set<String> blockedKeys = loadBlockedKeys(userIds, now);
        Set<String> pendingKeys = loadPendingChallengeKeys(userIds, now);

        for (RiskUsageRowVo row : rows.getRecords()) {
            List<RiskUsageCellVo> cells = new ArrayList<>(modules.size());
            int total = 0;
            double maxRate = 0D;
            boolean hasBlocked = false;
            for (RiskModule module : modules) {
                String key = cellKey(row.getUserId(), module.getModuleId());
                RiskUsageCellVo cell = new RiskUsageCellVo();
                cell.setModuleId(module.getModuleId());
                cell.setModuleName(module.getModuleName());
                int browseCount = ObjectUtil.defaultIfNull(countMap.get(key), 0);
                int limit = ObjectUtil.defaultIfNull(limitMap.get(key),
                        ObjectUtil.defaultIfNull(module.getDefaultLimit(), 0));
                boolean whitelist = whitelistKeys.contains(key)
                        || whitelistKeys.contains(cellKey(row.getUserId(), RiskWhitelistService.ALL_MODULE));
                boolean blocked = blockedKeys.contains(key);
                boolean pending = pendingKeys.contains(key);
                cell.setBrowseCount(browseCount);
                cell.setEffectiveLimit(limit);
                cell.setUsageRate(limit > 0 ? NumberUtil.round(browseCount * 100.0D / limit, 1).doubleValue() : 0D);
                cell.setWhitelist(whitelist);
                cell.setBlocked(blocked);
                cell.setStatus(calcStatus(whitelist, blocked, pending, browseCount, limit));
                cells.add(cell);
                total += browseCount;
                maxRate = Math.max(maxRate, cell.getUsageRate());
                hasBlocked = hasBlocked || blocked;
            }
            row.setCells(cells);
            row.setTotalCount(total);
            row.setMaxUsageRate(maxRate);
            row.setHasBlocked(hasBlocked);
        }
        return BaseResult.ofSuccess(matrixVo);
    }

    /**
     * 单元格状态判定(优先级：白名单 > 拦截 > 待验证 > 超限 > 正常)
     */
    private String calcStatus(boolean whitelist, boolean blocked, boolean pending, int browseCount, int limit) {
        if (whitelist) {
            return RiskEnums.UsageStatus.WHITELIST.getValue();
        }
        if (blocked) {
            return RiskEnums.UsageStatus.BLOCKED.getValue();
        }
        if (pending) {
            return RiskEnums.UsageStatus.PENDING_CHALLENGE.getValue();
        }
        // 超过限额才算超限（strict >），浏览量等于限额时仍为正常，与梯次触发口径保持一致
        if (limit > 0 && browseCount > limit) {
            return RiskEnums.UsageStatus.EXCEED.getValue();
        }
        return RiskEnums.UsageStatus.NORMAL.getValue();
    }

    /**
     * 批量加载生效限额
     */
    private Map<String, Integer> loadEffectiveLimits(List<Long> userIds, List<Long> moduleIds) {
        List<Map<String, Object>> list = riskLimitOverrideMapper.selectBatchEffectiveLimits(userIds, moduleIds);
        Map<String, Integer> result = new HashMap<>(list.size());
        for (Map<String, Object> row : list) {
            result.put(cellKey(Convert.toLong(row.get("userId")), Convert.toLong(row.get("moduleId"))),
                    Convert.toInt(row.get("effectiveLimit"), 0));
        }
        return result;
    }

    /**
     * 批量加载当日浏览计数：优先 Redis，失败或缺失时取数据库
     */
    private Map<String, Integer> loadBrowseCount(List<Long> userIds, List<Long> moduleIds, Date statDate,
                                                 RiskUsageMatrixVo matrixVo) {
        Map<String, Integer> result = new HashMap<>(userIds.size() * moduleIds.size());
        // 数据库计数打底（Redis 未落库前可能为 0）
        List<RiskBrowseStat> stats = riskBrowseStatMapper.selectByDate(statDate, userIds, moduleIds);
        stats.forEach(stat -> result.put(cellKey(stat.getUserId(), stat.getModuleId()),
                ObjectUtil.defaultIfNull(stat.getBrowseCount(), 0)));
        // Redis 计数覆盖（实时值）
        try {
            String day = DateUtil.format(statDate, DAY_PATTERN);
            Long tenantId = SecurityUtil.getCurrentTenantId();
            Long orgId = SecurityUtil.getCurrentOrgId();
            List<String> keys = new ArrayList<>(userIds.size() * moduleIds.size());
            List<String> cellKeys = new ArrayList<>(keys.size());
            for (Long userId : userIds) {
                for (Long moduleId : moduleIds) {
                    keys.add(RiskRedisKeyEnum.RISK_BROWSE_COUNT.getRealKey(tenantId, orgId, userId, moduleId, day));
                    cellKeys.add(cellKey(userId, moduleId));
                }
            }
            List<Object> values = RedisUtil.strBatchGet(keys);
            if (CollUtil.isNotEmpty(values)) {
                for (int i = 0; i < values.size() && i < cellKeys.size(); i++) {
                    Integer count = Convert.toInt(values.get(i));
                    if (Objects.nonNull(count)) {
                        result.put(cellKeys.get(i), count);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("读取风控 Redis 计数失败，使用数据库降级数据", e);
            matrixVo.setDegrade(Boolean.TRUE);
        }
        return result;
    }

    /**
     * 加载白名单单元格
     */
    private Set<String> loadWhitelistKeys(List<Long> userIds, List<Long> moduleIds) {
        List<RiskWhitelist> whitelists = riskWhitelistMapper.selectEnabledByUserIds(userIds);
        Set<String> keys = new HashSet<>(whitelists.size());
        for (RiskWhitelist whitelist : whitelists) {
            if (Objects.equals(whitelist.getModuleId(), RiskWhitelistService.ALL_MODULE)) {
                keys.add(cellKey(whitelist.getUserId(), RiskWhitelistService.ALL_MODULE));
                moduleIds.forEach(moduleId -> keys.add(cellKey(whitelist.getUserId(), moduleId)));
            } else {
                keys.add(cellKey(whitelist.getUserId(), whitelist.getModuleId()));
            }
        }
        return keys;
    }

    /**
     * 加载拦截中单元格
     */
    private Set<String> loadBlockedKeys(List<Long> userIds, Date now) {
        List<RiskEvent> events = riskEventMapper.selectList(new LambdaQueryWrapper<RiskEvent>()
                .in(RiskEvent::getUserId, userIds)
                .eq(RiskEvent::getStatus, RiskEnums.EventStatus.BLOCKED.getValue())
                .and(wrapper -> wrapper.isNull(RiskEvent::getLockUntil).or().gt(RiskEvent::getLockUntil, now)));
        return events.stream().map(event -> cellKey(event.getUserId(), event.getModuleId()))
                .collect(Collectors.toSet());
    }

    /**
     * 加载待验证单元格(命中人机交互验证规则，等待前端验证回填)
     */
    private Set<String> loadPendingChallengeKeys(List<Long> userIds, Date now) {
        List<RiskEvent> events = riskEventMapper.selectList(new LambdaQueryWrapper<RiskEvent>()
                .in(RiskEvent::getUserId, userIds)
                .eq(RiskEvent::getStatus, RiskEnums.EventStatus.PENDING_CHALLENGE.getValue())
                .and(wrapper -> wrapper.isNull(RiskEvent::getLockUntil).or().gt(RiskEvent::getLockUntil, now)));
        return events.stream().map(event -> cellKey(event.getUserId(), event.getModuleId()))
                .collect(Collectors.toSet());
    }

    /**
     * 单元格唯一键
     */
    private String cellKey(Long userId, Long moduleId) {
        return userId + "-" + moduleId;
    }

}
