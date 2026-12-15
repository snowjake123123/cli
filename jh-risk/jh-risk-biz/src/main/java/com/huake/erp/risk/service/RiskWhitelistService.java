package com.huake.erp.risk.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.risk.model.msg.RiskErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.risk.dao.RiskCommonMapper;
import com.huake.erp.risk.dao.RiskWhitelistRoleMapper;
import com.huake.erp.risk.model.entity.RiskWhitelist;
import com.huake.erp.risk.model.entity.RiskWhitelistRole;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskWhitelistReqVo;
import com.huake.erp.risk.model.vo.resp.RiskWhitelistRespVo;
import com.huake.erp.risk.model.vo.resp.RiskWhitelistRoleRespVo;
import com.huake.erp.risk.dao.RiskWhitelistMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 风控-例外白名单服务
 * <p>PRD P0：命中启用中的白名单直接短路放行，不计数、不拦截；module_id=0 表示全部模块豁免</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskWhitelistService extends ServiceImpl<RiskWhitelistMapper, RiskWhitelist> {

    /**
     * 全部模块豁免标识
     */
    public static final long ALL_MODULE = 0L;

    /**
     * 全部模块豁免展示名称
     */
    public static final String ALL_MODULE_NAME = "全部模块";

    /**
     * 总经理默认白名单备注
     */
    public static final String GM_DEFAULT_REMARKS = "系统默认：总经理角色用户全部模块豁免";

    @Resource
    private RiskAuditLogService riskAuditLogService;

    @Resource
    private RiskCommonMapper riskCommonMapper;

    @Resource
    private RiskWhitelistRoleMapper riskWhitelistRoleMapper;

    /**
     * 分页查询白名单（按用户聚合：一人一行，多个模块用「、」连接展示）
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<RiskWhitelistRespVo>> pageWhitelist(RiskWhitelistReqVo reqVo) {
        // 组织隔离：白名单列表仅查询当前登录组织的数据
        reqVo.setOrgId(SecurityUtil.getCurrentOrgId());
        Long orgId = reqVo.getOrgId();
        Page<Long> userPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        userPage = baseMapper.selectWhitelistUserPage(userPage, reqVo);
        Page<RiskWhitelistRespVo> result = new Page<>(userPage.getCurrent(), userPage.getSize(), userPage.getTotal());
        if (CollUtil.isEmpty(userPage.getRecords())) {
            result.setRecords(CollUtil.newArrayList());
            return BaseResult.ofSuccess(result);
        }
        List<RiskWhitelistRespVo> rows = baseMapper.selectWhitelistRowsByUserIds(userPage.getRecords(), orgId);
        Map<Long, List<RiskWhitelistRespVo>> grouped = rows.stream().collect(Collectors.groupingBy(
                RiskWhitelistRespVo::getUserId, LinkedHashMap::new, Collectors.toList()));
        List<RiskWhitelistRespVo> records = new ArrayList<>(grouped.size());
        grouped.forEach((userId, userRows) -> records.add(aggregateUserRow(userRows)));
        result.setRecords(records);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询角色白名单（按角色聚合：一个角色一行，多个模块用「、」连接展示）
     * <p>角色维度内置（如总经理角色豁免全部模块），角色成员变动自动生效，供管理页展示</p>
     *
     * @return 角色白名单列表
     */
    public BaseResult<List<RiskWhitelistRoleRespVo>> listRoleWhitelist() {
        Long orgId = SecurityUtil.getCurrentOrgId();
        List<RiskWhitelistRoleRespVo> rows = riskWhitelistRoleMapper.selectRoleWhitelistRows(orgId);
        if (CollUtil.isEmpty(rows)) {
            return BaseResult.ofSuccess(CollUtil.newArrayList());
        }
        Map<Long, List<RiskWhitelistRoleRespVo>> grouped = rows.stream().collect(Collectors.groupingBy(
                RiskWhitelistRoleRespVo::getRoleId, LinkedHashMap::new, Collectors.toList()));
        List<RiskWhitelistRoleRespVo> records = new ArrayList<>(grouped.size());
        grouped.forEach((roleId, roleRows) -> records.add(aggregateRoleRow(roleRows)));
        return BaseResult.ofSuccess(records);
    }

    /**
     * 将同一角色多条白名单明细聚合为一行（module_id=0 全部模块优先；任一启用即视为启用）
     */
    private RiskWhitelistRoleRespVo aggregateRoleRow(List<RiskWhitelistRoleRespVo> rows) {
        RiskWhitelistRoleRespVo first = rows.get(0);
        RiskWhitelistRoleRespVo row = new RiskWhitelistRoleRespVo();
        boolean hasAll = rows.stream().anyMatch(r -> Objects.equals(r.getModuleId(), ALL_MODULE));
        List<Long> moduleIds = rows.stream()
                .map(RiskWhitelistRoleRespVo::getModuleId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        row.setWhitelistId(hasAll
                ? rows.stream().filter(r -> Objects.equals(r.getModuleId(), ALL_MODULE)).findFirst().orElse(first).getWhitelistId()
                : first.getWhitelistId());
        row.setRoleId(first.getRoleId());
        row.setRoleName(first.getRoleName());
        row.setModuleId(hasAll ? ALL_MODULE : first.getModuleId());
        row.setModuleIds(hasAll ? CollUtil.newArrayList(ALL_MODULE) : moduleIds);
        row.setModuleName(hasAll ? ALL_MODULE_NAME : rows.stream()
                .map(r -> StrUtil.blankToDefault(r.getModuleName(), String.valueOf(r.getModuleId())))
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.joining("、")));
        // 任一启用视为启用（聚合行整体启停用）
        boolean anyEnabled = rows.stream().anyMatch(r -> Objects.equals(r.getStatus(), 1));
        row.setStatus(anyEnabled ? 1 : 0);
        row.setRemarks(hasAll
                ? rows.stream().filter(r -> Objects.equals(r.getModuleId(), ALL_MODULE)).findFirst().orElse(first).getRemarks()
                : first.getRemarks());
        row.setIds(rows.stream().map(RiskWhitelistRoleRespVo::getWhitelistId).collect(Collectors.toList()));
        return row;
    }

    /**
     * 将同一用户多条白名单明细聚合为一行
     * <p>module_id=0（全部模块）优先展示；status 取「任一启用即启用」；
     * whitelistId 为锚点记录（全部模块行优先，否则取第一条）；
     * moduleIds 复用实体原有字段（0=全部模块或模块ID集合）；ids 为该用户全部分录ID（供行级删除/启停用）</p>
     */
    private RiskWhitelistRespVo aggregateUserRow(List<RiskWhitelistRespVo> rows) {
        RiskWhitelistRespVo first = rows.get(0);
        RiskWhitelistRespVo row = new RiskWhitelistRespVo();
        row.setUserId(first.getUserId());
        row.setUserName(first.getUserName());
        row.setUserNo(first.getUserNo());
        row.setDeptName(first.getDeptName());
        row.setOrgId(first.getOrgId());
        row.setTenantId(first.getTenantId());
        boolean hasAll = rows.stream().anyMatch(r -> Objects.equals(r.getModuleId(), ALL_MODULE));
        List<Long> moduleIds = rows.stream()
                .map(RiskWhitelistRespVo::getModuleId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        row.setModuleIds(hasAll ? CollUtil.newArrayList(ALL_MODULE) : moduleIds);
        row.setModuleName(hasAll ? ALL_MODULE_NAME : rows.stream()
                .map(r -> StrUtil.blankToDefault(r.getModuleName(), String.valueOf(r.getModuleId())))
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.joining("、")));
        RiskWhitelistRespVo anchor = hasAll
                ? rows.stream().filter(r -> Objects.equals(r.getModuleId(), ALL_MODULE)).findFirst().orElse(first)
                : first;
        row.setWhitelistId(anchor.getWhitelistId());
        row.setModuleId(anchor.getModuleId());
        row.setRemarks(anchor.getRemarks());
        // 任一启用视为启用（聚合行整体启停用）
        boolean anyEnabled = rows.stream().anyMatch(r -> Objects.equals(r.getStatus(), 1));
        row.setStatus(anyEnabled ? 1 : 0);
        row.setIds(rows.stream().map(RiskWhitelistRespVo::getWhitelistId).collect(Collectors.toList()));
        return row;
    }

    /**
     * 新增白名单
     *
     * @param whitelist 白名单信息
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(RiskWhitelist whitelist) {
        if (Objects.isNull(whitelist.getUserId()) || whitelist.getUserId() <= 0) {
            return BaseResult.ofFail(RiskErrorCode.RISK_WHITELIST_USER_INVALID);
        }
        whitelist.setModuleId(ObjectUtil.defaultIfNull(whitelist.getModuleId(), ALL_MODULE));
        if (exist(whitelist.getUserId(), whitelist.getModuleId(), null)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_WHITELIST_EXIST);
        }
        whitelist.setWhitelistId(IdWorker.getId());
        whitelist.setOrgId(SecurityUtil.getCurrentOrgId());
        whitelist.setStatus(ObjectUtil.defaultIfNull(whitelist.getStatus(), 1));
        int rows = baseMapper.insert(whitelist);
        riskAuditLogService.record(RiskEnums.AuditAction.WHITELIST, RiskEnums.AuditTarget.WHITELIST,
                whitelist.getWhitelistId(), null, whitelist);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 修改白名单
     *
     * @param whitelist 白名单信息
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> update(RiskWhitelist whitelist) {
        RiskWhitelist origin = baseMapper.selectById(whitelist.getWhitelistId());
        if (Objects.isNull(origin)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        whitelist.setModuleId(ObjectUtil.defaultIfNull(whitelist.getModuleId(), ALL_MODULE));
        if (exist(whitelist.getUserId(), whitelist.getModuleId(), whitelist.getWhitelistId())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_WHITELIST_EXIST);
        }
        RiskWhitelist update = new RiskWhitelist();
        BeanUtil.copyProperties(origin, update);
        update.setUserId(whitelist.getUserId());
        update.setModuleId(whitelist.getModuleId());
        update.setRemarks(whitelist.getRemarks());
        if (ObjectUtil.isNotNull(whitelist.getStatus())) {
            update.setStatus(whitelist.getStatus());
        }
        int rows = baseMapper.updateById(update);
        riskAuditLogService.record(RiskEnums.AuditAction.WHITELIST, RiskEnums.AuditTarget.WHITELIST,
                whitelist.getWhitelistId(), origin, update);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 批量删除白名单
     *
     * @param idList 白名单ID集合
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // 物理删除：唯一索引 uk_user_module 含 delete_flag，逻辑删除会与历史删行撞唯一键(删除→重建→再删除 500)
        int rows = baseMapper.physicalBatchDelete(idList);
        idList.forEach(id -> riskAuditLogService.record(RiskEnums.AuditAction.WHITELIST,
                RiskEnums.AuditTarget.WHITELIST, id, null, null));
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 启用/暂停白名单
     *
     * @param reqVo 启停参数
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        BaseResult<Integer> result = QuickSqlUtil.enableOrDisable(reqVo, baseMapper, "status");
        if (result.isSuccess() && CollUtil.isNotEmpty(reqVo.getIdList())) {
            reqVo.getIdList().forEach(id -> riskAuditLogService.record(RiskEnums.AuditAction.WHITELIST,
                    RiskEnums.AuditTarget.WHITELIST, id, null, reqVo));
        }
        return result;
    }

    /**
     * 批量保存白名单（一个用户可豁免多个模块）
     * <p>按用户整体替换：先物理删除该用户现有全部白名单，再按所选模块逐条插入；
     * moduleIds 含 0(全部模块) 时仅保留 0，避免与局部豁免并存导致语义冲突</p>
     *
     * @param userId    豁免用户ID
     * @param moduleIds 豁免模块ID集合，0=全部模块
     * @param status    状态 0-暂停 1-启用
     * @param remarks   备注
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> batchSave(Long userId, List<Long> moduleIds, Integer status, String remarks) {
        if (Objects.isNull(userId) || userId <= 0) {
            return BaseResult.ofFail(RiskErrorCode.RISK_WHITELIST_USER_INVALID);
        }
        if (CollUtil.isEmpty(moduleIds)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_WHITELIST_MODULE_EMPTY);
        }
        List<Long> ids = moduleIds.contains(ALL_MODULE)
                ? List.of(ALL_MODULE)
                : moduleIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return BaseResult.ofFail(RiskErrorCode.RISK_WHITELIST_MODULE_EMPTY);
        }
        // 整体替换：先清空该用户现有白名单
        baseMapper.physicalDeleteByUserId(userId);
        int rows = 0;
        for (Long moduleId : ids) {
            RiskWhitelist w = new RiskWhitelist();
            w.setWhitelistId(IdWorker.getId());
            w.setUserId(userId);
            w.setModuleId(moduleId);
            w.setOrgId(SecurityUtil.getCurrentOrgId());
            w.setStatus(ObjectUtil.defaultIfNull(status, 1));
            w.setRemarks(remarks);
            rows += baseMapper.insert(w);
        }
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 批量保存角色白名单（一个角色可豁免多个模块）
     * <p>按角色整体替换：先物理删除该角色现有全部白名单，再按所选模块逐条插入；
     * moduleIds 含 0(全部模块) 时仅保留 0，避免与局部豁免并存导致语义冲突</p>
     *
     * @param roleId    豁免角色ID
     * @param moduleIds 豁免模块ID集合，0=全部模块
     * @param status    状态 0-暂停 1-启用
     * @param remarks   备注
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> batchSaveRole(Long roleId, List<Long> moduleIds, Integer status, String remarks) {
        if (Objects.isNull(roleId) || roleId <= 0) {
            return BaseResult.ofFail(RiskErrorCode.RISK_WHITELIST_ROLE_INVALID);
        }
        if (CollUtil.isEmpty(moduleIds)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_WHITELIST_MODULE_EMPTY);
        }
        List<Long> ids = moduleIds.contains(ALL_MODULE)
                ? List.of(ALL_MODULE)
                : moduleIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return BaseResult.ofFail(RiskErrorCode.RISK_WHITELIST_MODULE_EMPTY);
        }
        Long orgId = SecurityUtil.getCurrentOrgId();
        // 整体替换：先清空该角色现有白名单
        riskWhitelistRoleMapper.physicalDeleteByRoleId(orgId, roleId);
        int rows = 0;
        for (Long moduleId : ids) {
            RiskWhitelistRole r = new RiskWhitelistRole();
            r.setWhitelistId(IdWorker.getId());
            r.setRoleId(roleId);
            r.setModuleId(moduleId);
            r.setOrgId(orgId);
            r.setTenantId(SecurityUtil.getCurrentTenantId());
            r.setStatus(ObjectUtil.defaultIfNull(status, 1));
            r.setRemarks(remarks);
            rows += riskWhitelistRoleMapper.insert(r);
        }
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 批量删除角色白名单
     *
     * @param idList 白名单ID集合
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteRole(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // 物理删除：唯一索引 uk_role_module 含 delete_flag，逻辑删除会与历史删行撞唯一键(删除→重建→再删除 500)
        int rows = riskWhitelistRoleMapper.physicalBatchDelete(idList);
        idList.forEach(id -> riskAuditLogService.record(RiskEnums.AuditAction.WHITELIST,
                RiskEnums.AuditTarget.WHITELIST, id, null, null));
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 启用/暂停角色白名单
     *
     * @param reqVo 启停参数
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisableRole(EnableOrDisableReqVo reqVo) {
        BaseResult<Integer> result = QuickSqlUtil.enableOrDisable(reqVo, riskWhitelistRoleMapper, "status");
        if (result.isSuccess() && CollUtil.isNotEmpty(reqVo.getIdList())) {
            reqVo.getIdList().forEach(id -> riskAuditLogService.record(RiskEnums.AuditAction.WHITELIST,
                    RiskEnums.AuditTarget.WHITELIST, id, null, reqVo));
        }
        return result;
    }

    /**
     * 判断用户在指定模块上是否被白名单豁免
     * <p>判定顺序：用户维度白名单 → 角色维度白名单 → 总经理默认豁免</p>
     *
     * @param userId   用户ID
     * @param moduleId 模块ID
     * @return true-豁免
     */
    public boolean isWhitelisted(Long userId, Long moduleId) {
        if (Objects.isNull(userId) || Objects.isNull(moduleId)) {
            return false;
        }
        Long orgId = SecurityUtil.getCurrentOrgId();
        // 1. 用户维度白名单
        List<Long> moduleIds = baseMapper.selectEnabledModuleIds(userId, orgId);
        if (CollUtil.isNotEmpty(moduleIds)
                && moduleIds.stream().anyMatch(id -> Objects.equals(id, ALL_MODULE) || Objects.equals(id, moduleId))) {
            return true;
        }
        // 2. 角色维度白名单：命中角色（module_id=0 或当前模块）即豁免，角色成员变动自动生效
        if (isRoleWhitelisted(orgId, userId, moduleId)) {
            return true;
        }
        // 3. 总经理默认豁免：新增租户设置总经理角色后即时短路放行（不计数、不拦截），并按需自动落库角色白名单
        return isGmDefaultExempt(userId, orgId);
    }

    /**
     * 角色维度白名单判定：用户任一角色命中启用中的角色白名单（module_id=0 或当前模块）即豁免
     * <p>按当前用户角色集合实时查询，角色成员变动（加/减总经理角色）立即生效</p>
     */
    private boolean isRoleWhitelisted(Long orgId, Long userId, Long moduleId) {
        if (Objects.isNull(orgId)) {
            return false;
        }
        try {
            List<Long> roleIds = riskCommonMapper.selectUserRoleIds(userId);
            if (CollUtil.isEmpty(roleIds)) {
                return false;
            }
            List<Long> roleModuleIds = riskWhitelistRoleMapper.selectEnabledModuleIdsByRoles(orgId, roleIds);
            return CollUtil.isNotEmpty(roleModuleIds)
                    && roleModuleIds.stream().anyMatch(id -> Objects.equals(id, ALL_MODULE) || Objects.equals(id, moduleId));
        } catch (Exception e) {
            log.warn("角色维度白名单判定失败，userId={}, orgId={}, moduleId={}", userId, orgId, moduleId, e);
            return false;
        }
    }

    /**
     * 总经理默认豁免判定：该用户是组织内「总经理」角色用户时视为白名单
     * <p>组织维度缓存 10 分钟，避免热路径反复跨库查询；命中后尝试自动落库一条 module_id=0
     * 白名单，保证管理页面可见且后续走索引直查（幂等：已存在则跳过；异常不影响主链路）</p>
     */
    private boolean isGmDefaultExempt(Long userId, Long orgId) {
        if (Objects.isNull(orgId)) {
            return false;
        }
        try {
            Long tenantId = SecurityUtil.getCurrentTenantId();
            String cacheKey = Objects.isNull(tenantId) ? null
                    : RiskRedisKeyEnum.RISK_GMDEFAULT_USERS.getRealKey(tenantId, orgId);
            if (StrUtil.isNotBlank(cacheKey)) {
                String cached = RedisUtil.strGet(cacheKey);
                if (StrUtil.isNotBlank(cached)) {
                    // 缓存命中即结束；已缓存但无该用户则直接判定非总经理
                    if (StrUtil.split(cached, StrUtil.C_COMMA).contains(String.valueOf(userId))) {
                        ensureGmRoleWhitelist(orgId);
                        return true;
                    }
                    return false;
                }
            }
            List<Long> gmUserIds = riskCommonMapper.selectDefaultReceiverIds(orgId);
            if (StrUtil.isNotBlank(cacheKey)) {
                // 空集合也缓存，避免每次都穿透查库
                RedisUtil.strSet(cacheKey, CollUtil.join(gmUserIds, StrUtil.COMMA),
                        RiskRedisKeyEnum.RISK_GMDEFAULT_USERS.getExpire());
            }
            if (CollUtil.isEmpty(gmUserIds) || !gmUserIds.contains(userId)) {
                return false;
            }
            ensureGmRoleWhitelist(orgId);
            return true;
        } catch (Exception e) {
            log.warn("总经理默认豁免判断失败，userId={}, orgId={}", userId, orgId, e);
            return false;
        }
    }

    /**
     * 总经理角色白名单自动落库（幂等；失败仅记日志，不阻断豁免结果）
     * <p>按组织查「总经理」角色ID，写入 risk_whitelist_role（module_id=0 全部模块豁免），
     * 角色成员变动自动生效，无需再按用户逐条落库</p>
     */
    private void ensureGmRoleWhitelist(Long orgId) {
        try {
            Long gmRoleId = riskCommonMapper.selectGmRoleIdByOrgId(orgId);
            if (Objects.isNull(gmRoleId)) {
                return;
            }
            Long exist = riskWhitelistRoleMapper.selectCount(new LambdaQueryWrapper<RiskWhitelistRole>()
                    .eq(RiskWhitelistRole::getOrgId, orgId)
                    .eq(RiskWhitelistRole::getRoleId, gmRoleId)
                    .eq(RiskWhitelistRole::getModuleId, ALL_MODULE)
                    .eq(RiskWhitelistRole::getDeleteFlag, 0));
            if (exist != null && exist > 0) {
                return;
            }
            RiskWhitelistRole r = new RiskWhitelistRole();
            r.setWhitelistId(IdWorker.getId());
            r.setRoleId(gmRoleId);
            r.setModuleId(ALL_MODULE);
            r.setStatus(1);
            r.setRemarks(GM_DEFAULT_REMARKS);
            r.setOrgId(orgId);
            r.setTenantId(SecurityUtil.getCurrentTenantId());
            r.setDeleteFlag(0);
            r.setCreateBy(CommonConstants.SYSTEM_BY);
            r.setCreateTime(new Date());
            riskWhitelistRoleMapper.insert(r);
        } catch (Exception e) {
            log.warn("总经理角色白名单自动落库失败，orgId={}", orgId, e);
        }
    }

    /**
     * 存量数据迁移：将「总经理默认白名单」从用户维度迁移为角色维度
     * <p>对每个组织：按 role_name='总经理'（精确匹配）查角色ID，幂等写入 risk_whitelist_role
     * （module_id=0 全部模块豁免）；同时物理删除旧的用户维度系统默认白名单行
     * （remarks=系统默认备注），避免重复豁免冗余数据。返回本次新增角色白名单条数。</p>
     *
     * @param orgIds 组织ID集合，为空则处理全部组织
     * @return 本次新增条数（幂等）
     */
    @Transactional(rollbackFor = Exception.class)
    public int generateGmDefaultWhitelist(List<Long> orgIds) {
        List<Map<String, Object>> gmRoles = riskCommonMapper.selectGmRoles(orgIds);
        if (CollUtil.isEmpty(gmRoles)) {
            return 0;
        }
        List<Long> roleIds = gmRoles.stream()
                .map(m -> parseLong(m.get("gmRoleId")))
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        // 已存在的角色维度 GM 白名单（orgId:roleId）
        Set<String> existingKeys = CollUtil.isEmpty(roleIds) ? new HashSet<>()
                : riskWhitelistRoleMapper.selectList(new LambdaQueryWrapper<RiskWhitelistRole>()
                        .eq(RiskWhitelistRole::getModuleId, ALL_MODULE)
                        .eq(RiskWhitelistRole::getDeleteFlag, 0)
                        .in(RiskWhitelistRole::getRoleId, roleIds))
                .stream()
                .map(r -> r.getOrgId() + StrUtil.COLON + r.getRoleId())
                .collect(Collectors.toSet());
        int count = 0;
        for (Map<String, Object> gmRole : gmRoles) {
            Long orgId = parseLong(gmRole.get("orgId"));
            Long roleId = parseLong(gmRole.get("gmRoleId"));
            Long tenantId = parseLong(gmRole.get("tenantId"));
            if (Objects.isNull(orgId) || Objects.isNull(roleId)
                    || existingKeys.contains(orgId + StrUtil.COLON + roleId)) {
                continue;
            }
            RiskWhitelistRole r = new RiskWhitelistRole();
            r.setWhitelistId(IdWorker.getId());
            r.setRoleId(roleId);
            r.setModuleId(ALL_MODULE);
            r.setStatus(1);
            r.setRemarks(GM_DEFAULT_REMARKS);
            r.setOrgId(orgId);
            r.setTenantId(tenantId);
            r.setDeleteFlag(0);
            r.setCreateBy(CommonConstants.SYSTEM_BY);
            r.setCreateTime(new Date());
            riskWhitelistRoleMapper.insert(r);
            count++;
        }
        // 物理删除旧的用户维度系统默认白名单行（迁移为角色维度后不再需要）
        clearLegacyGmUserWhitelist(orgIds);
        log.info("总经理默认白名单迁移为角色维度完成，orgIds={}，新增角色白名单 {} 条", orgIds, count);
        return count;
    }

    /**
     * 清理旧的用户维度「总经理默认」白名单行（remarks=系统默认备注）
     */
    private void clearLegacyGmUserWhitelist(List<Long> orgIds) {
        try {
            LambdaQueryWrapper<RiskWhitelist> lqw = new LambdaQueryWrapper<RiskWhitelist>()
                    .eq(RiskWhitelist::getModuleId, ALL_MODULE)
                    .eq(RiskWhitelist::getRemarks, GM_DEFAULT_REMARKS)
                    .eq(RiskWhitelist::getDeleteFlag, 0);
            if (CollUtil.isNotEmpty(orgIds)) {
                lqw.in(RiskWhitelist::getOrgId, orgIds);
            }
            List<RiskWhitelist> legacy = list(lqw);
            if (CollUtil.isEmpty(legacy)) {
                return;
            }
            List<Long> idList = legacy.stream().map(RiskWhitelist::getWhitelistId).collect(Collectors.toList());
            baseMapper.physicalBatchDelete(idList);
            log.info("清理旧用户维度总经理默认白名单 {} 条", idList.size());
        } catch (Exception e) {
            log.warn("清理旧用户维度总经理默认白名单失败", e);
        }
    }

    /**
     * 安全转 Long：Map 中数字可能映射为 Integer/Long
     */
    private Long parseLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    /**
     * 同一用户+模块是否已存在白名单
     */
    private boolean exist(Long userId, Long moduleId, Long excludeId) {
        LambdaQueryWrapper<RiskWhitelist> lqw = new LambdaQueryWrapper<RiskWhitelist>()
                .eq(RiskWhitelist::getUserId, userId)
                .eq(RiskWhitelist::getModuleId, moduleId)
                .ne(ObjectUtil.isNotNull(excludeId), RiskWhitelist::getWhitelistId, excludeId);
        return baseMapper.selectCount(lqw) > 0;
    }

}
