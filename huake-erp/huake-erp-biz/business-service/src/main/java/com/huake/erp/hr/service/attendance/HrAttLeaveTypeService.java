package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.annotation.attendance.HrAttLog;
import com.huake.erp.hr.dao.attendance.HrAttLeaveTypeMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantLadder;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantRule;
import com.huake.erp.hr.entity.attendance.HrAttLeavePrenatalRule;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeCond;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeGroup;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.enums.attendance.HrAttGrantQtyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveDurationUnitEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveScopeTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveTemplateTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.util.attendance.HrAttSortUtil;
import com.huake.erp.hr.vo.req.HrEnableOrDisableReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveGrantLadderReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveGrantRuleReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeavePrenatalRuleReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveScopeCondReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveScopeGroupReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveTypePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveTypeSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveTypeDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveTypePageRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.GenderTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 行政考勤假期类型服务（模板矩阵约束 + 单行 CAS 更新；阶梯边界/条件组重复等在保存前校验，折算逻辑见发放计算）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Slf4j
@Service
public class HrAttLeaveTypeService extends ServiceImpl<HrAttLeaveTypeMapper, HrAttLeaveType> {

    /**
     * 发放阶梯单行数量上限（按请假时长单位的显示数值，PRD 3.4.7.2）
     */
    private static final int LADDER_QTY_MAX = 9999;

    /**
     * 请假单位换算关系下限（小时，PRD 3.4.4）
     */
    private static final BigDecimal UNIT_HOURS_MIN = new BigDecimal("0.5");
    /**
     * 请假单位换算关系上限（小时）
     */
    private static final BigDecimal UNIT_HOURS_MAX = new BigDecimal("24");
    /**
     * 请假单位换算关系步长（小时：必须为 0.5 小时的正整数倍）
     */
    private static final BigDecimal UNIT_HOURS_STEP = new BigDecimal("0.5");

    /**
     * 分页排序字段白名单（sortKey），需与 HrAttLeaveTypeMapper.xml 的排序分支保持一致。
     */
    private static final Set<String> PAGE_SORT_KEYS = Set.of("updateTime", "leaveName");

    @Resource
    private HrAttLeaveScopeGroupService hrAttLeaveScopeGroupService;
    @Resource
    private HrAttLeaveScopeCondService hrAttLeaveScopeCondService;
    @Resource
    private HrAttLeaveGrantRuleService hrAttLeaveGrantRuleService;
    @Resource
    private HrAttLeaveGrantLadderService hrAttLeaveGrantLadderService;
    @Resource
    private HrAttLeavePrenatalRuleService hrAttLeavePrenatalRuleService;

    /**
     * 按模板类型查询假期下拉列表（id=假期ID，value=假期名称）。
     *
     * @param templateType 假期模板类型：1普通假 2年假 3产假 4产检假 5调休假
     * @return 下拉列表
     */
    public List<DownListVo> downListByTemplateType(Integer templateType) {
        return baseMapper.selectDownListByTemplateType(SecurityUtil.getSimpleUser().getOrgId(), templateType);
    }

