package com.huake.erp.risk.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.risk.model.msg.RiskErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskModuleReqVo;
import com.huake.erp.risk.model.vo.resp.RiskModuleRespVo;
import com.huake.erp.risk.dao.RiskLimitOverrideMapper;
import com.huake.erp.risk.dao.RiskModuleMapper;
import com.huake.erp.risk.dao.RiskWhitelistMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 风控-受控模块服务
 * <p>PRD P0：default_limit=0 表示不监控（请求直接短路放行）</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskModuleService extends ServiceImpl<RiskModuleMapper, RiskModule> {

    @Resource
    private RiskAuditLogService riskAuditLogService;

    @Resource
    private RiskLimitOverrideMapper riskLimitOverrideMapper;

    @Resource
    private RiskWhitelistMapper riskWhitelistMapper;

    /**
     * 分页查询受控模块
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<RiskModuleRespVo>> pageModule(RiskModuleReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getCurrentOrgId());
        Page<RiskModuleRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectModulePage(page, reqVo));
    }

    /**
     * 查询受控模块列表（下拉/矩阵列头使用）
     *
     * @param reqVo 查询条件
     * @return 列表
     */
    public BaseResult<List<RiskModuleRespVo>> listModule(RiskModuleReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getCurrentOrgId());
        return BaseResult.ofSuccess(baseMapper.selectModuleList(reqVo));
    }

    /**
     * 查询启用且开启监控的模块（缓存 10 分钟，供风控判定链路使用）
     *
     * @return 模块列表
     */
    public List<RiskModule> listMonitoredModules() {
        String cacheKey = RiskRedisKeyEnum.RISK_MODULE_CONFIG.getRealKey(SecurityUtil.getCurrentTenantId(),
                SecurityUtil.getCurrentOrgId());
        List<RiskModule> cached = RedisUtil.strGet(cacheKey);
        if (CollUtil.isNotEmpty(cached)) {
            return cached;
        }
        List<RiskModule> modules = baseMapper.selectEnabledModules(SecurityUtil.getCurrentOrgId());
        if (CollUtil.isNotEmpty(modules)) {
            RedisUtil.strSet(cacheKey, modules, RiskRedisKeyEnum.RISK_MODULE_CONFIG.getExpire());
        }
        return modules;
    }

    /**
     * 清除受控模块缓存
     */
    public void clearModuleCache() {
        try {
            RedisUtil.delete(RiskRedisKeyEnum.RISK_MODULE_CONFIG.getRealKey(SecurityUtil.getCurrentTenantId(),
                    SecurityUtil.getCurrentOrgId()));
        } catch (Exception e) {
            log.warn("清除受控模块缓存失败", e);
        }
    }

    /**
     * 查询受控模块详情
     *
     * @param moduleId 模块ID
     * @return 详情
     */
    public BaseResult<RiskModuleRespVo> detail(Long moduleId) {
        RiskModuleReqVo reqVo = new RiskModuleReqVo();
        reqVo.setOrgId(SecurityUtil.getCurrentOrgId());
        reqVo.setModuleIds(List.of(moduleId));
        List<RiskModuleRespVo> list = baseMapper.selectModuleList(reqVo);
        if (CollUtil.isEmpty(list)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_MODULE_NOT_EXIST);
        }
        return BaseResult.ofSuccess(list.get(0));
    }

    /**
     * 新增受控模块
     *
     * @param module 模块信息
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(RiskModule module) {
        BaseResult<Integer> checkResult = checkModule(module);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        if (existMenu(module.getMenuId(), null)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_MODULE_MENU_EXIST);
        }
        module.setModuleId(IdWorker.getId());
        module.setOrgId(SecurityUtil.getCurrentOrgId());
        module.setForceMonitor(ObjectUtil.defaultIfNull(module.getForceMonitor(), 0));
        module.setEnabled(ObjectUtil.defaultIfNull(module.getEnabled(), 1));
        int rows = baseMapper.insert(module);
        clearModuleCache();
        riskAuditLogService.record(RiskEnums.AuditAction.CREATE, RiskEnums.AuditTarget.MODULE,
                module.getModuleId(), null, module);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 修改受控模块
     *
     * @param module 模块信息
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> update(RiskModule module) {
        BaseResult<Integer> checkResult = checkModule(module);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        RiskModule origin = baseMapper.selectById(module.getModuleId());
        if (Objects.isNull(origin)) {
            return BaseResult.ofFail(RiskErrorCode.RISK_MODULE_NOT_EXIST);
        }
        if (existMenu(module.getMenuId(), module.getModuleId())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_MODULE_MENU_EXIST);
        }
        RiskModule update = new RiskModule();
        BeanUtil.copyProperties(origin, update);
        update.setMenuId(module.getMenuId());
        update.setModuleName(module.getModuleName());
        update.setDefaultLimit(module.getDefaultLimit());
        update.setDetailPaths(module.getDetailPaths());
        update.setRemarks(module.getRemarks());
        if (ObjectUtil.isNotNull(module.getEnabled())) {
            update.setEnabled(module.getEnabled());
        }
        int rows = baseMapper.updateById(update);
        clearModuleCache();
        riskAuditLogService.record(RiskEnums.AuditAction.UPDATE, RiskEnums.AuditTarget.MODULE,
                module.getModuleId(), origin, update);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 批量删除受控模块
     * <p>存在覆盖限额或白名单引用时不允许删除</p>
     *
     * @param idList 模块ID集合
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        long overrideCount = riskLimitOverrideMapper.selectCount(new LambdaQueryWrapper<>(
                com.huake.erp.risk.model.entity.RiskLimitOverride.class).in(
                com.huake.erp.risk.model.entity.RiskLimitOverride::getModuleId, idList));
        long whitelistCount = riskWhitelistMapper.selectCount(new LambdaQueryWrapper<>(
                com.huake.erp.risk.model.entity.RiskWhitelist.class).in(
                com.huake.erp.risk.model.entity.RiskWhitelist::getModuleId, idList));
        if (overrideCount > 0 || whitelistCount > 0) {
            return BaseResult.ofFail(RiskErrorCode.RISK_MODULE_IN_USE);
        }
        // 物理删除：唯一索引 uk_tenant_org_module 含 delete_flag，逻辑删除会与历史删行撞唯一键(删除→重建→再删除 500)
        int rows = baseMapper.physicalBatchDelete(idList);
        clearModuleCache();
        idList.forEach(id -> riskAuditLogService.record(RiskEnums.AuditAction.DELETE,
                RiskEnums.AuditTarget.MODULE, id, null, null));
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 启用/停用受控模块
     *
     * @param reqVo 启停参数
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        BaseResult<Integer> result = QuickSqlUtil.enableOrDisable(reqVo, baseMapper, "enabled");
        clearModuleCache();
        if (result.isSuccess() && CollUtil.isNotEmpty(reqVo.getIdList())) {
            reqVo.getIdList().forEach(id -> riskAuditLogService.record(RiskEnums.AuditAction.UPDATE,
                    RiskEnums.AuditTarget.MODULE, id, null, reqVo));
        }
        return result;
    }

    /**
     * 参数校验
     */
    private BaseResult<Integer> checkModule(RiskModule module) {
        if (ObjectUtil.isNull(module.getMenuId()) || module.getMenuId() <= 0) {
            return BaseResult.ofFail(RiskErrorCode.RISK_MODULE_MENU_INVALID);
        }
        if (ObjectUtil.isNull(module.getDefaultLimit()) || module.getDefaultLimit() < 0) {
            return BaseResult.ofFail(RiskErrorCode.RISK_MODULE_LIMIT_INVALID);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 同一菜单在当前组织下是否已配置受控模块
     * <p>组织隔离：不同组织允许分别添加同一菜单为受控模块，仅同组织内不可重复关联
     * （与表唯一索引 uk_tenant_org_menu(tenant_id, org_id, menu_id, delete_flag) 语义一致）</p>
     */
    private boolean existMenu(Long menuId, Long excludeModuleId) {
        LambdaQueryWrapper<RiskModule> lqw = new LambdaQueryWrapper<RiskModule>()
                .eq(RiskModule::getMenuId, menuId)
                .eq(RiskModule::getOrgId, SecurityUtil.getCurrentOrgId())
                .ne(ObjectUtil.isNotNull(excludeModuleId), RiskModule::getModuleId, excludeModuleId);
        return baseMapper.selectCount(lqw) > 0;
    }

}
