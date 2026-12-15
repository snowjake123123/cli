package com.huake.erp.risk.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.risk.model.msg.RiskErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.entity.RiskLimitOverride;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskLimitOverrideReqVo;
import com.huake.erp.risk.model.vo.req.RiskLimitOverrideSaveVo;
import com.huake.erp.risk.model.vo.resp.RiskLimitOverrideRespVo;
import com.huake.erp.risk.dao.RiskLimitOverrideMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 风控-覆盖限额服务
 * <p>PRD P0：覆盖限额优先于模块默认限额，用户在某模块的生效限额 =
 * max(命中的部门覆盖, 命中的角色覆盖, 用户覆盖)；未配置任何覆盖时回落模块默认限额</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskLimitOverrideService extends ServiceImpl<RiskLimitOverrideMapper, RiskLimitOverride> {

    /**
     * 覆盖限额上限
     */
    private static final int MAX_LIMIT = 99999;

    @Resource
    private RiskAuditLogService riskAuditLogService;

    /**
     * 分页查询覆盖限额
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<RiskLimitOverrideRespVo>> pageOverride(RiskLimitOverrideReqVo reqVo) {
        // 组织隔离：覆盖限额列表仅查询当前登录组织的数据
        reqVo.setOrgId(SecurityUtil.getCurrentOrgId());
        Page<RiskLimitOverrideRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectOverridePage(page, reqVo));
    }

    /**
     * 保存单个覆盖限额
     * <p>overrideLimit 为空或 ≤0 表示清除覆盖，恢复走模块默认额</p>
     *
     * @param saveVo 保存参数
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> saveOverride(RiskLimitOverrideSaveVo saveVo) {
        BaseResult<Integer> checkResult = checkSaveVo(saveVo);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        return BaseResult.ofSuccess(doSave(saveVo));
    }

    /**
     * 批量保存覆盖限额（限额矩阵整行/整列批量维护）
     *
     * @param saveVoList 保存参数集合
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> batchSaveOverride(List<RiskLimitOverrideSaveVo> saveVoList) {
        if (CollUtil.isEmpty(saveVoList)) {
            return BaseResult.ofSuccess(0);
        }
        for (RiskLimitOverrideSaveVo saveVo : saveVoList) {
            BaseResult<Integer> checkResult = checkSaveVo(saveVo);
            if (!checkResult.isSuccess()) {
                return checkResult;
            }
        }
        int rows = 0;
        for (RiskLimitOverrideSaveVo saveVo : saveVoList) {
            rows += doSave(saveVo);
        }
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 批量删除覆盖限额
     *
     * @param idList 覆盖限额ID集合
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // 物理删除：唯一索引 uk_scope_module 含 delete_flag，逻辑删除会与历史删行撞唯一键(删除→重建→再删除 500)
        int rows = baseMapper.physicalBatchDelete(idList);
        idList.forEach(id -> riskAuditLogService.record(RiskEnums.AuditAction.DELETE,
                RiskEnums.AuditTarget.OVERRIDE, id, null, null));
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 查询指定用户在各受控模块上的生效限额
     *
     * @param userId    用户ID
     * @param moduleIds 模块ID集合，为空表示全部启用模块
     * @return key: 模块ID，value: 生效限额
     */
    public Map<Long, Integer> selectEffectiveLimits(Long userId, List<Long> moduleIds) {
        List<Map<String, Object>> rows = baseMapper.selectEffectiveLimits(userId, moduleIds,
                SecurityUtil.getCurrentOrgId());
        Map<Long, Integer> result = new HashMap<>(rows.size());
        for (Map<String, Object> row : rows) {
            result.put(Convert.toLong(row.get("moduleId")), Convert.toInt(row.get("effectiveLimit"), 0));
        }
        return result;
    }

    /**
     * 查询指定用户在单个模块上的生效限额
     *
     * @param userId   用户ID
     * @param moduleId 模块ID
     * @return 生效限额：有覆盖取覆盖值（多覆盖取最大），无覆盖回落模块默认；模块不可用时为 0
     */
    public int selectEffectiveLimit(Long userId, Long moduleId) {
        Map<Long, Integer> limits = selectEffectiveLimits(userId, List.of(moduleId));
        return ObjectUtil.defaultIfNull(limits.get(moduleId), 0);
    }

    /**
     * 执行保存/清除
     */
    private int doSave(RiskLimitOverrideSaveVo saveVo) {
        Integer overrideLimit = saveVo.getOverrideLimit();
        // 编辑既有记录（可能同时改了对象/受控模块）：以 overrideId 定位，避免按新组合查找不到而重复新增
        Long editId = saveVo.getOverrideId();
        if (Objects.nonNull(editId)) {
            RiskLimitOverride target = baseMapper.selectById(editId);
            if (Objects.nonNull(target)) {
                // 清除覆盖
                if (Objects.isNull(overrideLimit) || overrideLimit <= 0) {
                    int rows = baseMapper.physicalBatchDelete(List.of(target.getOverrideId()));
                    riskAuditLogService.record(RiskEnums.AuditAction.DELETE, RiskEnums.AuditTarget.OVERRIDE,
                            target.getOverrideId(), target, null);
                    return rows;
                }
                // 新组合若已存在另一条配置，则删除被编辑记录并复用已存在的那条，避免命中唯一索引 uk_scope_module
                RiskLimitOverride existing = baseMapper.selectOne(new LambdaQueryWrapper<RiskLimitOverride>()
                        .eq(RiskLimitOverride::getScopeType, saveVo.getScopeType())
                        .eq(RiskLimitOverride::getScopeId, saveVo.getScopeId())
                        .eq(RiskLimitOverride::getModuleId, saveVo.getModuleId())
                        .orderByDesc(RiskLimitOverride::getOverrideId)
                        .last("limit 1"));
                if (Objects.nonNull(existing) && !existing.getOverrideId().equals(target.getOverrideId())) {
                    baseMapper.physicalBatchDelete(List.of(target.getOverrideId()));
                    target = existing;
                }
                if (Objects.equals(target.getOverrideLimit(), overrideLimit)
                        && Objects.equals(target.getScopeType(), saveVo.getScopeType())
                        && Objects.equals(target.getScopeId(), saveVo.getScopeId())
                        && Objects.equals(target.getModuleId(), saveVo.getModuleId())) {
                    return 0;
                }
                RiskLimitOverride update = new RiskLimitOverride();
                update.setOverrideId(target.getOverrideId());
                update.setScopeType(saveVo.getScopeType());
                update.setScopeId(saveVo.getScopeId());
                update.setModuleId(saveVo.getModuleId());
                update.setOverrideLimit(overrideLimit);
                int rows = baseMapper.updateById(update);
                riskAuditLogService.record(RiskEnums.AuditAction.UPDATE, RiskEnums.AuditTarget.OVERRIDE,
                        target.getOverrideId(), target, saveVo);
                return rows;
            }
            // 记录不存在（已被删除），按新增逻辑处理
        }

        RiskLimitOverride origin = baseMapper.selectOne(new LambdaQueryWrapper<RiskLimitOverride>()
                .eq(RiskLimitOverride::getScopeType, saveVo.getScopeType())
                .eq(RiskLimitOverride::getScopeId, saveVo.getScopeId())
                .eq(RiskLimitOverride::getModuleId, saveVo.getModuleId())
                .orderByDesc(RiskLimitOverride::getOverrideId)
                .last("limit 1"));
        // 清除覆盖
        if (Objects.isNull(overrideLimit) || overrideLimit <= 0) {
            if (Objects.isNull(origin)) {
                return 0;
            }
            int rows = baseMapper.physicalBatchDelete(List.of(origin.getOverrideId()));
            riskAuditLogService.record(RiskEnums.AuditAction.DELETE, RiskEnums.AuditTarget.OVERRIDE,
                    origin.getOverrideId(), origin, null);
            return rows;
        }
        if (Objects.isNull(origin)) {
            RiskLimitOverride override = new RiskLimitOverride();
            override.setOverrideId(IdWorker.getId());
            override.setScopeType(saveVo.getScopeType());
            override.setScopeId(saveVo.getScopeId());
            override.setModuleId(saveVo.getModuleId());
            override.setOverrideLimit(overrideLimit);
            override.setOrgId(SecurityUtil.getCurrentOrgId());
            int rows = baseMapper.insert(override);
            riskAuditLogService.record(RiskEnums.AuditAction.CREATE, RiskEnums.AuditTarget.OVERRIDE,
                    override.getOverrideId(), null, override);
            return rows;
        }
        if (Objects.equals(origin.getOverrideLimit(), overrideLimit)) {
            return 0;
        }
        RiskLimitOverride update = new RiskLimitOverride();
        update.setOverrideId(origin.getOverrideId());
        update.setOverrideLimit(overrideLimit);
        int rows = baseMapper.updateById(update);
        riskAuditLogService.record(RiskEnums.AuditAction.UPDATE, RiskEnums.AuditTarget.OVERRIDE,
                origin.getOverrideId(), origin, saveVo);
        return rows;
    }

    /**
     * 保存参数校验
     */
    private BaseResult<Integer> checkSaveVo(RiskLimitOverrideSaveVo saveVo) {
        boolean scopeValid = Arrays.stream(RiskEnums.ScopeType.values())
                .anyMatch(scope -> scope.getValue().equals(saveVo.getScopeType()));
        if (!scopeValid || Objects.isNull(saveVo.getScopeId()) || saveVo.getScopeId() <= 0) {
            return BaseResult.ofFail(RiskErrorCode.RISK_OVERRIDE_SCOPE_INVALID);
        }
        if (Objects.isNull(saveVo.getModuleId()) || saveVo.getModuleId() <= 0) {
            return BaseResult.ofFail(RiskErrorCode.RISK_MODULE_NOT_EXIST);
        }
        if (Objects.nonNull(saveVo.getOverrideLimit()) && saveVo.getOverrideLimit() > MAX_LIMIT) {
            return BaseResult.ofFail(RiskErrorCode.RISK_OVERRIDE_LIMIT_INVALID);
        }
        return BaseResult.ofSuccess();
    }

}