    /**
     * 分页查询假期类型列表。
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<HrAttLeaveTypePageRespVo>> page(HrAttLeaveTypePageReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(user.getOrgId());
        // 排序字段白名单过滤：非法 sortKey 不进入 SQL，由 Mapper XML 回落默认排序
        reqVo.setSorts(HrAttSortUtil.filterSorts(reqVo.getSorts(), PAGE_SORT_KEYS));
        Page<HrAttLeaveTypePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttLeaveTypePageRespVo> result = baseMapper.selectLeavePage(page, reqVo);
        // 回填枚举名称（静态字典，无数据库访问）
        for (HrAttLeaveTypePageRespVo record : result.getRecords()) {
            record.setTemplateTypeName(HrAttLeaveTemplateTypeEnum.getNameByCode(record.getTemplateType()));
            record.setDurationUnitName(HrAttLeaveDurationUnitEnum.getNameByCode(record.getDurationUnit()));
            record.setStatusName(EnableDisableEnum.getDesc(record.getStatus()));
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询假期类型详情（含全部子表）。
     *
     * @param id 假期类型ID
     * @return 详情
     */
    public BaseResult<HrAttLeaveTypeDetailRespVo> detail(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttLeaveType leaveType = baseMapper.selectById(id);
        if (leaveType == null || !Objects.equals(leaveType.getOrgId(), user.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        HrAttLeaveTypeDetailRespVo respVo = new HrAttLeaveTypeDetailRespVo();
        BeanUtil.copyProperties(leaveType, respVo);
        Long orgId = user.getOrgId();

        // 适用人员条件组（组间或、组内且）；条件明细按 group+type 聚合为多选条件回显
        List<HrAttLeaveTypeDetailRespVo.HrAttLeaveScopeGroupRespVo> scopeGroups = new ArrayList<>();
        List<HrAttLeaveScopeGroup> groups = hrAttLeaveScopeGroupService.listByLeaveTypeId(id, orgId);
        if (CollUtil.isNotEmpty(groups)) {
            List<HrAttLeaveScopeCond> conds = hrAttLeaveScopeCondService.listByLeaveTypeId(id, orgId);
            for (HrAttLeaveScopeGroup group : groups) {
                HrAttLeaveTypeDetailRespVo.HrAttLeaveScopeGroupRespVo groupVo =
                        new HrAttLeaveTypeDetailRespVo.HrAttLeaveScopeGroupRespVo();
                groupVo.setGroupNo(group.getGroupNo());
                // 组内按 condType 分组聚合：同类型多行合并为一个多选条件
                Map<Integer, List<HrAttLeaveScopeCond>> condsByType = conds.stream()
                        .filter(cond -> Objects.equals(cond.getGroupId(), group.getId()))
                        .collect(Collectors.groupingBy(HrAttLeaveScopeCond::getCondType,
                                java.util.TreeMap::new, Collectors.toList()));
                List<HrAttLeaveTypeDetailRespVo.HrAttLeaveScopeCondRespVo> condVos = new ArrayList<>();
                for (Map.Entry<Integer, List<HrAttLeaveScopeCond>> entry : condsByType.entrySet()) {
                    HrAttLeaveTypeDetailRespVo.HrAttLeaveScopeCondRespVo condVo =
                            new HrAttLeaveTypeDetailRespVo.HrAttLeaveScopeCondRespVo();
                    condVo.setCondType(entry.getKey());
                    condVo.setValues(buildCondValues(entry.getKey(),
                            entry.getValue().stream().map(HrAttLeaveScopeCond::getCondValue)
                                    .collect(Collectors.toList()), orgId));
                    condVos.add(condVo);
                }
                groupVo.setConds(condVos);
                scopeGroups.add(groupVo);
            }
        }
        respVo.setScopeGroups(scopeGroups);

        // 发放规则（1:1，含阶梯）
        HrAttLeaveGrantRule grantRule = hrAttLeaveGrantRuleService.listByLeaveTypeId(id, orgId).stream()
                .findFirst().orElse(null);
        if (grantRule != null) {
            HrAttLeaveTypeDetailRespVo.HrAttLeaveGrantRuleRespVo ruleVo =
                    new HrAttLeaveTypeDetailRespVo.HrAttLeaveGrantRuleRespVo();
            BeanUtil.copyProperties(grantRule, ruleVo);
            List<HrAttLeaveTypeDetailRespVo.HrAttLeaveGrantLadderRespVo> ladders = new ArrayList<>();
            for (HrAttLeaveGrantLadder ladder : hrAttLeaveGrantLadderService.listByRuleId(grantRule.getId(), orgId)) {
                HrAttLeaveTypeDetailRespVo.HrAttLeaveGrantLadderRespVo ladderVo =
                        new HrAttLeaveTypeDetailRespVo.HrAttLeaveGrantLadderRespVo();
                BeanUtil.copyProperties(ladder, ladderVo);
                ladders.add(ladderVo);
            }
            ruleVo.setLadders(ladders);
            respVo.setGrantRule(ruleVo);
        }

        // 产假 6 固定项随主表返回（BeanUtil.copyProperties 已带出）；产检假月份规则如下
        respVo.setPrenatalRules(new ArrayList<>());
        for (HrAttLeavePrenatalRule rule : hrAttLeavePrenatalRuleService.listByLeaveTypeId(id, orgId)) {
            HrAttLeaveTypeDetailRespVo.HrAttLeavePrenatalRuleRespVo ruleVo =
                    new HrAttLeaveTypeDetailRespVo.HrAttLeavePrenatalRuleRespVo();
            BeanUtil.copyProperties(rule, ruleVo);
            respVo.getPrenatalRules().add(ruleVo);
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 查询假期类型实体（操作日志切面取快照用）。
     *
     * @param id 假期类型ID
     * @return 实体
     */
    public HrAttLeaveType getById(Long id) {
        return baseMapper.selectById(id);
    }

    /**
     * 新增假期类型（新增后立即启用）。
     *
     * @param reqVo 保存请求
     * @return 假期类型ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.LEAVE_TYPE, action = HrAttLogActionEnum.ADD,
            beanClass = HrAttLeaveTypeService.class, method = "detail", nameField = "leaveName",
            effectiveModeField = "")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(HrAttLeaveTypeSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        checkNameUnique(reqVo.getLeaveName(), orgId, null);
        checkTemplateMatrix(reqVo.getTemplateType(), reqVo.getLimitFlag(), reqVo.getGrantRule());
        checkSpecialUnique(reqVo.getTemplateType(), orgId, null, reqVo.getLeaveName());
        checkScopeType(reqVo);
        checkScopeGroups(reqVo.getScopeGroups());
        checkUnitHours(reqVo.getUnitHours());
        checkSingleDuration(reqVo);
        checkGrantLadders(reqVo.getGrantRule());
        checkPrenatalRules(reqVo);

        HrAttLeaveType leaveType = new HrAttLeaveType();
        BeanUtil.copyProperties(reqVo, leaveType);
        // 非调休假模板清空调休假有效期（PRD 3.4.11：仅调休假使用，避免其他模板残留）
        leaveType.setCompValidMonths(trimCompValidMonths(reqVo.getTemplateType(), reqVo.getCompValidMonths()));
        leaveType.setStatus(EnableDisableEnum.ENABLE.getValue());
        leaveType.setVersionNo(NumberConstants.INTEGER_ONE);
        leaveType.setOrgId(orgId);
        leaveType.setTenantId(user.getTenantId());
        Date now = new Date();
        leaveType.setCreateBy(user.getUserId());
        leaveType.setCreateTime(now);
        leaveType.setUpdateBy(user.getUserId());
        leaveType.setUpdateTime(now);
        // id 即假期类型实体ID；insert 前手动生成雪花ID，与 MP 自增链路一致
        Long id = IdWorker.getId();
        leaveType.setId(id);
        try {
            baseMapper.insert(leaveType);
        } catch (DuplicateKeyException e) {
            // 并发最后防线：同组织同类型已启用记录同时新增时撞唯一索引（PRD 3.4.14 并发只允许一个成功）
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TYPE_DUPLICATE_ENABLED,
                    HrAttLeaveTemplateTypeEnum.getNameByCode(reqVo.getTemplateType()), reqVo.getLeaveName());
        }

        saveSubTables(leaveType.getId(), reqVo, orgId, user.getTenantId(), user.getUserId(), now);
        log.info("假期类型新增完成，leaveTypeId={}", leaveType.getId());
        return BaseResult.ofSuccess(leaveType.getId());
    }

    /**
     * 修改假期类型（模板类型不可改；单行就地更新，版本号作并发 CAS 防覆盖凭据）。
     *
     * @param reqVo 保存请求
     * @return 假期类型ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.LEAVE_TYPE, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttLeaveTypeService.class, method = "detail", nameField = "leaveName",
            effectiveModeField = "")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> update(HrAttLeaveTypeSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        HrAttLeaveType current = baseMapper.selectById(reqVo.getId());
        if (current == null || !Objects.equals(current.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 模板类型保存后不可修改（PRD 3.4.4.3）：不支持改名或改限额转换为其他模板类型
        if (!Objects.equals(current.getTemplateType(), reqVo.getTemplateType())) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TEMPLATE_TYPE_IMMUTABLE);
        }
        checkNameUnique(reqVo.getLeaveName(), orgId, current.getId());
        checkTemplateMatrix(reqVo.getTemplateType(), reqVo.getLimitFlag(), reqVo.getGrantRule());
        checkScopeType(reqVo);
        checkScopeGroups(reqVo.getScopeGroups());
        checkUnitHours(reqVo.getUnitHours());
        checkSingleDuration(reqVo);
        checkGrantLadders(reqVo.getGrantRule());
        checkPrenatalRules(reqVo);
        Date now = new Date();

        // 版本号 CAS：打开页面时的版本号必填，仅当仍为当前值时允许保存（并发后到者此处失败）
        if (reqVo.getVersionNo() == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        int updatedRows = baseMapper.update(null, new LambdaUpdateWrapper<HrAttLeaveType>()
                .eq(HrAttLeaveType::getId, current.getId())
                .eq(HrAttLeaveType::getVersionNo, reqVo.getVersionNo())
                .set(HrAttLeaveType::getLeaveName, reqVo.getLeaveName())
                .set(HrAttLeaveType::getScopeType, reqVo.getScopeType())
                .set(HrAttLeaveType::getTemplateType, reqVo.getTemplateType())
                .set(HrAttLeaveType::getDurationUnit, reqVo.getDurationUnit())
                .set(HrAttLeaveType::getUnitHours, reqVo.getUnitHours())
                .set(HrAttLeaveType::getLimitFlag, reqVo.getLimitFlag())
                .set(HrAttLeaveType::getPaidFlag, reqVo.getPaidFlag())
                .set(HrAttLeaveType::getProofRequired, reqVo.getProofRequired())
                .set(HrAttLeaveType::getCountDateType, reqVo.getCountDateType())
                .set(HrAttLeaveType::getMinDurationMode, reqVo.getMinDurationMode())
                .set(HrAttLeaveType::getMinDuration, reqVo.getMinDuration())
                .set(HrAttLeaveType::getMaxDurationMode, reqVo.getMaxDurationMode())
                .set(HrAttLeaveType::getMaxDuration, reqVo.getMaxDuration())
                .set(HrAttLeaveType::getCumulativeLimitFlag, reqVo.getCumulativeLimitFlag())
                .set(HrAttLeaveType::getCumulativePeriod, reqVo.getCumulativePeriod())
                .set(HrAttLeaveType::getCumulativeDays, reqVo.getCumulativeDays())
                .set(HrAttLeaveType::getSubmitLimitType, reqVo.getSubmitLimitType())
                .set(HrAttLeaveType::getSubmitLimitDays, reqVo.getSubmitLimitDays())
                .set(HrAttLeaveType::getQualification, reqVo.getQualification())
                // 非调休假模板清空调休假有效期（PRD 3.4.11：仅调休假使用）
                .set(HrAttLeaveType::getCompValidMonths,
                        trimCompValidMonths(reqVo.getTemplateType(), reqVo.getCompValidMonths()))
                // 产假固定项：请求未传时保留当前值（NOT NULL 列，避免被 null 覆盖）
                .set(HrAttLeaveType::getMaternityBaseDays, reqVo.getMaternityBaseDays() == null
                        ? current.getMaternityBaseDays() : reqVo.getMaternityBaseDays())
                .set(HrAttLeaveType::getMaternityPreBirthDays, reqVo.getMaternityPreBirthDays() == null
                        ? current.getMaternityPreBirthDays() : reqVo.getMaternityPreBirthDays())
                .set(HrAttLeaveType::getMaternityMiscLt4Days, reqVo.getMaternityMiscLt4Days() == null
                        ? current.getMaternityMiscLt4Days() : reqVo.getMaternityMiscLt4Days())
                .set(HrAttLeaveType::getMaternityMiscGe4Days, reqVo.getMaternityMiscGe4Days() == null
                        ? current.getMaternityMiscGe4Days() : reqVo.getMaternityMiscGe4Days())
                .set(HrAttLeaveType::getMaternityDystociaDays, reqVo.getMaternityDystociaDays() == null
                        ? current.getMaternityDystociaDays() : reqVo.getMaternityDystociaDays())
                .set(HrAttLeaveType::getMaternityMultipleDays, reqVo.getMaternityMultipleDays() == null
                        ? current.getMaternityMultipleDays() : reqVo.getMaternityMultipleDays())
                .set(HrAttLeaveType::getVersionNo, current.getVersionNo() + 1)
                .set(HrAttLeaveType::getUpdateBy, user.getUserId())
                .set(HrAttLeaveType::getUpdateTime, now));
        if (updatedRows == 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
        }

        // 子表整体重写（先删后插）
        rewriteSubTables(current.getId(), reqVo, orgId, user.getTenantId(), user.getUserId(), now);
        log.info("假期类型修改完成，leaveTypeId={}", current.getId());
        return BaseResult.ofSuccess(current.getId());
    }

    /**
     * 批量启用/停用假期类型。
     *
     * @param reqVo 请求（idList + status：0=启用 1=停用）
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> enableOrDisable(HrEnableOrDisableReqVo reqVo) {
        if (reqVo.getIdList() == null || reqVo.getIdList().isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_DELETE_IDS_EMPTY);
        }
        // 通过代理调用单条方法，使状态日志切面生效，并复用外层整批事务。
        HrAttLeaveTypeService proxy = SpringUtil.getBean(HrAttLeaveTypeService.class);
        for (Long id : reqVo.getIdList().stream().distinct().toList()) {
            proxy.changeStatus(id, reqVo.getStatus());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 批量删除假期类型（启用中禁止删除；物理删除记录与子表）。
     *
     * @param ids 假期类型ID列表
     * @return 操作结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> remove(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException(HrErrorCode.HR_ATT_DELETE_IDS_EMPTY);
        }
        if (ids.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        List<Long> typeIds = ids.stream().distinct().sorted().toList();
        Map<Long, HrAttLeaveType> types = baseMapper.lockReferences(tenantId, orgId, typeIds, true).stream()
                .collect(Collectors.toMap(HrAttLeaveType::getId, type -> type));
        if (types.size() != typeIds.size()) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        if (types.values().stream().anyMatch(type -> Objects.equals(type.getStatus(), EnableDisableEnum.ENABLE.getValue()))) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TYPE_DELETE_ENABLED);
        }
        Long referencedId = baseMapper.selectHistoricalReference(tenantId, orgId, typeIds);
        if (referencedId == null) {
            referencedId = baseMapper.selectOvertimeSnapshotReference(tenantId, orgId, typeIds);
        }
        if (referencedId != null) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TYPE_DELETE_REFERENCED, types.get(referencedId).getLeaveName());
        }
        referencedId = baseMapper.selectOvertimeRuleReference(tenantId, orgId, typeIds);
        if (referencedId != null) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TYPE_DELETE_OVERTIME_RULE, types.get(referencedId).getLeaveName());
        }
        // 通过代理调用使 @HrAttLog 切面对每条删除生效
        HrAttLeaveTypeService proxy = SpringUtil.getBean(HrAttLeaveTypeService.class);
        for (Long id : typeIds) {
            proxy.removeOne(id);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除已由批量入口锁定并通过引用检查的假期类型。
     *
     * @param id 假期类型ID
     * @return 操作结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.LEAVE_TYPE, action = HrAttLogActionEnum.DELETE,
            beanClass = HrAttLeaveTypeService.class, method = "detail", nameField = "leaveName",
            effectiveModeField = "")
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public BaseResult<Void> removeOne(Long id) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        hrAttLeaveScopeCondService.removeByLeaveTypeId(id, orgId);
        hrAttLeaveScopeGroupService.removeByLeaveTypeId(id, orgId);
        HrAttLeaveGrantRule grantRule = hrAttLeaveGrantRuleService.listByLeaveTypeId(id, orgId).stream()
                .findFirst().orElse(null);
        if (grantRule != null) {
            hrAttLeaveGrantLadderService.removeByRuleId(grantRule.getId(), orgId);
        }
        hrAttLeaveGrantRuleService.removeByLeaveTypeId(id, orgId);
        hrAttLeavePrenatalRuleService.removeByLeaveTypeId(id, orgId);
        baseMapper.deleteById(id);
        return BaseResult.ofSuccess();
    }

    /** 写入引用前读取并共享锁定假期主档，调用方持有事务。 */
    Map<Long, HrAttLeaveType> lockReferenceTypes(Long tenantId, Long orgId, Collection<Long> ids) {
        List<Long> typeIds = ids.stream().filter(id -> id != null && id != 0).distinct().sorted().toList();
        if (typeIds.isEmpty()) {
            return Map.of();
        }
        return baseMapper.lockReferences(tenantId, orgId, typeIds, false).stream()
                .collect(Collectors.toMap(HrAttLeaveType::getId, type -> type));
    }

    HrAttLeaveType lockReferenceType(Long tenantId, Long orgId, Long id) {
        if (id == null || id == 0) {
            return null;
        }
        return lockReferenceTypes(tenantId, orgId, List.of(id)).get(id);
    }

    /** 草稿、正式申请和导入都可以没有假期引用，已填写的引用须仍存在。 */
    void requireReferenceTypes(Long tenantId, Long orgId, Collection<Long> ids) {
        Map<Long, HrAttLeaveType> types = lockReferenceTypes(tenantId, orgId, ids);
        if (ids.stream().anyMatch(id -> id != null && id != 0 && !types.containsKey(id))) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TYPE_INVALID);
        }
    }

    /**
     * 批量启停的单条执行单元，经代理调用后独立记录状态变更日志。
     *
     * @param id     假期类型ID
     * @param status 目标状态
     * @return 操作结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.LEAVE_TYPE, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttLeaveTypeService.class, method = "detail", nameField = "leaveName",
            effectiveModeField = "")
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public BaseResult<Void> changeStatus(Long id, Integer status) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttLeaveType leaveType = baseMapper.selectById(id);
        if (leaveType == null || !Objects.equals(leaveType.getOrgId(), user.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 启用特殊类型前校验同类型是否已有启用中记录（PRD 3.4.14）；普通假不限制
        if (status.equals(EnableDisableEnum.ENABLE.getValue())
                && !Objects.equals(leaveType.getTemplateType(),
                HrAttLeaveTemplateTypeEnum.NORMAL.getCode())) {
            checkSpecialUnique(leaveType.getTemplateType(), user.getOrgId(), id, leaveType.getLeaveName());
        }
        leaveType.setStatus(status);
        leaveType.setUpdateBy(user.getUserId());
        leaveType.setUpdateTime(new Date());
        try {
            baseMapper.updateById(leaveType);
        } catch (DuplicateKeyException e) {
            // 并发兜底：启用时撞唯一索引（同组织同类型仅一条启用）
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TYPE_DUPLICATE_ENABLED,
                    HrAttLeaveTemplateTypeEnum.getNameByCode(leaveType.getTemplateType()), leaveType.getLeaveName());
        }
        log.info("假期类型状态变更完成，orgId={}，leaveTypeId={}，status={}", user.getOrgId(), id, status);
        return BaseResult.ofSuccess();
    }

    // ==================== 私有方法 ====================

    /**
     * 组装条件值的 id+名称列表：部门/人员/角色实时查当前名称，性别本地映射（0男 1女 2未设置）。
     *
     * @param condType   条件类型
     * @param condValues 条件值ID列表
     * @param orgId      组织ID
     * @return id=条件值ID，value=当前名称
     */
    private List<DownListVo> buildCondValues(Integer condType, List<Long> condValues, Long orgId) {
        if (CollUtil.isEmpty(condValues)) {
            return new ArrayList<>();
        }
        List<DownListVo> downList;
        if (NumberConstants.INTEGER_ONE.equals(condType)) {
            // 部门：实时查当前部门名称
            Map<Long, String> nameMap = baseMapper.selectDeptNames(orgId, condValues).stream()
                    .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue));
            downList = condValues.stream()
                    .map(value -> new DownListVo(value, nameMap.getOrDefault(value, String.valueOf(value))))
                    .collect(Collectors.toList());
        } else if (NumberConstants.INTEGER_TWO.equals(condType)) {
            // 人员：实时查当前姓名
            Map<Long, String> nameMap = baseMapper.selectUserNames(condValues).stream()
                    .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue));
            downList = condValues.stream()
                    .map(value -> new DownListVo(value, nameMap.getOrDefault(value, String.valueOf(value))))
                    .collect(Collectors.toList());
        } else if (NumberConstants.INTEGER_THREE.equals(condType)) {
            // 角色：实时查当前角色名称
            Map<Long, String> nameMap = baseMapper.selectRoleNames(condValues).stream()
                    .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue));
            downList = condValues.stream()
                    .map(value -> new DownListVo(value, nameMap.getOrDefault(value, String.valueOf(value))))
                    .collect(Collectors.toList());
        } else {
            // 性别 4：走 GenderTypeEnum；枚举 2 为「未知」，条件值口径保持「未设置」
            downList = condValues.stream()
                    .map(value -> {
                        String desc = GenderTypeEnum.getDescByVal(Math.toIntExact(value));
                        if (desc == null || NumberConstants.INTEGER_TWO.equals(Math.toIntExact(value))) {
                            desc = "未设置";
                        }
                        return new DownListVo(value, desc);
                    })
                    .collect(Collectors.toList());
        }
        return downList;
    }

    /**
     * 校验请假单位换算关系：0.5~24 小时且必须为 0.5 小时的整数倍（PRD 3.4.4）。
     *
     * @param unitHours 换算关系小时数（X 小时记为 1 天），空按默认 8 由库默认值兜底
     */
    private void checkUnitHours(BigDecimal unitHours) {
        if (unitHours == null) {
            return;
        }
        if (unitHours.compareTo(UNIT_HOURS_MIN) < 0 || unitHours.compareTo(UNIT_HOURS_MAX) > 0
                || unitHours.remainder(UNIT_HOURS_STEP).compareTo(BigDecimal.ZERO) != 0) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    /**
     * 归一并校验适用人员范围：空按全部处理；自定义时条件组必填（PRD 3.4.4）。
     *
     * @param reqVo 保存请求
     */
    private void checkScopeType(HrAttLeaveTypeSaveReqVo reqVo) {
        if (reqVo.getScopeType() == null) {
            reqVo.setScopeType(HrAttLeaveScopeTypeEnum.ALL.getCode());
        }
        if (HrAttLeaveScopeTypeEnum.CUSTOM.getCode().equals(reqVo.getScopeType())
                && CollUtil.isEmpty(reqVo.getScopeGroups())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    /**
     * 校验适用人员条件组：完全重复的条件组阻断保存（PRD 3.4.6）。
     * 空组、空条件由 VO 注解校验兜底，此处只做组间查重。
     *
     * @param scopeGroups 条件组列表
     */
    private void checkScopeGroups(List<HrAttLeaveScopeGroupReqVo> scopeGroups) {
        if (CollUtil.isEmpty(scopeGroups) || scopeGroups.size() == NumberConstants.INTEGER_ONE) {
            return;
        }
        // 每组归一化为“类型:值”有序串后比对，完全相同即视为重复组（多选值全部展开参与比对）
        Set<String> seen = new HashSet<>();
        for (HrAttLeaveScopeGroupReqVo group : scopeGroups) {
            String normalized = group.getConds().stream()
                    .flatMap(cond -> cond.getCondValues().stream()
                            .map(value -> cond.getCondType() + ":" + value))
                    .sorted()
                    .collect(Collectors.joining(";"));
            if (!seen.add(normalized)) {
                throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_SCOPE_GROUP_DUPLICATE);
            }
        }
    }

    /**
     * 校验发放阶梯边界连续性（PRD 3.4.7.2）：
     * 首行从0年起、仅一行“及以上”且起点最大、相邻边界相等、区间不得倒置、每行数量为有效显示值。
     *
     * @param grantRule 发放规则
     */
    private void checkGrantLadders(HrAttLeaveGrantRuleReqVo grantRule) {
        if (grantRule == null || CollUtil.isEmpty(grantRule.getLadders())) {
            return;
        }
        // 按起点升序后校验边界链
        List<HrAttLeaveGrantLadderReqVo> ladders = grantRule.getLadders().stream()
                .sorted(Comparator.comparingInt(HrAttLeaveGrantLadderReqVo::getMinYears))
                .toList();
        // 首行必须从0年开始
        if (!NumberConstants.INTEGER_ZERO.equals(ladders.get(NumberConstants.INTEGER_ZERO).getMinYears())) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_LADDER_START_INVALID);
        }
        // 只能存在一条“满X年及以上”，且必须排在最高起点
        long upperCount = ladders.stream().filter(ladder -> ladder.getMaxYears() == null).count();
        boolean lastIsUpper = ladders.get(ladders.size() - NumberConstants.INTEGER_ONE).getMaxYears() == null;
        if (upperCount != NumberConstants.INTEGER_ONE || !lastIsUpper) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_LADDER_UPPER_INVALID);
        }
        for (int i = NumberConstants.INTEGER_ZERO; i < ladders.size(); i++) {
            HrAttLeaveGrantLadderReqVo ladder = ladders.get(i);
            // 区间不得倒置（结束年≤起始年）
            if (ladder.getMaxYears() != null && ladder.getMaxYears() <= ladder.getMinYears()) {
                throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_LADDER_BOUNDARY_INVALID);
            }
            // 相邻区间边界必须相等，不得重叠或留空档
            if (i > NumberConstants.INTEGER_ZERO
                    && !Objects.equals(ladders.get(i - NumberConstants.INTEGER_ONE).getMaxYears(),
                    ladder.getMinYears())) {
                throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_LADDER_BOUNDARY_INVALID);
            }
        }
        // 每行发放数量为有效显示值：必填、0~9999、0.5的整数倍（PRD 3.4.7.2）
        for (HrAttLeaveGrantLadderReqVo ladder : ladders) {
            checkDisplayQty(ladder.getQty());
        }
    }

    /**
     * 校验发放数量显示值：必填、0~9999 且为 0.5 的整数倍（PRD 3.4.7.2）。
     *
     * @param qty 发放数量显示值
     */
    private void checkDisplayQty(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) < NumberConstants.INTEGER_ZERO
                || qty.compareTo(BigDecimal.valueOf(LADDER_QTY_MAX)) > NumberConstants.INTEGER_ZERO
                || qty.multiply(BigDecimal.valueOf(2)).stripTrailingZeros().scale() > NumberConstants.INTEGER_ZERO) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_LADDER_QTY_INVALID);
        }
    }

    /**
     * 按模板裁剪调休假有效期：仅调休假模板保留请求值，其余模板置空（PRD 3.4.11）。
     *
     * @param templateType    模板类型
     * @param compValidMonths 请求中的调休假有效期（月）
     * @return 裁剪后的有效期，非调休假模板返回 null
     */
    private Integer trimCompValidMonths(Integer templateType, Integer compValidMonths) {
        return HrAttLeaveTemplateTypeEnum.COMPENSATORY.getCode().equals(templateType)
                ? compValidMonths : null;
    }

    /**
     * 单次时长模式校验（PRD 3.4.12.3 + 本项目决策扩展"不限制"选项）：
     * mode=2 固定额度时值必填且大于 0（mode=1 不限制时值置空落库）；两者均固定额度时最小不得超过最大。
     *
     * @param reqVo 保存请求
     */
    private void checkSingleDuration(HrAttLeaveTypeSaveReqVo reqVo) {
        // 模式与值联动：不限制时置空，固定额度时必填
        BigDecimal minDuration = NumberConstants.INTEGER_TWO.equals(reqVo.getMinDurationMode())
                ? reqVo.getMinDuration() : null;
        BigDecimal maxDuration = NumberConstants.INTEGER_TWO.equals(reqVo.getMaxDurationMode())
                ? reqVo.getMaxDuration() : null;
        reqVo.setMinDuration(minDuration);
        reqVo.setMaxDuration(maxDuration);
        if (NumberConstants.INTEGER_TWO.equals(reqVo.getMinDurationMode())
                && (minDuration == null || minDuration.compareTo(BigDecimal.ZERO) <= 0)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (NumberConstants.INTEGER_TWO.equals(reqVo.getMaxDurationMode())
                && (maxDuration == null || maxDuration.compareTo(BigDecimal.ZERO) <= 0)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 均为固定额度时，最小不得超过最大（单位一致，直接比较）
        if (minDuration != null && maxDuration != null && minDuration.compareTo(maxDuration) > 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_DURATION_RULE_INVALID);
        }
    }

    /**
     * 模板矩阵合法性校验（PRD 3.4.5）：矩阵之外的组合阻断保存。
     *
     * @param templateType 模板类型
     * @param limitFlag    是否限额
     * @param grantRule    发放规则
     */
    private void checkTemplateMatrix(Integer templateType, Integer limitFlag,
                                     HrAttLeaveGrantRuleReqVo grantRule) {
        HrAttLeaveTemplateTypeEnum type = HrAttLeaveTemplateTypeEnum.getByCode(templateType);
        if (type == null) {
            type = HrAttLeaveTemplateTypeEnum.MATERNITY;
        }
        boolean limited = NumberConstants.INTEGER_ONE.equals(limitFlag);
        switch (type) {
            case MATERNITY:
            case PRENATAL:
                // 固定不限额、不展示发放规则
                if (limited) {
                    throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TEMPLATE_FIXED_UNLIMITED, type.getName());
                }
                if (grantRule != null) {
                    throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TEMPLATE_NO_GRANT_RULE, type.getName());
                }
                break;
            case COMPENSATORY:
                // 固定限额（不可改为不限额），数量按加班时长转入，无发放规则
                if (!limited) {
                    throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TEMPLATE_COMPENSATORY_FIXED);
                }
                if (grantRule != null) {
                    throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TEMPLATE_NO_GRANT_RULE, type.getName());
                }
                break;
            default:
                // 普通假/年假：限额时必须有发放规则，不限额时不得有
                if (limited && grantRule == null) {
                    throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TEMPLATE_RULE_REQUIRED, type.getName());
                }
                if (!limited && grantRule != null) {
                    throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TEMPLATE_RULE_FORBIDDEN, type.getName());
                }
                // 固定额度必须为有效显示值
                if (grantRule != null
                        && HrAttGrantQtyTypeEnum.FIXED.getCode().equals(grantRule.getGrantQtyType())) {
                    checkDisplayQty(grantRule.getFixedQty());
                }
                break;
        }
    }

    /**
     * 名称唯一性校验（组织内）。
     *
     * @param leaveName 假期名称
     * @param orgId     组织ID
     * @param excludeId 排除的主键ID，可为null
     */
    private void checkNameUnique(String leaveName, Long orgId, Long excludeId) {
        if (baseMapper.countByName(orgId, leaveName, excludeId) > 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_NAME_DUPLICATE);
        }
    }

    /**
     * 特殊类型唯一性校验：同一组织同一模板类型至多一条启用中（PRD 3.4.14）；普通假不限制。
     *
     * @param templateType 模板类型
     * @param orgId        组织ID
     * @param excludeId    排除的主键ID，可为 null
     * @param leaveName    假期名称（错误提示用）
     */
    private void checkSpecialUnique(Integer templateType, Long orgId, Long excludeId, String leaveName) {
        if (HrAttLeaveTemplateTypeEnum.NORMAL.getCode().equals(templateType)) {
            return;
        }
        if (baseMapper.countEnabledSameTemplate(orgId, templateType, excludeId) > 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_TYPE_DUPLICATE_ENABLED,
                    HrAttLeaveTemplateTypeEnum.getNameByCode(templateType), leaveName);
        }
    }

    /**
     * 批量保存全部子表（按模板矩阵裁剪：非对应模板不落库）。
     *
     * @param leaveTypeId 假期类型ID
     * @param reqVo       保存请求
     * @param orgId       组织ID
     * @param tenantId    租户ID
     * @param userId      操作人ID
     * @param now         当前时间
     */
    private void saveSubTables(Long leaveTypeId, HrAttLeaveTypeSaveReqVo reqVo,
                               Long orgId, Long tenantId, Long userId, Date now) {
        // 适用人员条件组（两层主从）：仅自定义范围落库，全部人员不产生条件组记录
        if (HrAttLeaveScopeTypeEnum.CUSTOM.getCode().equals(reqVo.getScopeType())
                && CollUtil.isNotEmpty(reqVo.getScopeGroups())) {
            for (HrAttLeaveScopeGroupReqVo groupReq : reqVo.getScopeGroups()) {
                HrAttLeaveScopeGroup group = new HrAttLeaveScopeGroup();
                group.setLeaveTypeId(leaveTypeId);
                group.setGroupNo(groupReq.getGroupNo());
                group.setCreateBy(userId);
                group.setCreateTime(now);
                group.setOrgId(orgId);
                group.setTenantId(tenantId);
                hrAttLeaveScopeGroupService.save(group);
                if (CollUtil.isNotEmpty(groupReq.getConds())) {
                    for (HrAttLeaveScopeCondReqVo condReq : groupReq.getConds()) {
                        // 多选值拆行存储：一行一值，回显按 group+type 聚合还原
                        for (Long condValue : condReq.getCondValues()) {
                            HrAttLeaveScopeCond cond = new HrAttLeaveScopeCond();
                            cond.setLeaveTypeId(leaveTypeId);
                            cond.setGroupId(group.getId());
                            cond.setCondType(condReq.getCondType());
                            cond.setCondValue(condValue);
                            cond.setCreateBy(userId);
                            cond.setCreateTime(now);
                            cond.setOrgId(orgId);
                            cond.setTenantId(tenantId);
                            hrAttLeaveScopeCondService.save(cond);
                        }
                    }
                }
            }
        }

        // 发放规则（1:1，含阶梯）
        HrAttLeaveGrantRuleReqVo ruleReq = reqVo.getGrantRule();
        if (ruleReq != null) {
            HrAttLeaveGrantRule rule = new HrAttLeaveGrantRule();
            BeanUtil.copyProperties(ruleReq, rule);
            rule.setLeaveTypeId(leaveTypeId);
            rule.setCreateBy(userId);
            rule.setCreateTime(now);
            rule.setUpdateBy(userId);
            rule.setUpdateTime(now);
            rule.setOrgId(orgId);
            rule.setTenantId(tenantId);
            hrAttLeaveGrantRuleService.save(rule);
            if (CollUtil.isNotEmpty(ruleReq.getLadders())) {
                for (HrAttLeaveGrantLadderReqVo ladderReq : ruleReq.getLadders()) {
                    HrAttLeaveGrantLadder ladder = new HrAttLeaveGrantLadder();
                    BeanUtil.copyProperties(ladderReq, ladder);
                    ladder.setRuleId(rule.getId());
                    ladder.setCreateBy(userId);
                    ladder.setCreateTime(now);
                    ladder.setOrgId(orgId);
                    ladder.setTenantId(tenantId);
                    hrAttLeaveGrantLadderService.save(ladder);
                }
            }
        }

        // 产检假月份规则（仅产检假）
        if (CollUtil.isNotEmpty(reqVo.getPrenatalRules())) {
            List<HrAttLeavePrenatalRule> prenatalRules = new ArrayList<>(reqVo.getPrenatalRules().size());
            for (HrAttLeavePrenatalRuleReqVo prenatalReq : reqVo.getPrenatalRules()) {
                Integer intoMaternityDays = prenatalReq.getIntoMaternityDays();
                Integer entitledDays = prenatalReq.getEntitledDays();
                if (entitledDays == null || entitledDays < 0
                        || intoMaternityDays != null && (intoMaternityDays < 0 || intoMaternityDays > entitledDays)) {
                    throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
                }
                HrAttLeavePrenatalRule rule = new HrAttLeavePrenatalRule();
                BeanUtil.copyProperties(prenatalReq, rule);
                rule.setIntoMaternityDays(intoMaternityDays == null ? 0 : intoMaternityDays);
                rule.setLeaveTypeId(leaveTypeId);
                rule.setCreateBy(userId);
                rule.setCreateTime(now);
                rule.setUpdateBy(userId);
                rule.setUpdateTime(now);
                rule.setOrgId(orgId);
                rule.setTenantId(tenantId);
                prenatalRules.add(rule);
            }
            hrAttLeavePrenatalRuleService.saveBatch(prenatalRules);
        }
    }

    /**
     * 校验产检假区间从第一个月连续覆盖，且只有最后一段没有上限。
     *
     * @param reqVo 假期类型保存请求
     */
    private void checkPrenatalRules(HrAttLeaveTypeSaveReqVo reqVo) {
        if (!Objects.equals(reqVo.getTemplateType(), HrAttLeaveTemplateTypeEnum.PRENATAL.getCode())) {
            return;
        }
        List<HrAttLeavePrenatalRuleReqVo> rules = reqVo.getPrenatalRules();
        if (CollUtil.isEmpty(rules) || rules.stream().anyMatch(rule -> rule == null || rule.getFromMonth() == null)) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_PRENATAL_RANGE_INVALID);
        }
        rules = rules.stream().sorted(Comparator.comparing(HrAttLeavePrenatalRuleReqVo::getFromMonth)).toList();
        int expectedFrom = 1;
        for (int index = 0; index < rules.size(); index++) {
            HrAttLeavePrenatalRuleReqVo rule = rules.get(index);
            Integer toMonth = rule.getToMonth();
            boolean last = index == rules.size() - 1;
            if (rule.getFromMonth() != expectedFrom || (last ? toMonth != null : toMonth == null || toMonth <= expectedFrom)) {
                throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_PRENATAL_RANGE_INVALID);
            }
            rule.setSortNo(index + 1);
            if (!last) {
                expectedFrom = toMonth;
            }
        }
        reqVo.setPrenatalRules(rules);
    }

    /**
     * 整体重写子表（先删后插），修改假期类型时确保旧子表数据不残留。
     *
     * @param leaveTypeId 假期类型ID
     * @param reqVo       保存请求
     * @param orgId       组织ID
     * @param tenantId    租户ID
     * @param userId      操作人ID
     * @param now         当前时间
     */
    private void rewriteSubTables(Long leaveTypeId, HrAttLeaveTypeSaveReqVo reqVo,
                                  Long orgId, Long tenantId, Long userId, Date now) {
        hrAttLeaveScopeCondService.removeByLeaveTypeId(leaveTypeId, orgId);
        hrAttLeaveScopeGroupService.removeByLeaveTypeId(leaveTypeId, orgId);
        HrAttLeaveGrantRule grantRule = hrAttLeaveGrantRuleService.listByLeaveTypeId(leaveTypeId, orgId).stream()
                .findFirst().orElse(null);
        if (grantRule != null) {
            hrAttLeaveGrantLadderService.removeByRuleId(grantRule.getId(), orgId);
        }
        hrAttLeaveGrantRuleService.removeByLeaveTypeId(leaveTypeId, orgId);
        hrAttLeavePrenatalRuleService.removeByLeaveTypeId(leaveTypeId, orgId);
        saveSubTables(leaveTypeId, reqVo, orgId, tenantId, userId, now);
    }
}
