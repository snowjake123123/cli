package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.annotation.attendance.HrAttLog;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeRuleMapper;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeDateRule;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeQuota;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeRest;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeRule;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeScope;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeCalcTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeDateTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeIsDefaultEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeRestDeductTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeScopeObjectTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeSettleTypeEnum;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeConflictReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeDateRuleReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeQuotaReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeRestReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeRulePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeRuleSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeScopeReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeConflictRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeConflictRuleVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeRuleDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeRulePageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeScopeVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 行政考勤加班规则服务（默认规则组织内唯一、适用范围固定；单行就地更新，version_no 作 CAS 凭据）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Slf4j
@Service
public class HrAttOvertimeRuleService extends ServiceImpl<HrAttOvertimeRuleMapper, HrAttOvertimeRule> {

    @Resource
    private HrAttOvertimeScopeService hrAttOvertimeScopeService;
    @Resource
    private HrAttOvertimeDateRuleService hrAttOvertimeDateRuleService;
    @Resource
    private HrAttOvertimeRestService hrAttOvertimeRestService;
    @Resource
    private HrAttOvertimeQuotaService hrAttOvertimeQuotaService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private HrAttLeaveTypeService leaveTypeService;

    /**
     * 分页查询加班规则列表（默认规则置顶）。
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<HrAttOvertimeRulePageRespVo>> page(HrAttOvertimeRulePageReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(user.getOrgId());
        Page<HrAttOvertimeRulePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttOvertimeRulePageRespVo> result = baseMapper.selectRulePage(page, reqVo);
        // 三类日期摘要与适用人群为聚合字段：分页后按当前页ID批量查子表回填
        fillSummary(result.getRecords(), user.getOrgId());
        // 默认规则负责人懒回填：仅当本页存在「默认规则且负责人为空」时才查一次总经理并落库
        fillDefaultRuleOwner(result.getRecords(), user.getOrgId());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 默认加班规则负责人懒回填。
     *
     * <p>背景：新组织由 HrAttInitDataService.initOvertimeRule 预置默认加班规则时，
     * 负责人只能写 null——组织总经理角色虽由 SysInitializeDataService.initOrgRole 在建组织时创建，
     * 但「用户 ↔ 总经理角色」的关联是管理员事后在角色管理页手工分配的
     * （唯一入口 SysRoleService 角色编辑，全项目写 sys_user_role 仅两处 SQL），
     * 预置时刻结构上必然查不到总经理。故延迟到规则列表被打开时再补。</p>
     *
     * <p>「只触发一次」：以 owner_user_id IS NULL 作唯一判据，落库后该字段非空，
     * 之后任何一次分页都不再命中，无需额外标记位。</p>
     *
     * <p>失败不阻断查询：负责人仅用于维护与异常通知，属数据补全，
     * 查不到或落库异常时仅告警，避免管理员打不开规则列表。</p>
     *
     * @param records 当前页数据，就地回填
     * @param orgId   组织ID
     */
    private void fillDefaultRuleOwner(List<HrAttOvertimeRulePageRespVo> records, Long orgId) {
        // 筛出本页「默认规则且负责人为空」；为空直接返回，一次查询都不发
        Set<Long> targetIds = records.stream()
                .filter(r -> HrAttOvertimeIsDefaultEnum.DEFAULT.getCode().equals(r.getIsDefault()))
                .filter(r -> r.getOwnerUserId() == null)
                .map(HrAttOvertimeRulePageRespVo::getId)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(targetIds)) {
            return;
        }
        try {
            // 复用系统既有查询，一次拿到 userId 与 realName（口径与全系统其他调用点一致）
            SysUser generalManager = sysUserQueryService.selectOrgGeneralManager(orgId);
            if (generalManager == null || generalManager.getUserId() == null) {
                return;
            }
            Date now = new Date();
            // 落库；WHERE 带 owner_user_id IS NULL，避免并发下覆盖他人刚填入的值
            baseMapper.update(null, new LambdaUpdateWrapper<HrAttOvertimeRule>()
                    .set(HrAttOvertimeRule::getOwnerUserId, generalManager.getUserId())
                    .set(HrAttOvertimeRule::getUpdateTime, now)
                    .in(HrAttOvertimeRule::getId, targetIds)
                    .isNull(HrAttOvertimeRule::getOwnerUserId));
            // 回填本页返回值，保证首次打开页面即可见负责人姓名，无需二次请求
            records.stream().filter(r -> targetIds.contains(r.getId())).forEach(r -> {
                r.setOwnerUserId(generalManager.getUserId());
                r.setOwnerUserName(generalManager.getRealName());
            });
            log.info("回填默认加班规则负责人完成，orgId={}，规则数={}", orgId, targetIds.size());
        } catch (Exception e) {
            log.warn("回填默认加班规则负责人失败，orgId={}，原因：{}", orgId, e.getMessage());
        }
    }

    /**
     * 查询加班规则详情（含适用范围、三类日期规则、额度规则）。
     *
     * @param id 加班规则ID
     * @return 详情
     */
    public BaseResult<HrAttOvertimeRuleDetailRespVo> detail(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttOvertimeRule rule = baseMapper.selectById(id);
        if (rule == null || !Objects.equals(rule.getOrgId(), user.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        HrAttOvertimeRuleDetailRespVo respVo = new HrAttOvertimeRuleDetailRespVo();
        BeanUtil.copyProperties(rule, respVo);
        Long orgId = user.getOrgId();

        respVo.setScopes(new ArrayList<>());
        // 对象名称不落库，实时联查 sys_dept / sys_user 带出
        for (HrAttOvertimeScopeVo scope : hrAttOvertimeScopeService.listVoByRuleIds(List.of(id), orgId)) {
            HrAttOvertimeRuleDetailRespVo.ScopeRespVo scopeVo = new HrAttOvertimeRuleDetailRespVo.ScopeRespVo();
            scopeVo.setObjectType(scope.getObjectType());
            scopeVo.setObjectId(scope.getObjectId());
            scopeVo.setObjectName(scope.getObjectName());
            respVo.getScopes().add(scopeVo);
        }

        List<HrAttOvertimeDateRule> dateRules = hrAttOvertimeDateRuleService.listByRuleId(id, orgId);
        // 一次性取回全部日期规则的固定休息时段，按 dateRuleId 分组，避免逐条查询
        Map<Long, List<HrAttOvertimeRest>> restMap = hrAttOvertimeRestService
                .listByDateRuleIds(dateRules.stream().map(HrAttOvertimeDateRule::getId).toList(), orgId).stream()
                .collect(Collectors.groupingBy(HrAttOvertimeRest::getDateRuleId));
        respVo.setDateRules(new ArrayList<>());
        for (HrAttOvertimeDateRule dateRule : dateRules) {
            HrAttOvertimeRuleDetailRespVo.DateRuleRespVo dateRuleVo =
                    new HrAttOvertimeRuleDetailRespVo.DateRuleRespVo();
            BeanUtil.copyProperties(dateRule, dateRuleVo);
            dateRuleVo.setRests(new ArrayList<>());
            for (HrAttOvertimeRest rest : restMap.getOrDefault(dateRule.getId(), Collections.emptyList())) {
                HrAttOvertimeRuleDetailRespVo.RestRespVo restVo =
                        new HrAttOvertimeRuleDetailRespVo.RestRespVo();
                BeanUtil.copyProperties(rest, restVo);
                dateRuleVo.getRests().add(restVo);
            }
            respVo.getDateRules().add(dateRuleVo);
        }

        respVo.setQuotas(new ArrayList<>());
        for (HrAttOvertimeQuota quota : hrAttOvertimeQuotaService.listByRuleId(id, orgId)) {
            HrAttOvertimeRuleDetailRespVo.QuotaRespVo quotaVo =
                    new HrAttOvertimeRuleDetailRespVo.QuotaRespVo();
            BeanUtil.copyProperties(quota, quotaVo);
            respVo.getQuotas().add(quotaVo);
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 查询加班规则实体（操作日志切面取快照用）。
     *
     * @param id 加班规则ID
     * @return 实体
     */
    public HrAttOvertimeRule getById(Long id) {
        return baseMapper.selectById(id);
    }

    /**
     * 新增加班规则（自定义规则强制 isDefault=2）。
     *
     * @param reqVo 保存请求
     * @return 加班规则ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.OVERTIME_RULE, action = HrAttLogActionEnum.ADD,
            beanClass = HrAttOvertimeRuleService.class, method = "detail", nameField = "ruleName",
            effectiveModeField = "")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(HrAttOvertimeRuleSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        normalizeDateRules(reqVo.getDateRules(), List.of(), orgId, user.getTenantId());
        checkNameUnique(reqVo.getRuleName(), orgId, null);
        checkQuotaRules(reqVo.getQuotas());
        // 新增只能是自定义规则；全公司默认规则唯一且由系统初始化
        Integer isDefault = HrAttOvertimeIsDefaultEnum.CUSTOM.getCode();
        // 范围校验：剔除非法项 + 组织归属校验 + 去重；自定义规则不允许空范围
        List<HrAttOvertimeScopeVo> scopes = normalizeScopes(reqVo.getScopes(), orgId);
        checkScopesRequired(scopes, isDefault);
        // 保存时二次冲突校验：命中则直接报错返回失败
        assertNoScopeConflict(null, orgId, scopes);

        HrAttOvertimeRule rule = new HrAttOvertimeRule();
        BeanUtil.copyProperties(reqVo, rule);
        rule.setIsDefault(isDefault);
        rule.setVersionNo(NumberConstants.INTEGER_ONE);
        rule.setOrgId(orgId);
        rule.setTenantId(user.getTenantId());
        Date now = new Date();
        rule.setCreateBy(user.getUserId());
        rule.setCreateTime(now);
        rule.setUpdateBy(user.getUserId());
        rule.setUpdateTime(now);
        // id 即加班规则实体ID；insert 前手动生成雪花ID，与 MP 自增链路一致
        Long id = IdWorker.getId();
        rule.setId(id);
        baseMapper.insert(rule);

        saveSubTables(rule.getId(), reqVo, scopes, orgId, user.getTenantId(), user.getUserId(), now);
        return BaseResult.ofSuccess(rule.getId());
    }

    /**
     * 修改加班规则（默认规则适用范围不可改；单行就地更新，版本号作并发 CAS 防覆盖凭据）。
     *
     * @param reqVo 保存请求
     * @return 加班规则ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.OVERTIME_RULE, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttOvertimeRuleService.class, method = "detail", nameField = "ruleName",
            effectiveModeField = "")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> update(HrAttOvertimeRuleSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        HrAttOvertimeRule current = baseMapper.selectById(reqVo.getId());
        if (current == null || !Objects.equals(current.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        normalizeDateRules(reqVo.getDateRules(), hrAttOvertimeDateRuleService.listByRuleId(current.getId(), orgId),
                orgId, user.getTenantId());
        checkNameUnique(reqVo.getRuleName(), orgId, current.getId());
        checkQuotaRules(reqVo.getQuotas());
        Date now = new Date();

        Integer isDefault;
        if (HrAttOvertimeIsDefaultEnum.DEFAULT.getCode().equals(current.getIsDefault())) {
            // 默认规则：不可转自定义、适用范围固定全公司（不落 scope 行）
            isDefault = HrAttOvertimeIsDefaultEnum.DEFAULT.getCode();
            reqVo.setIsDefault(HrAttOvertimeIsDefaultEnum.DEFAULT.getCode());
            reqVo.setScopes(null);
        } else {
            isDefault = HrAttOvertimeIsDefaultEnum.CUSTOM.getCode();
            reqVo.setIsDefault(HrAttOvertimeIsDefaultEnum.CUSTOM.getCode());
        }
        // 范围校验：剔除非法项 + 组织归属校验 + 去重；自定义规则不允许空范围
        List<HrAttOvertimeScopeVo> scopes = normalizeScopes(reqVo.getScopes(), orgId);
        checkScopesRequired(scopes, isDefault);
        // 保存时二次冲突校验（排除自身规则）：命中则直接报错返回失败
        assertNoScopeConflict(current.getId(), orgId, scopes);

        // 版本号 CAS：打开页面时的版本号必填（@NotNull(UpdateGroup) 已声明校验），仅当仍为当前值时允许保存
        int updatedRows = baseMapper.update(null, new LambdaUpdateWrapper<HrAttOvertimeRule>()
                .eq(HrAttOvertimeRule::getId, current.getId())
                .eq(HrAttOvertimeRule::getVersionNo, reqVo.getVersionNo())
                .set(HrAttOvertimeRule::getRuleName, reqVo.getRuleName())
                .set(HrAttOvertimeRule::getOwnerUserId, reqVo.getOwnerUserId())
                .set(HrAttOvertimeRule::getIsDefault, reqVo.getIsDefault())
                // 请求未传时保留当前值（NOT NULL 列，避免被 null 覆盖）
                .set(HrAttOvertimeRule::getApplyEarliestType, reqVo.getApplyEarliestType() == null
                        ? current.getApplyEarliestType() : reqVo.getApplyEarliestType())
                .set(HrAttOvertimeRule::getApplyEarliestDays, reqVo.getApplyEarliestDays() == null
                        ? current.getApplyEarliestDays() : reqVo.getApplyEarliestDays())
                .set(HrAttOvertimeRule::getApplyLatestType, reqVo.getApplyLatestType() == null
                        ? current.getApplyLatestType() : reqVo.getApplyLatestType())
                .set(HrAttOvertimeRule::getApplyLatestDays, reqVo.getApplyLatestDays() == null
                        ? current.getApplyLatestDays() : reqVo.getApplyLatestDays())
                .set(HrAttOvertimeRule::getMaxSpanDays, reqVo.getMaxSpanDays() == null
                        ? current.getMaxSpanDays() : reqVo.getMaxSpanDays())
                .set(HrAttOvertimeRule::getMaxSpanHours, reqVo.getMaxSpanHours() == null
                        ? current.getMaxSpanHours() : reqVo.getMaxSpanHours())
                .set(HrAttOvertimeRule::getVersionNo, current.getVersionNo() + 1)
                .set(HrAttOvertimeRule::getUpdateBy, user.getUserId())
                .set(HrAttOvertimeRule::getUpdateTime, now));
        if (updatedRows == 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
        }

        // 子表整体重写（先删后插）
        rewriteSubTables(current.getId(), reqVo, scopes, orgId, user.getTenantId(), user.getUserId(), now);
        return BaseResult.ofSuccess(current.getId());
    }

    /**
     * 批量删除加班规则（全公司默认规则禁止删除）。
     *
     * @param ids 加班规则ID列表
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> remove(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_DELETE_IDS_EMPTY);
        }
        // 通过代理调用使 @HrAttLog 切面对每条删除生效
        HrAttOvertimeRuleService proxy = SpringUtil.getBean(HrAttOvertimeRuleService.class);
        for (Long id : ids) {
            proxy.removeOne(id);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除单条加班规则（全公司默认规则禁止删除）。
     *
     * @param id 加班规则ID
     * @return 操作结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.OVERTIME_RULE, action = HrAttLogActionEnum.DELETE,
            beanClass = HrAttOvertimeRuleService.class, method = "detail", nameField = "ruleName",
            effectiveModeField = "")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> removeOne(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        HrAttOvertimeRule rule = baseMapper.selectById(id);
        if (rule == null || !Objects.equals(rule.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 全公司默认规则不可删除（PRD 3.5.1）
        if (HrAttOvertimeIsDefaultEnum.DEFAULT.getCode().equals(rule.getIsDefault())) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_DEFAULT_CANNOT_DELETE);
        }
        hrAttOvertimeScopeService.removeByRuleId(id, orgId);
        List<HrAttOvertimeDateRule> dateRules = hrAttOvertimeDateRuleService.listByRuleId(id, orgId);
        // 一次性批量删除该规则下全部日期规则的固定休息时段
        hrAttOvertimeRestService.removeByDateRuleIds(
                dateRules.stream().map(HrAttOvertimeDateRule::getId).toList(), orgId);
        hrAttOvertimeDateRuleService.removeByRuleId(id, orgId);
        hrAttOvertimeQuotaService.removeByRuleId(id, orgId);
        baseMapper.deleteById(id);
        return BaseResult.ofSuccess();
    }

    /**
     * 保存前适用范围冲突预检：只校验「是否存在完全相同的声明范围」，
     * 命中时把冲突规则名称与冲突范围信息返回给前端，由前端拦截提交。
     *
     * <p>与 {@link #assertNoScopeConflict} 共用同一段判定内核
     * {@link HrAttOvertimeScopeConflictDetector}，保证预览口径与保存口径一致。
     * 默认规则不落范围行（{@code is_default=1} 时 scopes 置空），天然不参与冲突判定。</p>
     *
     * @param reqVo 预检请求
     * @return 预检结果（conflictFlag=false 表示可直接保存）
     */
    public BaseResult<HrAttOvertimeConflictRespVo> checkScopeConflict(HrAttOvertimeConflictReqVo reqVo) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        HrAttOvertimeConflictRespVo respVo = new HrAttOvertimeConflictRespVo();
        respVo.setConflictFlag(Boolean.FALSE);
        respVo.setConflictRules(new ArrayList<>());
        List<HrAttOvertimeScopeVo> selfScopes = normalizeScopes(reqVo.getScopes(), orgId);
        respVo.setSelfScopes(selfScopes);
        respVo.setConflictRules(findScopeConflicts(reqVo.getId(), orgId, selfScopes));
        respVo.setConflictFlag(CollUtil.isNotEmpty(respVo.getConflictRules()));
        return BaseResult.ofSuccess(respVo);
    }

    // ==================== 私有方法 ====================

    /**
     * 回填三类日期规则摘要与适用人群摘要。
     *
     * @param records 当前页记录
     * @param orgId   组织ID
     */
    private void fillSummary(List<HrAttOvertimeRulePageRespVo> records, Long orgId) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> ruleIds = records.stream().map(HrAttOvertimeRulePageRespVo::getId).collect(Collectors.toList());
        Map<Long, List<HrAttOvertimeDateRule>> dateRuleMap = hrAttOvertimeDateRuleService
                .listByRuleIdList(ruleIds, orgId).stream()
                .collect(Collectors.groupingBy(HrAttOvertimeDateRule::getRuleId));
        Map<Long, List<HrAttOvertimeScopeVo>> scopeMap = hrAttOvertimeScopeService
                .listVoByRuleIds(ruleIds, orgId).stream()
                .collect(Collectors.groupingBy(HrAttOvertimeScopeVo::getRuleId));
        for (HrAttOvertimeRulePageRespVo record : records) {
            List<HrAttOvertimeDateRule> dateRules = dateRuleMap.get(record.getId());
            for (HrAttOvertimeDateRule dateRule : dateRules == null ? new ArrayList<HrAttOvertimeDateRule>()
                    : dateRules) {
                String summary = buildDateRuleSummary(dateRule);
                if (HrAttOvertimeDateTypeEnum.WORKDAY.getCode().equals(dateRule.getDateType())) {
                    record.setWorkdaySummary(summary);
                } else if (HrAttOvertimeDateTypeEnum.RESTDAY.getCode().equals(dateRule.getDateType())) {
                    record.setRestdaySummary(summary);
                } else if (HrAttOvertimeDateTypeEnum.HOLIDAY.getCode().equals(dateRule.getDateType())) {
                    record.setHolidaySummary(summary);
                }
            }
            List<HrAttOvertimeScopeVo> scopes = scopeMap.get(record.getId());
            record.setScopeSummary(buildScopeSummary(record.getIsDefault(), scopes));
        }
    }

    /**
     * 构建日期规则摘要：允许状态｜计算方式｜结算方式，或「不允许」。
     *
     * @param dateRule 日期类型规则
     * @return 摘要文本
     */
    private String buildDateRuleSummary(HrAttOvertimeDateRule dateRule) {
        if (!NumberConstants.INTEGER_ONE.equals(dateRule.getAllowFlag())) {
            return "不允许";
        }
        String calcName = HrAttOvertimeCalcTypeEnum.getNameByCode(dateRule.getCalcType());
        String settleName = HrAttOvertimeSettleTypeEnum.getNameByCode(dateRule.getSettleType());
        return "允许" + "｜" + StrUtil.nullToEmpty(calcName) + "｜" + StrUtil.nullToEmpty(settleName);
    }

    /**
     * 构建适用人群摘要：默认规则显示全公司，自定义显示范围名摘要。
     *
     * @param isDefault 是否默认规则
     * @param scopes    适用范围列表（对象名称由查询时实时联查带出）
     * @return 摘要文本
     */
    private String buildScopeSummary(Integer isDefault, List<HrAttOvertimeScopeVo> scopes) {
        if (HrAttOvertimeIsDefaultEnum.DEFAULT.getCode().equals(isDefault)) {
            return "全公司";
        }
        if (CollUtil.isEmpty(scopes)) {
            return null;
        }
        List<String> names = new ArrayList<>();
        for (HrAttOvertimeScopeVo scope : scopes) {
            if (StrUtil.isNotBlank(scope.getObjectName())) {
                names.add(scope.getObjectName());
            }
        }
        if (names.isEmpty()) {
            return null;
        }
        if (names.size() <= 3) {
            return String.join("、", names);
        }
        return String.join("、", names.subList(0, 3)) + "等" + names.size() + "个";
    }

    /**
     * 规范化本次待保存的适用范围：剔除非法项 + 组织归属校验 + 按（对象类型+对象ID）去重。
     *
     * <p>处理口径：
     * <ul>
     *   <li>{@code objectId} 为 null 的行直接跳过（不落库、不报错），避免前端偶发脏数据阻断整个保存；</li>
     *   <li>部门行校验部门存在且属于当前组织、人员行校验员工档案存在且属于当前组织，
     *       跨组织或不存在直接报错（不复用「申请必填参数缺失」这类申请侧错误码）；</li>
     *   <li>同一规则内 (objectType, objectId) 重复时<b>去重</b>而非报错：唯一索引
     *       {@code uk_ten_org_rule_object} 本就会拦下重复行，报错只会把用户的正常保存变成
     *       DuplicateKeyException 裸异常，而重复声明在语义上与声明一次完全等价。</li>
     * </ul>
     *
     * @param scopes 前端传入的适用范围列表，可为空
     * @param orgId  组织ID
     * @return 去重且校验通过的适用范围列表
     */
    private List<HrAttOvertimeScopeVo> normalizeScopes(List<HrAttOvertimeScopeReqVo> scopes, Long orgId) {
        List<HrAttOvertimeScopeVo> result = new ArrayList<>();
        if (CollUtil.isEmpty(scopes)) {
            return result;
        }
        Set<String> seenKeys = new HashSet<>();
        Set<Long> deptIds = new HashSet<>();
        Set<Long> employeeIds = new HashSet<>();
        for (HrAttOvertimeScopeReqVo scopeReq : scopes) {
            if (scopeReq == null || scopeReq.getObjectType() == null || scopeReq.getObjectId() == null) {
                // 非法项（含 objectId 为空）直接跳过，不落库、不报错
                continue;
            }
            String key = scopeReq.getObjectType() + "#" + scopeReq.getObjectId();
            if (!seenKeys.add(key)) {
                continue;
            }
            if (HrAttOvertimeScopeObjectTypeEnum.DEPT.getCode().equals(scopeReq.getObjectType())) {
                deptIds.add(scopeReq.getObjectId());
            } else {
                employeeIds.add(scopeReq.getObjectId());
            }
            HrAttOvertimeScopeVo scopeVo = new HrAttOvertimeScopeVo();
            scopeVo.setObjectType(scopeReq.getObjectType());
            scopeVo.setObjectId(scopeReq.getObjectId());
            result.add(scopeVo);
        }
        if (!deptIds.isEmpty() && !hrAttOvertimeScopeService.allDeptInOrg(orgId, deptIds)) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_SCOPE_OBJECT_INVALID, "部门");
        }
        if (!employeeIds.isEmpty() && !hrAttOvertimeScopeService.allEmployeeInOrg(orgId, employeeIds)) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_SCOPE_OBJECT_INVALID, "人员");
        }
        fillScopeNames(result, orgId);
        return result;
    }

    /**
     * 实时回填本次待保存范围的对象名称（不落库，仅供预检响应展示）。
     *
     * @param scopes 待回填的适用范围列表
     * @param orgId  组织ID
     */
    private void fillScopeNames(List<HrAttOvertimeScopeVo> scopes, Long orgId) {
        if (CollUtil.isEmpty(scopes)) {
            return;
        }
        Map<String, String> nameByKey = new HashMap<>();
        for (HrAttOvertimeScopeVo row : hrAttOvertimeScopeService.listVoByObjects(orgId, scopes)) {
            String key = HrAttOvertimeScopeConflictDetector.buildKey(row);
            if (key != null) {
                nameByKey.put(key, row.getObjectName());
            }
        }
        for (HrAttOvertimeScopeVo scope : scopes) {
            scope.setObjectName(nameByKey.get(HrAttOvertimeScopeConflictDetector.buildKey(scope)));
        }
    }

    /**
     * 自定义规则不允许配置空范围（否则规则永不命中，属「配了却没生效」的静默失败）。
     * 默认规则适用范围固定全公司、不落范围行，不受此限制。
     *
     * @param scopes    规范化后的适用范围列表
     * @param isDefault 是否默认规则
     */
    private void checkScopesRequired(List<HrAttOvertimeScopeVo> scopes, Integer isDefault) {
        if (HrAttOvertimeIsDefaultEnum.DEFAULT.getCode().equals(isDefault)) {
            return;
        }
        if (CollUtil.isEmpty(scopes)) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_SCOPE_REQUIRED);
        }
    }

    /**
     * 查找与本次待保存范围「完全相同声明范围」的其他加班规则（保存前预检与保存时拦截共用）。
     *
     * @param selfRuleId 本次保存的加班规则ID；新增传 null 表示不排除
     * @param orgId      组织ID
     * @param selfScopes 本次待保存的适用范围
     * @return 冲突规则列表（无冲突返回空列表）
     */
    private List<HrAttOvertimeConflictRuleVo> findScopeConflicts(Long selfRuleId, Long orgId,
                                                                 List<HrAttOvertimeScopeVo> selfScopes) {
        List<HrAttOvertimeConflictRuleVo> conflictRules = new ArrayList<>();
        Set<String> selfKeys = HrAttOvertimeScopeConflictDetector.buildKeys(selfScopes);
        if (selfKeys.isEmpty()) {
            return conflictRules;
        }
        List<HrAttOvertimeRule> candidates = baseMapper.selectList(new LambdaQueryWrapper<HrAttOvertimeRule>()
                .eq(HrAttOvertimeRule::getOrgId, orgId)
                .eq(HrAttOvertimeRule::getIsDefault, HrAttOvertimeIsDefaultEnum.CUSTOM.getCode()));
        if (CollUtil.isEmpty(candidates)) {
            return conflictRules;
        }
        Map<Long, String> nameByRuleId = candidates.stream()
                .collect(Collectors.toMap(HrAttOvertimeRule::getId, rule -> StrUtil.nullToEmpty(rule.getRuleName())));
        List<Long> candidateIds = candidates.stream()
                .filter(rule -> selfRuleId == null || !Objects.equals(rule.getId(), selfRuleId))
                .map(HrAttOvertimeRule::getId)
                .toList();
        if (candidateIds.isEmpty()) {
            return conflictRules;
        }
        Map<Long, List<HrAttOvertimeScopeVo>> sameScopeMap = HrAttOvertimeScopeConflictDetector
                .groupSameScopes(hrAttOvertimeScopeService.listVoByRuleIds(candidateIds, orgId), selfKeys);
        for (Map.Entry<Long, List<HrAttOvertimeScopeVo>> entry : sameScopeMap.entrySet()) {
            HrAttOvertimeConflictRuleVo conflictVo = new HrAttOvertimeConflictRuleVo();
            conflictVo.setRuleId(entry.getKey());
            conflictVo.setRuleName(nameByRuleId.get(entry.getKey()));
            conflictVo.setConflictScopes(entry.getValue());
            conflictRules.add(conflictVo);
        }
        return conflictRules;
    }

    /**
     * 保存/编辑时的适用范围冲突拦截：与预检共用判定内核，命中直接报错返回失败。
     *
     * @param selfRuleId 本次保存的加班规则ID；新增传 null 表示不排除
     * @param orgId      组织ID
     * @param selfScopes 本次待保存的适用范围
     */
    private void assertNoScopeConflict(Long selfRuleId, Long orgId, List<HrAttOvertimeScopeVo> selfScopes) {
        List<HrAttOvertimeConflictRuleVo> conflictRules = findScopeConflicts(selfRuleId, orgId, selfScopes);
        if (CollUtil.isEmpty(conflictRules)) {
            return;
        }
        List<String> names = new ArrayList<>();
        for (HrAttOvertimeConflictRuleVo conflictRule : conflictRules) {
            names.add(conflictRule.getRuleName());
        }
        throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_SCOPE_CONFLICT, String.join("、", names));
    }

    /**
     * 名称唯一性校验（组织内）。
     *
     * @param ruleName  规则名称
     * @param orgId     组织ID
     * @param excludeId 排除的主键ID，可为null
     */
    private void checkNameUnique(String ruleName, Long orgId, Long excludeId) {
        if (baseMapper.countByName(orgId, ruleName, excludeId) > 0) {
            throw new ServiceException(HrErrorCode.HR_DATA_ALREADY_EXISTS);
        }
    }

    /** 保存前统一校验；旧调用方修改时未传单位，保留对应日期类型原单位。 */
    private void normalizeDateRules(List<HrAttOvertimeDateRuleReqVo> rules,
                                    List<HrAttOvertimeDateRule> existing, Long orgId, Long tenantId) {
        if (rules == null || rules.size() != 3) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
        }
        Map<Integer, Integer> oldUnits = existing.stream().collect(Collectors.toMap(
                HrAttOvertimeDateRule::getDateType, rule -> rule.getDurationUnit() == null ? 3 : rule.getDurationUnit()));
        List<Long> referenceIds = rules.stream().filter(Objects::nonNull).map(HrAttOvertimeDateRuleReqVo::getCompLeaveTypeId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        Map<Long, HrAttLeaveType> leaveTypes = leaveTypeService.lockReferenceTypes(tenantId, orgId, referenceIds);
        if (leaveTypes.size() != referenceIds.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
        }
        Set<Integer> dateTypes = new HashSet<>();
        for (HrAttOvertimeDateRuleReqVo rule : rules) {
            if (rule == null || rule.getDateType() == null || !List.of(1, 2, 3).contains(rule.getDateType())
                    || !dateTypes.add(rule.getDateType()) || rule.getAllowFlag() == null
                    || !List.of(0, 1).contains(rule.getAllowFlag())) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
            }
            if (rule.getDurationUnit() == null) {
                rule.setDurationUnit(oldUnits.getOrDefault(rule.getDateType(), 3));
            }
            if (!List.of(1, 3).contains(rule.getDurationUnit())) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
            }
            if (Objects.equals(rule.getAllowFlag(), 0)) {
                continue;
            }
            if (rule.getRoundMode() == null || !List.of(1, 2, 3).contains(rule.getRoundMode())
                    || rule.getDayHours() == null || rule.getDayHours().compareTo(BigDecimal.ONE) < 0
                    || rule.getDayHours().compareTo(BigDecimal.valueOf(24)) > 0
                    || rule.getDayHours().remainder(new BigDecimal("0.5")).signum() != 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
            }
            if (Objects.equals(rule.getSettleType(), 2) || Objects.equals(rule.getSettleType(), 3)) {
                BigDecimal ratio = rule.getCompRatio();
                if (ratio == null || ratio.compareTo(new BigDecimal("0.10")) < 0
                        || ratio.compareTo(new BigDecimal("5.00")) > 0 || ratio.stripTrailingZeros().scale() > 2
                        || !JHLongUtil.isNotNullOrZero(rule.getCompLeaveTypeId())) {
                    throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
                }
                HrAttLeaveType leaveType = leaveTypes.get(rule.getCompLeaveTypeId());
                if (leaveType == null || !Objects.equals(leaveType.getTemplateType(), 5)
                        || !Objects.equals(leaveType.getLimitFlag(), 1)
                        || !Objects.equals(leaveType.getStatus(), EnableDisableEnum.ENABLE.getValue())) {
                    throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
                }
            }
        }
    }

    /**
     * 校验加班额度规则：同一累计周期内各条规则的日期类型集合两两不得重叠（PRD 3.5.5.3，应用层阻断）。
     *
     * @param quotas 额度规则列表，可为空
     */
    private void checkQuotaRules(List<HrAttOvertimeQuotaReqVo> quotas) {
        if (CollUtil.isEmpty(quotas)) {
            return;
        }
        Map<Integer, List<HrAttOvertimeQuotaReqVo>> byPeriod = quotas.stream()
                .collect(Collectors.groupingBy(HrAttOvertimeQuotaReqVo::getPeriod));
        for (Map.Entry<Integer, List<HrAttOvertimeQuotaReqVo>> entry : byPeriod.entrySet()) {
            List<HrAttOvertimeQuotaReqVo> periodGroup = entry.getValue();
            if (periodGroup.size() < 2) {
                continue;
            }
            for (int i = 0; i < periodGroup.size(); i++) {
                Set<Integer> left = parseDateTypes(periodGroup.get(i).getDateType());
                for (int j = i + 1; j < periodGroup.size(); j++) {
                    Set<Integer> right = parseDateTypes(periodGroup.get(j).getDateType());
                    if (CollUtil.intersection(left, right).size() > 0) {
                        throw new ServiceException(HrErrorCode.HR_ATT_OT_QUOTA_PERIOD_OVERLAP);
                    }
                }
            }
        }
    }

    /**
     * 解析逗号分隔的日期类型字符串为集合（如 "1,2" → {1, 2}）。
     *
     * @param dateType 日期类型字符串
     * @return 日期类型集合
     */
    private Set<Integer> parseDateTypes(String dateType) {
        Set<Integer> types = new HashSet<>();
        if (StrUtil.isBlank(dateType)) {
            return types;
        }
        for (String item : dateType.split(",")) {
            types.add(Integer.valueOf(item.trim()));
        }
        return types;
    }

    /**
     * 批量保存全部子表（默认规则的适用范围已在上游置空，传入的 scopes 为空集合）。
     *
     * @param ruleId   加班规则ID
     * @param reqVo    保存请求
     * @param scopes   已完成校验与去重的适用范围（默认规则为空集合）
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @param userId   操作人ID
     * @param now      当前时间
     */
    private void saveSubTables(Long ruleId, HrAttOvertimeRuleSaveReqVo reqVo, List<HrAttOvertimeScopeVo> scopes,
                               Long orgId, Long tenantId, Long userId, Date now) {
        // 范围行落库：object_name 已移除，只落 object_type + object_id（人员行存员工档案ID）
        // 自定义 XML 批量插入不走 MP 的 IdType.ASSIGN_ID 填充链路，主键在此显式生成
        List<HrAttOvertimeScope> scopeList = new ArrayList<>();
        for (HrAttOvertimeScopeVo scopeVo : scopes) {
            HrAttOvertimeScope scope = new HrAttOvertimeScope();
            scope.setId(IdWorker.getId());
            scope.setObjectType(scopeVo.getObjectType());
            scope.setObjectId(scopeVo.getObjectId());
            scope.setRuleId(ruleId);
            scope.setCreateBy(userId);
            scope.setCreateTime(now);
            scope.setOrgId(orgId);
            scope.setTenantId(tenantId);
            scopeList.add(scope);
        }
        hrAttOvertimeScopeService.insertBatch(scopeList);

        if (CollUtil.isNotEmpty(reqVo.getDateRules())) {
            for (HrAttOvertimeDateRuleReqVo dateRuleReq : reqVo.getDateRules()) {
                HrAttOvertimeDateRule dateRule = new HrAttOvertimeDateRule();
                BeanUtil.copyProperties(dateRuleReq, dateRule);
                dateRule.setRuleId(ruleId);
                dateRule.setCreateBy(userId);
                dateRule.setCreateTime(now);
                dateRule.setUpdateBy(userId);
                dateRule.setUpdateTime(now);
                dateRule.setOrgId(orgId);
                dateRule.setTenantId(tenantId);
                hrAttOvertimeDateRuleService.save(dateRule);
                // 固定休息时段挂在日期规则下，仅扣除方式为固定休息时段时落库
                if (CollUtil.isNotEmpty(dateRuleReq.getRests())
                        && HrAttOvertimeRestDeductTypeEnum.FIXED_REST.getCode().equals(dateRuleReq.getRestDeductType())) {
                    for (HrAttOvertimeRestReqVo restReq : dateRuleReq.getRests()) {
                        HrAttOvertimeRest rest = new HrAttOvertimeRest();
                        BeanUtil.copyProperties(restReq, rest);
                        rest.setDateRuleId(dateRule.getId());
                        rest.setCreateBy(userId);
                        rest.setCreateTime(now);
                        rest.setOrgId(orgId);
                        rest.setTenantId(tenantId);
                        hrAttOvertimeRestService.save(rest);
                    }
                }
            }
        }

        if (CollUtil.isNotEmpty(reqVo.getQuotas())) {
            for (HrAttOvertimeQuotaReqVo quotaReq : reqVo.getQuotas()) {
                HrAttOvertimeQuota quota = new HrAttOvertimeQuota();
                BeanUtil.copyProperties(quotaReq, quota);
                quota.setRuleId(ruleId);
                quota.setCreateBy(userId);
                quota.setCreateTime(now);
                quota.setOrgId(orgId);
                quota.setTenantId(tenantId);
                hrAttOvertimeQuotaService.save(quota);
            }
        }
    }

    /**
     * 整体重写子表（先删后插），修改加班规则时确保旧子表数据不残留。
     *
     * @param ruleId   加班规则ID
     * @param reqVo    保存请求
     * @param scopes   已完成校验与去重的适用范围（默认规则为空集合）
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @param userId   操作人ID
     * @param now      当前时间
     */
    private void rewriteSubTables(Long ruleId, HrAttOvertimeRuleSaveReqVo reqVo, List<HrAttOvertimeScopeVo> scopes,
                                  Long orgId, Long tenantId, Long userId, Date now) {
        hrAttOvertimeScopeService.removeByRuleId(ruleId, orgId);
        List<HrAttOvertimeDateRule> dateRules = hrAttOvertimeDateRuleService.listByRuleId(ruleId, orgId);
        for (HrAttOvertimeDateRule dateRule : dateRules) {
            hrAttOvertimeRestService.removeByDateRuleId(dateRule.getId(), orgId);
        }
        hrAttOvertimeDateRuleService.removeByRuleId(ruleId, orgId);
        hrAttOvertimeQuotaService.removeByRuleId(ruleId, orgId);
        saveSubTables(ruleId, reqVo, scopes, orgId, tenantId, userId, now);
    }

}
