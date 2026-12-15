package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttLeaveBalanceMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeaveBalance;
import com.huake.erp.hr.entity.attendance.HrAttLeaveBalanceLog;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantLadder;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantRule;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeCond;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeGroup;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.entity.attendance.HrAttOperationLog;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.enums.attendance.HrAttBalanceAdjustDirectionEnum;
import com.huake.erp.hr.enums.attendance.HrAttBalanceChangeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBalanceSourceEnum;
import com.huake.erp.hr.enums.attendance.HrAttBalanceStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttGrantQtyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveDurationUnitEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveTemplateTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.enums.attendance.HrAttValidTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttGrantEmployeeDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttGrantPeriodDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementDayDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementSnapshotDto;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceBatchAdjustReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceDetailReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceExpireDateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceLeaveAdjustReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalancePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceRecordPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceRevokeReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceBatchDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceColumnVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalancePageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalancePageResultVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceRecordPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceRemainVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOperationLogRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 行政考勤假期余额发放服务（周期发放/到期失效/对账/手动调整；组织级入口逐假期独立事务）。
 *
 * @author xiaokang
 * @since 2026-09-09
 */
@Slf4j
@Service
public class HrAttLeaveBalanceService extends ServiceImpl<HrAttLeaveBalanceMapper, HrAttLeaveBalance> {

    /**
     * 流水业务来源：请假申请。
     */
    private static final int BIZ_TYPE_LEAVE_APPLY = 1;
    /**
     * 流水业务来源：加班结算。
     */
    private static final int BIZ_TYPE_OVERTIME_SETTLE = 2;
    /**
     * 流水业务来源：系统任务
     */
    private static final int BIZ_TYPE_SYSTEM = 5;
    /**
     * 流水业务来源：管理员修改
     */
    private static final int BIZ_TYPE_ADMIN = 4;
    /**
     * 修改余额数量步长（0.5：小时制为 0.5 小时，天/半天制为 0.5 天）
     */
    private static final BigDecimal ADJUST_STEP = new BigDecimal("0.5");
    /**
     * 历史无结算快照的加班维持原30分钟入账步长，新提交一律读取整分钟快照。
     */
    private static final int COMP_STEP_MINUTES = 30;

    @Resource
    private HrAttLeaveGrantCalculateService calculateService;
    @Resource
    private HrAttLeaveGrantRuleService grantRuleService;
    @Resource
    private HrAttLeaveGrantLadderService grantLadderService;
    @Resource
    private HrAttLeaveScopeGroupService scopeGroupService;
    @Resource
    private HrAttLeaveScopeCondService scopeCondService;
    @Resource
    private HrAttLeaveTypeService leaveTypeService;
    @Resource
    private HrAttLeaveBalanceLogService balanceLogService;

    @Resource
    private HrAttBalanceUseTransferService useTransferService;
    @Resource
    private HrAttLeaveEligibilityService eligibilityService;
    @Resource
    private HrAttOperationLogService operationLogService;

    // ==================== 组织级入口（Job 调用，无事务，逐假期分事务）====================

    /**
     * 对指定组织执行一轮发放扫描（遍历启用且限额的假期，逐假期走独立事务）。
     *
     * @param orgId 组织ID
     */
    public void grantForOrg(Long orgId) {
        List<HrAttLeaveType> leaveTypes = listEnabledLimitedLeaveTypes(orgId);
        if (CollUtil.isEmpty(leaveTypes)) {
            return;
        }
        // 通过代理调用使 @Transactional 切面生效（项目先例：HrAttLeaveTypeService.remove）
        HrAttLeaveBalanceService proxy = SpringUtil.getBean(HrAttLeaveBalanceService.class);
        for (HrAttLeaveType leaveType : leaveTypes) {
            try {
                proxy.grantForLeaveType(orgId, leaveType);
            } catch (Exception e) {
                log.error("假期发放失败，orgId={}，leaveTypeId={}", orgId, leaveType.getId(), e);
            }
        }
    }

    /**
     * 对单个假期执行一轮发放（G1 首轮 / G2 续发 / G3 防重 / G7 结转；事务切片=组织×假期）。
     *
     * @param orgId     组织ID
     * @param leaveType 假期类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void grantForLeaveType(Long orgId, HrAttLeaveType leaveType) {
        leaveType = leaveTypeService.lockReferenceType(leaveType.getTenantId(), orgId, leaveType.getId());
        if (!enabledLimited(leaveType)) {
            return;
        }
        // 1. 加载发放规则与阶梯（当前设置 1:1）
        HrAttLeaveGrantRule rule = grantRuleService.listByLeaveTypeId(leaveType.getId(), orgId).stream()
                .findFirst().orElse(null);
        if (rule == null) {
            return;
        }
        List<HrAttLeaveGrantLadder> ladders = grantLadderService.listByRuleId(rule.getId(), orgId);
        // 2. 圈人：加载组织在职员工，过滤适用条件组
        List<HrAttGrantEmployeeDto> employees = baseMapper.selectGrantEmployees(orgId, null, null);
        employees.forEach(this::parseRoleIds);
        List<HrAttGrantEmployeeDto> matched = filterScopeEmployees(orgId, leaveType.getId(), employees);
        // 2.1 一次性取回系统发放批次（employee_id + period_key），内存防重。
        Map<Long, Set<String>> existingByEmployee = loadExistingPeriodKeys(orgId, leaveType.getId());
        // 3. 发放、结转及操作日志同事务，任一失败回滚本假期，避免已发放却漏记日志。
        for (HrAttGrantEmployeeDto emp : matched) {
            grantForEmployee(orgId, leaveType, rule, ladders, emp, existingByEmployee);
        }
    }

    /**
     * 对指定组织执行到期失效（G6：expire_date 已过的生效批次生成过期流水）。
     *
     * @param orgId 组织ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void expireForOrg(Long orgId) {
        Date today = DateUtil.beginOfDay(new Date());
        // 锁定最新批次数量，避免到期任务覆盖并发取消迁移或退款。
        List<HrAttLeaveBalance> dueList = list(new LambdaQueryWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getOrgId, orgId)
                .eq(HrAttLeaveBalance::getStatus, HrAttBalanceStatusEnum.ACTIVE.getCode())
                .lt(HrAttLeaveBalance::getExpireDate, today)
                .last("FOR UPDATE"));
        for (HrAttLeaveBalance balance : dueList) {
            int remain = remainOf(balance);
            if (remain <= NumberConstants.ZERO) {
                continue;
            }
            // 冻结中的不参与过期（remain 已排除 frozen）
            balance.setExpiredMinutes(balance.getExpiredMinutes() + remain);
            balance.setRemainMinutes(0);
            updateById(balance);
            insertChangeLog(balance, HrAttBalanceChangeEnum.EXPIRE, -remain, BIZ_TYPE_SYSTEM, null, null, "到期失效");
        }
    }

    // ==================== 单员工发放（G1/G2/G3/G7）====================

    /**
     * 对单个员工发放一个假期的当前周期额度（按发放方式校验日期；周期未到不发 G1；该周期已有批次不发 G3）。
     *
     * @param orgId              组织ID
     * @param leaveType          假期类型
     * @param rule               发放规则
     * @param ladders            发放阶梯
     * @param emp                员工行
     * @param existingByEmployee 已有系统发放周期，按员工归集
     */
    private void grantForEmployee(Long orgId, HrAttLeaveType leaveType, HrAttLeaveGrantRule rule,
                                  List<HrAttLeaveGrantLadder> ladders, HrAttGrantEmployeeDto emp,
                                  Map<Long, Set<String>> existingByEmployee) {
        // 1. 员工档案是余额归属；账号可为空，未入职或日期缺失时不发放。
        Date today = DateUtil.beginOfDay(new Date());
        if (!JHLongUtil.isNotNullOrZero(emp.getEmployeeId()) || emp.getEntryDate() == null
                || DateUtil.beginOfDay(emp.getEntryDate()).after(today)) {
            return;
        }
        if (Objects.equals(rule.getGrantQtyType(), HrAttGrantQtyTypeEnum.WORK_YEARS.getCode())
                && emp.getFirstWorkDate() == null) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long employeeId = emp.getEmployeeId();
        Long leaveTypeId = leaveType.getId();
        // 2. 首轮和续发都定位今天所在周期，不逐年补发历史周期。
        boolean firstGrant = !existingByEmployee.containsKey(employeeId);
        HrAttGrantPeriodDto period = calculateService.resolvePeriodAt(rule, emp.getEntryDate(), today);
        Date expireDate = calculateService.resolveExpireDate(rule, period);
        // 3. 尚未开始、已经结束或额度有效期已过的周期不发放。
        if (period.getStartDate().after(today) || !period.getEndDate().after(today)
                || (expireDate != null && expireDate.before(today))) {
            return;
        }
        // 4. 防重（G3）：查含已撤回行，与唯一键语义一致
        if (existingByEmployee.getOrDefault(employeeId, Collections.emptySet()).contains(period.getPeriodKey())) {
            return;
        }
        // 5. 计算原始数量（Q1~Q3，显示值按请假时长单位换算为分钟）
        Integer raw = calculateService.calcRawQuantity(rule, ladders, emp.getEntryDate(),
                emp.getFirstWorkDate(), period, leaveType.getDurationUnit(), unitMinutes(leaveType));
        if (raw == null || raw <= NumberConstants.ZERO) {
            return;
        }
        // 6. 按日折算（D+：首轮 + 指定日期起点 + 折算方式=按日折算）
        BigDecimal effective = BigDecimal.valueOf(raw);
        if (firstGrant && Objects.equals(rule.getPeriodStartType(), 2)
                && Objects.equals(rule.getNewEmpGrantType(), 2)) {
            effective = calculateService.applyProrate(raw, emp.getEntryDate(), period);
        }
        // 7. 取整
        int roundUnit = calculateService.resolveRoundUnitMinutes(leaveType.getDurationUnit(),
                unitMinutes(leaveType));
        int finalQty = calculateService.applyRound(effective, rule.getRoundMode(), roundUnit);
        if (finalQty <= NumberConstants.ZERO) {
            return;
        }
        // 8. 落库：批次 + 发放流水（内联构建，避免方法参数超 6 个）
        HrAttLeaveBalance balance = new HrAttLeaveBalance();
        balance.setEmployeeId(employeeId);
        balance.setUserId(emp.getUserId());
        balance.setLeaveTypeId(leaveTypeId);
        balance.setPeriodKey(period.getPeriodKey());
        balance.setTotalMinutes(finalQty);
        balance.setRemainMinutes(finalQty);
        balance.setStatus(HrAttBalanceStatusEnum.ACTIVE.getCode());
        balance.setGrantDate(today);
        balance.setExpireDate(expireDate);
        balance.setSource(HrAttBalanceSourceEnum.SYSTEM_GRANT.getCode());
        // 规则子表重写会换ID；用稳定假期ID使同员工同周期重试仍命中唯一键。
        balance.setSourceId(leaveTypeId);
        String remark = buildGrantRemark(period);
        balance.setRemark(remark);
        balance.setOrgId(orgId);
        balance.setTenantId(user.getTenantId());
        Date now = new Date();
        balance.setCreateBy(user.getUserId());
        balance.setCreateTime(now);
        balance.setUpdateBy(user.getUserId());
        balance.setUpdateTime(now);
        try {
            save(balance);
        } catch (DuplicateKeyException e) {
            if (!StrUtil.contains(e.getMostSpecificCause().getMessage(), "uk_ten_org_grant_biz")) {
                throw e;
            }
            log.info("假期系统发放并发幂等跳过，orgId={}，employeeId={}，leaveTypeId={}，period={}",
                    orgId, employeeId, leaveTypeId, period.getPeriodKey());
            return;
        }
        existingByEmployee.computeIfAbsent(employeeId, key -> new HashSet<>()).add(period.getPeriodKey());
        insertChangeLog(balance, HrAttBalanceChangeEnum.GRANT, finalQty, BIZ_TYPE_SYSTEM, rule.getId(), null,
                buildGrantRemark(period));
        // 9. 累计上限结转（G7）
        carryOverLimit(orgId, leaveType, rule, employeeId, leaveTypeId);
        // 结转可能影响新批次剩余数量，读取最终快照后登记；早退/重复发放均不记日志。
        saveBatchOperationLog(getById(balance.getId()), leaveType, true, remark);
    }

    /**
     * 累计上限结转（G3 到期累计 + 累计上限开启时，超出部分从最晚到期批次起生成过期流水）。
     *
     * @param orgId       组织ID
     * @param leaveType   假期类型（取换算关系）
     * @param rule        发放规则
     * @param employeeId  员工档案ID
     * @param leaveTypeId 假期类型实体ID
     */
    private void carryOverLimit(Long orgId, HrAttLeaveType leaveType, HrAttLeaveGrantRule rule,
                                Long employeeId, Long leaveTypeId) {
        if (!Objects.equals(rule.getValidType(), HrAttValidTypeEnum.CARRY_OVER.getCode())
                || !Objects.equals(rule.getCarryLimitFlag(), NumberConstants.INTEGER_ONE)
                || rule.getCarryLimitDays() == null) {
            return;
        }
        // 结转与消费迁移共用批次行锁，不能按旧快照覆盖已用/调减数量。
        List<HrAttLeaveBalance> actives = list(new LambdaQueryWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getOrgId, orgId)
                .eq(HrAttLeaveBalance::getEmployeeId, employeeId)
                .eq(HrAttLeaveBalance::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeaveBalance::getStatus, HrAttBalanceStatusEnum.ACTIVE.getCode())
                .last("FOR UPDATE"));
        int remainSum = actives.stream().mapToInt(this::remainOf).sum();
        // 余额上限按假期类型配置的 unit_hours 换算为分钟后再比较。
        int dayMinutes = unitMinutes(leaveType);
        if (dayMinutes <= 0) {
            return;
        }
        int limit = rule.getCarryLimitDays() * dayMinutes;
        int excess = remainSum - limit;
        if (excess <= NumberConstants.ZERO) {
            return;
        }
        // 从最晚到期批次开始调减（null 视为最晚）
        actives.sort((a, b) -> {
            if (a.getExpireDate() == null && b.getExpireDate() == null) {
                return 0;
            }
            if (a.getExpireDate() == null) {
                return -1;
            }
            if (b.getExpireDate() == null) {
                return 1;
            }
            return b.getExpireDate().compareTo(a.getExpireDate());
        });
        for (HrAttLeaveBalance balance : actives) {
            int remain = remainOf(balance);
            if (remain <= NumberConstants.ZERO) {
                continue;
            }
            int take = Math.min(excess, remain);
            balance.setExpiredMinutes(balance.getExpiredMinutes() + take);
            balance.setRemainMinutes(remain - take);
            updateById(balance);
            insertChangeLog(balance, HrAttBalanceChangeEnum.EXPIRE, -take, BIZ_TYPE_SYSTEM, null, null,
                    "超过累计上限失效");
            excess -= take;
            if (excess <= NumberConstants.ZERO) {
                break;
            }
        }
    }

    // ==================== 查询 ====================

    /**
     * 分页查询假期余额（行=员工，列=启用且限额的假期动态列，单元格=剩余数量之和）。
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<HrAttBalancePageResultVo> balancePage(HrAttBalancePageReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(user.getOrgId());
        // 1. 动态列头（启用且限额假期，按展示顺序）；空页同样返回，表头不依赖当前页数据
        List<HrAttLeaveType> columnTypes = listEnabledLimitedLeaveTypes(user.getOrgId());
        HrAttBalancePageResultVo result = new HrAttBalancePageResultVo();
        result.setColumns(buildBalanceColumns(columnTypes));
        // 2. 员工行分页
        Page<HrAttBalancePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        result.setPage(baseMapper.selectBalanceUserPage(page, reqVo));
        List<HrAttBalancePageRespVo> records = result.getPage().getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(result);
        }
        // 3. 按员工档案ID批量聚合当前余额。
        List<Long> employeeIds = records.stream().map(HrAttBalancePageRespVo::getEmployeeId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        List<Long> leaveTypeIds = columnTypes.stream().map(HrAttLeaveType::getId).toList();
        Map<Long, HrAttLeaveType> typeMap = columnTypes.stream()
                .collect(Collectors.toMap(HrAttLeaveType::getId, item -> item));
        Map<Long, List<HrAttBalanceRemainVo>> remainByEmployee = employeeIds.isEmpty() || leaveTypeIds.isEmpty()
                ? Collections.emptyMap() : baseMapper.selectRemainByEmployeeIds(user.getOrgId(), employeeIds, leaveTypeIds)
                .stream().collect(Collectors.groupingBy(HrAttBalanceRemainVo::getEmployeeId));
        for (HrAttBalancePageRespVo record : records) {
            List<HrAttBalanceRemainVo> rows = remainByEmployee.getOrDefault(
                    record.getEmployeeId(), Collections.emptyList());
            Map<Long, Integer> remain = rows.stream().collect(Collectors.toMap(
                    HrAttBalanceRemainVo::getLeaveTypeId, HrAttBalanceRemainVo::getRemainMinutes));
            record.setCells(buildCells(leaveTypeIds, typeMap, remain));
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询指定员工当前适用且启用的假期类型。
     *
     * <p>适用范围沿用发放引擎的组间或、组内且规则，保证员工端可选假期与余额发放口径一致。</p>
     *
     * @param orgId         组织ID
     * @param userId        组织用户ID
     * @param templateTypes 请假模板类型
     * @return 适用假期类型
     */
    public List<HrAttLeaveType> listApplicableLeaveTypes(Long orgId, Long userId, List<Integer> templateTypes) {
        return eligibilityService.listApplicableLeaveTypes(orgId, userId, templateTypes);
    }

    /**
     * 查询指定员工指定假期类型余额。
     *
     * <p>适用范围沿用发放引擎的组间或、组内且规则，保证员工端可选假期与余额发放口径一致。</p>
     *
     * @param orgId       组织ID
     * @param userId      组织用户ID
     * @param leaveTypeId 假期类型ID
     * @return 指定假期类型余额
     */
    public HrAttLeaveType listApplicableLeaveId(Long orgId, Long userId, Long leaveTypeId) {
        return eligibilityService.requireApplicableType(orgId, userId, leaveTypeId);
    }

    /**
     * 聚合指定员工指定假期的当前可用余额，单位为分钟。
     *
     * @param orgId       组织ID
     * @param userId      组织用户ID
     * @param leaveTypeId 假期类型ID
     * @return 可用余额分钟数
     */
    public int availableMinutes(Long orgId, Long userId, Long leaveTypeId) {
        return baseMapper.selectRemainByUserIds(orgId, List.of(userId), List.of(leaveTypeId)).stream()
                .filter(item -> Objects.equals(item.getUserId(), userId)
                        && Objects.equals(item.getLeaveTypeId(), leaveTypeId))
                .map(HrAttBalanceRemainVo::getRemainMinutes)
                .filter(Objects::nonNull)
                .mapToInt(value -> Math.max(0, value))
                .sum();
    }

    /**
     * 详情抽屉：顶部员工信息 + 假期页签（当前启用限额 ∪ 存在余额批次事实的假期，PRD 3.4.13.3）。
     *
     * @param reqVo 详情请求（员工）
     * @return 详情响应（页签默认选中列表最左侧的启用限额假期）
     */
    public BaseResult<HrAttBalanceDetailRespVo> detail(HrAttBalanceDetailReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        // 1. 顶部员工信息（与余额页同款关联，口径一致）
        HrAttBalanceDetailRespVo detail = requireBalanceEmployee(orgId, reqVo.getEmployeeId());
        if (detail == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_EMPLOYEE_INVALID);
        }
        // 2. 页签集合：启用且限额假期 + 历史有余额事实的假期（含已停用）
        List<HrAttLeaveType> enabledTypes = listEnabledLimitedLeaveTypes(orgId);
        Map<Long, HrAttLeaveType> typeMap = enabledTypes.stream()
                .collect(Collectors.toMap(HrAttLeaveType::getId, item -> item));
        List<Long> extraKeys = baseMapper.selectBalanceLeaveTypeIds(orgId, detail.getEmployeeId()).stream()
                .filter(key -> !typeMap.containsKey(key))
                .toList();
        Map<Long, HrAttLeaveType> extraTypes = extraKeys.isEmpty() ? Collections.emptyMap()
                : leaveTypeService.listByIds(extraKeys).stream()
                .collect(Collectors.toMap(HrAttLeaveType::getId, item -> item));
        // 3. 可用余额（分钟，一次聚合后统一换算为展示值）
        List<Long> allKeys = new ArrayList<>(typeMap.keySet());
        allKeys.addAll(extraKeys);
        Map<Long, Integer> remainMap = allKeys.isEmpty() ? Collections.emptyMap()
                : loadEmployeeRemain(orgId, detail.getEmployeeId(), allKeys).stream()
                .collect(Collectors.toMap(HrAttBalanceRemainVo::getLeaveTypeId,
                        HrAttBalanceRemainVo::getRemainMinutes));
        // 4. 组装页签：启用限额在前（首个默认选中），历史停用随后只读
        List<HrAttBalanceDetailRespVo.BalanceTab> tabs = new ArrayList<>();
        for (HrAttLeaveType type : enabledTypes) {
            tabs.add(buildBalanceTab(type, remainMap, false, tabs.isEmpty()));
        }
        for (Long key : extraKeys) {
            HrAttLeaveType type = extraTypes.get(key);
            if (type != null) {
                tabs.add(buildBalanceTab(type, remainMap, true, false));
            }
        }
        detail.setTabs(tabs);
        return BaseResult.ofSuccess(detail);
    }

    /**
     * 组装动态列头（半天制数值单位固定为「天」，PRD 3.4.13.1）。
     *
     * @param leaveTypes 启用且限额假期（按展示顺序）
     * @return 列头列表
     */
    private List<HrAttBalanceColumnVo> buildBalanceColumns(List<HrAttLeaveType> leaveTypes) {
        List<HrAttBalanceColumnVo> columns = new ArrayList<>();
        for (HrAttLeaveType leaveType : leaveTypes) {
            HrAttBalanceColumnVo column = new HrAttBalanceColumnVo();
            column.setLeaveTypeId(leaveType.getId());
            column.setLeaveName(leaveType.getLeaveName());
            column.setDurationUnit(leaveType.getDurationUnit());
            column.setUnitLabel(unitLabel(leaveType.getDurationUnit()));
            column.setHeaderLabel(leaveType.getLeaveName() + "（" + column.getUnitLabel() + "）");
            columns.add(column);
        }
        return columns;
    }

    /**
     * 按列顺序组装单元格（展示值，未命中记 0）。
     *
     * @param leaveTypeIds 列顺序的假期类型实体ID
     * @param typeMap      假期类型映射
     * @param remainMap    剩余数量（分钟）映射
     * @return 单元格列表
     */
    private List<HrAttBalancePageRespVo.BalanceCell> buildCells(List<Long> leaveTypeIds,
                                                                Map<Long, HrAttLeaveType> typeMap,
                                                                Map<Long, Integer> remainMap) {
        List<HrAttBalancePageRespVo.BalanceCell> cells = new ArrayList<>();
        for (Long key : leaveTypeIds) {
            HrAttBalancePageRespVo.BalanceCell cell = new HrAttBalancePageRespVo.BalanceCell();
            cell.setLeaveTypeId(key);
            cell.setRemainValue(displayValue(remainMap.getOrDefault(key, NumberConstants.ZERO), typeMap.get(key)));
            cells.add(cell);
        }
        return cells;
    }

    /**
     * 组装单个假期页签。
     *
     * @param type          假期类型
     * @param remainMap     剩余数量（分钟）映射
     * @param disabledLeave 是否已停用假期（只读）
     * @param defaultSelect 是否默认选中
     * @return 页签
     */
    private HrAttBalanceDetailRespVo.BalanceTab buildBalanceTab(HrAttLeaveType type, Map<Long, Integer> remainMap,
                                                                boolean disabledLeave, boolean defaultSelect) {
        HrAttBalanceDetailRespVo.BalanceTab tab = new HrAttBalanceDetailRespVo.BalanceTab();
        tab.setLeaveTypeId(type.getId());
        tab.setLeaveName(type.getLeaveName());
        tab.setDurationUnit(type.getDurationUnit());
        tab.setUnitLabel(unitLabel(type.getDurationUnit()));
        tab.setRemainValue(displayValue(remainMap.getOrDefault(type.getId(), NumberConstants.ZERO), type));
        tab.setDisabledLeave(disabledLeave);
        tab.setDefaultSelect(defaultSelect);
        return tab;
    }

    /**
     * 分钟换算为展示值：小时制按 60 分钟/单位；天制与半天制按假期换算关系（PRD 3.4.13.1）。
     *
     * @param minutes   剩余数量（分钟）
     * @param leaveType 假期类型；为空或没有有效换算配置时不返回展示值
     * @return 展示值（天/小时），保留 1 位小数
     */
    private BigDecimal displayValue(int minutes, HrAttLeaveType leaveType) {
        int minutesPerUnit;
        if (leaveType == null) {
            minutesPerUnit = NumberConstants.EIGHT * NumberConstants.SIXTY;
        } else {
            minutesPerUnit = Objects.equals(leaveType.getDurationUnit(), HrAttLeaveDurationUnitEnum.HOUR.getCode())
                    ? NumberConstants.SIXTY : unitMinutes(leaveType);
        }
        if (minutesPerUnit <= 0) {
            return null;
        }
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(minutesPerUnit), 1, RoundingMode.HALF_UP);
    }

    /**
     * 数值单位标签：小时制为「小时」，天制与半天制固定为「天」。
     *
     * @param durationUnit 请假时长单位
     * @return 单位标签
     */
    private String unitLabel(Integer durationUnit) {
        return Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HOUR.getCode())
                ? HrAttLeaveDurationUnitEnum.HOUR.getName() : HrAttLeaveDurationUnitEnum.DAY.getName();
    }

    /**
     * 分页查询发放记录（行=发放批次；数值按所属假期单位逐行换算为展示口径，前端直接渲染）。
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<HrAttBalanceRecordPageRespVo>> recordPage(HrAttBalanceRecordPageReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(user.getOrgId());
        if (reqVo.getEmployeeId() != null) {
            HrAttBalanceDetailRespVo employee = requireBalanceEmployee(user.getOrgId(), reqVo.getEmployeeId());
            reqVo.setEmployeeId(employee.getEmployeeId());
        }
        Page<HrAttBalanceRecordPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page = baseMapper.selectRecordPage(page, reqVo);
        List<HrAttBalanceRecordPageRespVo> records = page.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(page);
        }
        // 1. 当前页涉及的假期一次查当前设置（停用假期仍可取到单位）
        List<Long> leaveTypeIds = records.stream().map(HrAttBalanceRecordPageRespVo::getLeaveTypeId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, HrAttLeaveType> typeMap = leaveTypeIds.isEmpty() ? Collections.emptyMap()
                : leaveTypeService.list(new LambdaQueryWrapper<HrAttLeaveType>()
                        .in(HrAttLeaveType::getId, leaveTypeIds))
                .stream().collect(Collectors.toMap(HrAttLeaveType::getId, item -> item));
        // 2. 逐行回填名称、剩余数量（读存储列 remain_minutes）、单位标签与展示口径数值（内部分钟字段不对外输出）
        for (HrAttBalanceRecordPageRespVo record : records) {
            HrAttLeaveType leaveType = typeMap.get(record.getLeaveTypeId());
            fillDisplayValues(record, leaveType);
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * 按假期类型ID查询（recordPage/batchDetail 缺失映射时的兜底）。
     */
    private HrAttLeaveType leaveTypeIdOf(Long leaveTypeId) {
        return leaveTypeService.getOne(new LambdaQueryWrapper<HrAttLeaveType>()
                .eq(HrAttLeaveType::getId, leaveTypeId));
    }

    /**
     * "修改余额"弹窗回显（返回假期类型/发放日期/过期日期/员工信息与可操作标志，其余由前端初始化）。
     *
     * @param balanceId 批次ID（发放记录行入口；为空时按员工当前页签场景由前端取默认）
     * @return 弹窗回显
     */
    public BaseResult<HrAttBalanceBatchDetailRespVo> batchDetail(Long balanceId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        HrAttLeaveBalance batch = getById(balanceId);
        if (batch == null || !Objects.equals(batch.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        HrAttLeaveType leaveType = leaveTypeIdOf(batch.getLeaveTypeId());
        HrAttBalanceBatchDetailRespVo vo = new HrAttBalanceBatchDetailRespVo();
        vo.setId(batch.getId());
        vo.setLeaveTypeId(batch.getLeaveTypeId());
        if (leaveType != null) {
            vo.setLeaveName(leaveType.getLeaveName());
            vo.setUnitLabel(unitLabel(leaveType.getDurationUnit()));
        }
        vo.setGrantDate(batch.getGrantDate());
        vo.setExpireDate(batch.getExpireDate());
        vo.setRemark(batch.getRemark());
        vo.setAdjustType(batch.getAdjustType());
        vo.setTotalMinutes(batch.getTotalMinutes());
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 填充记录展示值（状态名、来源名、单位标签、各展示值；剩余直接读存储列 remain_minutes）。
     *
     * @param record    记录
     * @param leaveType 假期类型；为空时展示值留空
     */
    private void fillDisplayValues(HrAttBalanceRecordPageRespVo record, HrAttLeaveType leaveType) {
        record.setStatusName(record.getStatus() != null && Objects.equals(record.getStatus(), 1) ? "已撤回" : "生效中");
        record.setSourceName(HrAttBalanceSourceEnum.getNameByCode(record.getSource()));
        record.setUnitLabel(unitLabel(leaveType == null ? null : leaveType.getDurationUnit()));
        record.setTotalValue(displayValue(zero(record.getTotalMinutes()), leaveType));
        record.setUsedValue(displayValue(zero(record.getUsedMinutes()) - zero(record.getRefundMinutes()), leaveType));
        record.setFrozenValue(displayValue(zero(record.getFrozenMinutes()), leaveType));
        record.setExpiredValue(displayValue(zero(record.getExpiredMinutes()), leaveType));
        record.setAdjustedValue(displayValue(zero(record.getAdjustedMinutes()), leaveType));
        record.setRefundValue(displayValue(zero(record.getRefundMinutes()), leaveType));
        record.setRemainValue(displayValue(zero(record.getRemainMinutes()), leaveType));
    }

    // ==================== 手动发放 / 调整 / 撤回 ====================

    /**
     * 按假期发放规则计算人工记账批次的过期日期（弹窗选完发放日期即自动计算并只读，PRD 3.4.13.3）。
     *
     * <p>与保存时的取值同源，复用 {@link #resolveManualExpireDate}，不另写一份算法。</p>
     *
     * @param reqVo 计算请求（员工、假期类型、发放日期）
     * @return 过期日期；数据为 null 表示持续累计（到期累计且不设累计上限）
     */
    public BaseResult<Date> expireDate(HrAttBalanceExpireDateReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        HrAttLeaveType leaveType = validateLeaveType(orgId, reqVo.getLeaveTypeId());
        HrAttGrantEmployeeDto employee = requireGrantEmployee(orgId, reqVo.getEmployeeId());
        Date expireDate = resolveManualExpireDate(orgId, leaveType, employee.getEntryDate(),
                DateUtil.beginOfDay(reqVo.getGrantDate()));
        return BaseResult.ofSuccess(expireDate);
    }

    /**
     * 修改假期余额（详情页顶部入口，按假期：增加生成正数量手动批次，减少生成负数量手动批次）。
     *
     * <p>每次修改形成独立可审计批次与流水；调减不得使可用余额<0，也不得直接扣减冻结余额；对账不一致时禁止修改。</p>
     *
     * @param reqVo 调整请求
     * @return 本次操作作用的批次ID（增加＝新批次；减少＝负数量批次，均返回新建批次ID）
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> adjustLeaveBalance(HrAttBalanceLeaveAdjustReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        // 1. 候选假期仅限当前启用且限额的假期（PRD 3.4.13.3）
        HrAttLeaveType leaveType = leaveTypeService.lockReferenceType(user.getTenantId(), orgId, reqVo.getLeaveTypeId());
        if (!enabledLimited(leaveType)) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_LEAVE_TYPE_INVALID);
        }
        // 2. 员工必须在职；入职日期同时用于按发放规则推算过期日期
        HrAttGrantEmployeeDto employee = requireGrantEmployee(orgId, reqVo.getEmployeeId());
        // 后台调整与请假冻结、加班取消、其他管理员操作共用员工锁；快照读取与净额校验都在锁内进行
        useTransferService.lockOwner(orgId, employee.getEmployeeId(), employee.getUserId());
        // 3. 数量按假期时长单位折算为分钟（小时制步长 0.5 小时，天/半天制步长 0.5 天）
        int changeMinutes = resolveAdjustMinutes(leaveType, reqVo.getAdjustQty());
        boolean increase = HrAttBalanceAdjustDirectionEnum.INCREASE.getCode().equals(reqVo.getAdjustDirection());
        if (!increase && !HrAttBalanceAdjustDirectionEnum.DECREASE.getCode().equals(reqVo.getAdjustDirection())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 4. 快照口径与余额页面一致，保留带符号的批次剩余总额，不套用可调减额。
        reqVo.setEmployeeId(employee.getEmployeeId());
        int beforeMinutes = loadEmployeeRemain(orgId, employee.getEmployeeId(), List.of(leaveType.getId())).stream()
                .map(HrAttBalanceRemainVo::getRemainMinutes).filter(Objects::nonNull).mapToInt(Integer::intValue).sum();
        Long batchId = increase
                ? increaseBalance(orgId, leaveType, employee, reqVo, changeMinutes, user)
                : decreaseBalance(orgId, leaveType, employee, reqVo, changeMinutes, user);
        // 余额批次、流水与操作日志Outbox同事务；登记失败回滚本次调整。
        saveAdjustOperationLog(reqVo, leaveType, batchId, beforeMinutes,
                beforeMinutes + (increase ? changeMinutes : -changeMinutes), user);
        return BaseResult.ofSuccess(batchId);
    }

    /**
     * 手动按假期调整成功后，固化员工、假期、增减数量、余额快照和原因。
     */
    private void saveAdjustOperationLog(HrAttBalanceLeaveAdjustReqVo reqVo, HrAttLeaveType leaveType,
                                        Long batchId, int beforeMinutes, int afterMinutes, SimpleUserInfo user) {
        HrAttBalanceDetailRespVo employee = baseMapper.selectBalanceUserDetail(
                user.getOrgId(), reqVo.getEmployeeId());
        String employeeName = employee == null ? "—" : StrUtil.blankToDefault(employee.getUserName(), "—");
        String unit = unitLabel(leaveType.getDurationUnit());
        String direction = HrAttBalanceAdjustDirectionEnum.INCREASE.getCode().equals(reqVo.getAdjustDirection())
                ? "增加" : "减少";
        List<HrAttOperationLogRespVo.ChangeItemVo> items = new ArrayList<>();
        items.add(adjustLogItem("员工", "—", employeeName));
        items.add(adjustLogItem("假期类型", "—", leaveType.getLeaveName()));
        items.add(adjustLogItem("调整数量", "—", direction + reqVo.getAdjustQty().stripTrailingZeros().toPlainString() + unit));
        items.add(adjustLogItem("剩余余额（" + unit + "）", displayValue(beforeMinutes, leaveType).toPlainString(),
                displayValue(afterMinutes, leaveType).toPlainString()));
        items.add(adjustLogItem("发放日期", "—", DateUtil.formatDate(reqVo.getGrantDate())));
        items.add(adjustLogItem("调整原因", "—", reqVo.getRemark()));

        enqueueBalanceOperationLog(leaveType.getId(), leaveType.getLeaveName(),
                "手动调整假期余额：" + employeeName + " / " + leaveType.getLeaveName(), items,
                operationLogService.operationKey(batchId), false);
    }

    /**
     * 自动发放和批次撤回固化批次快照，发放数量与结转后剩余分别展示。
     */
    private void saveBatchOperationLog(HrAttLeaveBalance balance, HrAttLeaveType leaveType,
                                       boolean systemGrant, String remark) {
        HrAttBalanceDetailRespVo employee = JHLongUtil.isNotNullOrZero(balance.getEmployeeId())
                ? baseMapper.selectBalanceUserDetail(balance.getOrgId(), balance.getEmployeeId()) : null;
        String employeeName = employee == null ? "—" : StrUtil.blankToDefault(employee.getUserName(), "—");
        String leaveName = leaveType == null ? "—" : leaveType.getLeaveName();
        List<HrAttOperationLogRespVo.ChangeItemVo> items = new ArrayList<>();
        items.add(adjustLogItem("员工", "—", employeeName));
        items.add(adjustLogItem("假期类型", "—", leaveName));
        items.add(adjustLogItem("批次发放数量", "—", balanceLogQuantity(zero(balance.getTotalMinutes()), leaveType)));
        items.add(adjustLogItem("发放周期", "—", balance.getPeriodKey()));
        items.add(adjustLogItem("发放日期", "—", DateUtil.formatDate(balance.getGrantDate())));
        items.add(adjustLogItem("过期日期", "—",
                balance.getExpireDate() == null ? "持续累计" : DateUtil.formatDate(balance.getExpireDate())));
        items.add(adjustLogItem("批次状态", systemGrant ? "—" : "生效中", systemGrant ? "生效中" : "已撤回"));
        String remain = balanceLogQuantity(zero(balance.getRemainMinutes()), leaveType);
        items.add(adjustLogItem("批次有效剩余", systemGrant ? "—" : remain,
                systemGrant ? remain : balanceLogQuantity(0, leaveType)));
        items.add(adjustLogItem(systemGrant ? "发放说明" : "撤回说明", "—", remark));
        String title = systemGrant ? "自动发放假期余额" : "撤回假期余额批次";
        // 事件键由批次及动作确定，不依赖定时任务上下文或HTTP请求头。
        String key = (systemGrant ? "att-balance:grant:" : "att-balance:revoke:") + balance.getId();
        enqueueBalanceOperationLog(balance.getLeaveTypeId(), leaveName,
                title + "：" + employeeName + " / " + leaveName, items, key, systemGrant);
    }

    /**
     * 历史假期缺失或换算规则无效时保留分钟数，避免日志写入失败或错误换算。
     */
    private String balanceLogQuantity(int minutes, HrAttLeaveType leaveType) {
        BigDecimal value = leaveType == null ? null : displayValue(minutes, leaveType);
        return value == null ? minutes + "分钟" : value.toPlainString() + unitLabel(leaveType.getDurationUnit());
    }

    /**
     * 余额操作复用假期设置模块和修改动作，在余额事务内登记Outbox。
     */
    private void enqueueBalanceOperationLog(Long leaveTypeId, String leaveName, String summary,
                                            List<HrAttOperationLogRespVo.ChangeItemVo> items,
                                            String operationKey, boolean systemGrant) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttOperationLog record = new HrAttOperationLog();
        record.setId(IdWorker.getId());
        record.setModule(HrAttLogModuleEnum.LEAVE_TYPE.getCode());
        record.setAction(HrAttLogActionEnum.UPDATE.getCode());
        record.setTargetType(HrAttLogModuleEnum.LEAVE_TYPE.getCode());
        record.setTargetId(leaveTypeId);
        record.setTargetName(leaveName);
        record.setSummary(summary);
        record.setChangeJson(JSON.toJSONString(items));
        record.setOperationKey(operationKey);
        record.setEffectiveMode(NumberConstants.INTEGER_ONE);
        record.setOperatorId(user.getUserId());
        record.setOperatorName(systemGrant ? "系统" : user.getRealName());
        record.setCreateTime(new Date());
        record.setOrgId(user.getOrgId());
        record.setTenantId(user.getTenantId());
        operationLogService.enqueue(record, user);
    }

    /**
     * 复用现有操作日志三列结构，不暴露余额批次内部ID。
     */
    private HrAttOperationLogRespVo.ChangeItemVo adjustLogItem(String name, String before, String after) {
        HrAttOperationLogRespVo.ChangeItemVo item = new HrAttOperationLogRespVo.ChangeItemVo();
        item.setItem(name);
        item.setBefore(before);
        item.setAfter(after);
        return item;
    }

    /**
     * 修改指定手动发放批次的余额（仅手动且未使用/未冻结批次可改；员工与假期取自批次自身，
     * 增减独立记账，负数量批次仅可向非负方向调整且剩余不得小于 0，减少后员工该假期总净额不得为负）。
     *
     * @param reqVo 批次调整请求
     * @return 被修改的批次ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> adjustBatchBalance(HrAttBalanceBatchAdjustReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        // 1. 批次必须存在且属于当前组织
        HrAttLeaveBalance owned = getById(reqVo.getBalanceId());
        if (owned == null || !Objects.equals(owned.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 2. 先锁员工再锁批次：与请假冻结、调减、撤回共用同一员工串行边界，锁内重读批次
        useTransferService.lockOwner(orgId, owned.getEmployeeId(), owned.getUserId());
        HrAttLeaveBalance batch = lockApplyBalance(orgId, owned.getId());
        if (batch == null) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 3. 假期取批次所属假期：历史停用假期只读，不可修改（PRD 1289）
        HrAttLeaveType leaveType = validateLeaveType(orgId, batch.getLeaveTypeId());
        // 4. 数量按假期时长单位折算为分钟
        int changeMinutes = resolveAdjustMinutes(leaveType, reqVo.getAdjustQty());
        boolean increase = HrAttBalanceAdjustDirectionEnum.INCREASE.getCode().equals(reqVo.getAdjustDirection());
        if (!increase && !HrAttBalanceAdjustDirectionEnum.DECREASE.getCode().equals(reqVo.getAdjustDirection())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 5. 仅手动发放且未使用、未冻结的批次可修改（已撤回同样不可改）
        if (!Objects.equals(batch.getStatus(), HrAttBalanceStatusEnum.ACTIVE.getCode())
                || !Objects.equals(batch.getSource(), HrAttBalanceSourceEnum.MANUAL.getCode())
                || zero(batch.getUsedMinutes()) > NumberConstants.ZERO
                || zero(batch.getFrozenMinutes()) > NumberConstants.ZERO) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_BATCH_ADJUST_FORBID);
        }
        // 6. 调整后剩余数量（存储列 remain_minutes）不得小于0：负数量批次仅允许向非负方向调整
        int beforeRemain = zero(batch.getRemainMinutes());
        int newRemain = beforeRemain + (increase ? changeMinutes : -changeMinutes);
        if (newRemain < NumberConstants.ZERO) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ADJUST_NEGATIVE_REMAIN);
        }
        if (!increase) {
            // 7. 单批次减少不得超过可用余额（剩余公式已排除冻结）
            if (changeMinutes > batchAvailable(batch)) {
                throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_DECREASE_OVERFLOW);
            }
            // 8. 操作后该员工该假期总净额不得为负：存在负数量批次时，单批次非负不代表总净额非负
            //    （无归属的历史孤儿批次没有可汇总的同主体批次，跳过净额校验）
            if (hasBalanceOwner(batch.getEmployeeId(), batch.getUserId())
                    && activeNetMinutes(orgId, batch.getEmployeeId(), batch.getUserId(), leaveType.getId())
                    - remainOf(batch) + newRemain < NumberConstants.ZERO) {
                throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_NET_NEGATIVE);
            }
        }
        batch.setTotalMinutes(batch.getTotalMinutes() + (increase ? changeMinutes : -changeMinutes));
        batch.setRemainMinutes(newRemain);
        batch.setUpdateBy(user.getUserId());
        batch.setUpdateTime(new Date());
        updateById(batch);
        insertChangeLog(batch, increase ? HrAttBalanceChangeEnum.INCREASE : HrAttBalanceChangeEnum.DECREASE,
                increase ? changeMinutes : -changeMinutes, BIZ_TYPE_ADMIN, batch.getSourceId(), user,
                reqVo.getRemark());
        // 批次修改与按假期调整一样登记操作日志，Outbox 与余额流水同事务
        saveBatchAdjustOperationLog(batch, leaveType, increase, changeMinutes, beforeRemain, reqVo.getRemark(), user);
        return BaseResult.ofSuccess(batch.getId());
    }

    /**
     * 手动按批次调整成功后，固化员工、假期、调整方向与数量、批次剩余和原因。
     */
    private void saveBatchAdjustOperationLog(HrAttLeaveBalance batch, HrAttLeaveType leaveType, boolean increase,
                                             int changeMinutes, int beforeRemain, String remark, SimpleUserInfo user) {
        HrAttBalanceDetailRespVo employee = JHLongUtil.isNotNullOrZero(batch.getEmployeeId())
                ? baseMapper.selectBalanceUserDetail(user.getOrgId(), batch.getEmployeeId()) : null;
        String employeeName = employee == null ? "—" : StrUtil.blankToDefault(employee.getUserName(), "—");
        List<HrAttOperationLogRespVo.ChangeItemVo> items = new ArrayList<>();
        items.add(adjustLogItem("员工", "—", employeeName));
        items.add(adjustLogItem("假期类型", "—", leaveType.getLeaveName()));
        items.add(adjustLogItem("调整方向", "—", increase ? "增加" : "减少"));
        items.add(adjustLogItem("调整数量", "—", balanceLogQuantity(changeMinutes, leaveType)));
        items.add(adjustLogItem("批次剩余", balanceLogQuantity(beforeRemain, leaveType),
                balanceLogQuantity(zero(batch.getRemainMinutes()), leaveType)));
        items.add(adjustLogItem("调整原因", "—", remark));
        enqueueBalanceOperationLog(leaveType.getId(), leaveType.getLeaveName(),
                "手动调整余额批次：" + employeeName + " / " + leaveType.getLeaveName(), items,
                operationLogService.operationKey(batch.getId()), false);
    }

    /**
     * 校验并折算修改数量：小时制 1 单位＝1 小时，天/半天制 1 单位＝1 天，均按 0.5 步长校验（PRD 3.4.13.3）。
     *
     * @param leaveType 假期类型
     * @param adjustQty 修改数量（假期时长单位）
     * @return 折算后的分钟数，恒大于 0
     */
    private int resolveAdjustMinutes(HrAttLeaveType leaveType, BigDecimal adjustQty) {
        if (adjustQty == null || adjustQty.compareTo(BigDecimal.ZERO) <= 0
                || adjustQty.remainder(ADJUST_STEP).compareTo(BigDecimal.ZERO) != 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ADJUST_QTY_INVALID);
        }
        int minutesPerUnit = Objects.equals(leaveType.getDurationUnit(),
                HrAttLeaveDurationUnitEnum.HOUR.getCode()) ? NumberConstants.SIXTY : unitMinutes(leaveType);
        int minutes = adjustQty.multiply(BigDecimal.valueOf(minutesPerUnit)).intValue();
        if (minutes <= NumberConstants.ZERO) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ADJUST_QTY_INVALID);
        }
        return minutes;
    }

    /**
     * 加载并校验员工为组织在职员工（发放与调整共用口径）。
     *
     * @param orgId      组织ID
     * @param employeeId 员工档案ID
     * @return 在职员工行
     */
    private HrAttGrantEmployeeDto requireGrantEmployee(Long orgId, Long employeeId) {
        HrAttBalanceDetailRespVo owner = requireBalanceEmployee(orgId, employeeId);
        if (!JHLongUtil.isNotNullOrZero(owner.getEmployeeId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_EMPLOYEE_INVALID);
        }
        return baseMapper.selectGrantEmployees(orgId, null, owner.getEmployeeId()).stream()
                .findFirst()
                .orElseThrow(() -> new ServiceException(HrErrorCode.HR_ATT_BALANCE_EMPLOYEE_INVALID));
    }

    /**
     * 校验当前组织的余额所属人，双ID必须一致；空目标不得退化为查询全部员工。
     *
     * @param orgId      组织ID
     * @param employeeId 员工档案ID
     * @return 员工或历史无档案账号信息
     */
    private HrAttBalanceDetailRespVo requireBalanceEmployee(Long orgId, Long employeeId) {
        if (!JHLongUtil.isNotNullOrZero(employeeId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        HrAttBalanceDetailRespVo employee = baseMapper.selectBalanceUserDetail(orgId, employeeId);
        if (employee == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_EMPLOYEE_INVALID);
        }
        return employee;
    }

    /**
     * 按员工归属读取余额；无档案历史账号保留原用户查询路径。
     *
     * @param orgId        组织ID
     * @param employeeId   员工档案ID
     * @param leaveTypeIds 假期类型ID集合
     * @return 各假期可用分钟数
     */
    private List<HrAttBalanceRemainVo> loadEmployeeRemain(Long orgId, Long employeeId, List<Long> leaveTypeIds) {
        return JHLongUtil.isNotNullOrZero(employeeId)
                ? baseMapper.selectRemainByEmployeeIds(orgId, List.of(employeeId), leaveTypeIds)
                : Collections.emptyList();
    }

    /**
     * 增加余额：生成一条手动来源批次并记调增流水（每次修改形成独立流水，PRD 3.4.13.3）。
     *
     * @param orgId         组织ID
     * @param leaveType     假期类型
     * @param employee      员工行
     * @param reqVo         调整请求
     * @param changeMinutes 折算后的分钟数
     * @param user          操作人
     * @return 新增批次ID
     */
    private Long increaseBalance(Long orgId, HrAttLeaveType leaveType, HrAttGrantEmployeeDto employee,
                                 HrAttBalanceLeaveAdjustReqVo reqVo, int changeMinutes, SimpleUserInfo user) {
        Date grantDate = DateUtil.beginOfDay(reqVo.getGrantDate());
        Date now = new Date();
        HrAttLeaveBalance balance = new HrAttLeaveBalance();
        balance.setUserId(employee.getUserId());
        balance.setEmployeeId(employee.getEmployeeId());
        balance.setLeaveTypeId(leaveType.getId());
        balance.setPeriodKey(manualPeriodKey(grantDate));
        balance.setTotalMinutes(changeMinutes);
        balance.setRemainMinutes(changeMinutes);
        balance.setAdjustType(HrAttBalanceAdjustDirectionEnum.INCREASE.getCode());
        balance.setStatus(HrAttBalanceStatusEnum.ACTIVE.getCode());
        balance.setGrantDate(grantDate);
        // 过期日期按发放时规则计算，到期累计为空表示持续累计（PRD 3.4.13.3）
        balance.setExpireDate(resolveManualExpireDate(orgId, leaveType, employee.getEntryDate(), grantDate));
        balance.setSource(HrAttBalanceSourceEnum.MANUAL.getCode());
        // 手动增加每条独立雪花 source_id，允许同员工多笔
        balance.setSourceId(IdWorker.getId());
        balance.setRemark(reqVo.getRemark());
        balance.setOrgId(orgId);
        balance.setTenantId(user.getTenantId());
        balance.setCreateBy(user.getUserId());
        balance.setCreateTime(now);
        balance.setUpdateBy(user.getUserId());
        balance.setUpdateTime(now);
        save(balance);
        insertChangeLog(balance, HrAttBalanceChangeEnum.INCREASE, changeMinutes, BIZ_TYPE_ADMIN,
                balance.getSourceId(), user, reqVo.getRemark());
        return balance.getId();
    }

    /**
     * 减少余额：新增一条负数量手动批次并记调减流水（不平摊到既有批次，可独立追述/撤回；
     * 前置校验全部生效批次可调减总额不小于本次量，避免可用余额为负）。
     *
     * @param orgId         组织ID
     * @param leaveType     假期类型
     * @param employee      员工行
     * @param reqVo         调整请求
     * @param changeMinutes 折算后的分钟数
     * @param user          操作人
     * @return 新建的负数量批次ID
     */
    private Long decreaseBalance(Long orgId, HrAttLeaveType leaveType, HrAttGrantEmployeeDto employee,
                                 HrAttBalanceLeaveAdjustReqVo reqVo, int changeMinutes, SimpleUserInfo user) {
        Date grantDate = DateUtil.beginOfDay(reqVo.getGrantDate());
        // 员工锁内锁定全部有效批次（含负数量批次），按带符号净额校验：无锁 SUM 会被并发调减或请假冻结穿透
        int available = activeNetMinutes(orgId, employee.getEmployeeId(), employee.getUserId(), leaveType.getId());
        if (changeMinutes > available) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_DECREASE_OVERFLOW);
        }
        Date now = new Date();
        HrAttLeaveBalance balance = new HrAttLeaveBalance();
        balance.setUserId(employee.getUserId());
        balance.setEmployeeId(employee.getEmployeeId());
        balance.setLeaveTypeId(leaveType.getId());
        balance.setPeriodKey(manualPeriodKey(grantDate));
        balance.setTotalMinutes(-changeMinutes);
        balance.setRemainMinutes(-changeMinutes);
        balance.setAdjustType(HrAttBalanceAdjustDirectionEnum.DECREASE.getCode());
        balance.setStatus(HrAttBalanceStatusEnum.ACTIVE.getCode());
        balance.setGrantDate(grantDate);
        // 过期日期与调增对称：按发放时规则计算，到期累计为空表示持续累计
        balance.setExpireDate(resolveManualExpireDate(orgId, leaveType, employee.getEntryDate(), grantDate));
        balance.setSource(HrAttBalanceSourceEnum.MANUAL.getCode());
        // 每条调减独立雪花 source_id，允许同员工多笔
        balance.setSourceId(IdWorker.getId());
        balance.setRemark(reqVo.getRemark());
        balance.setOrgId(orgId);
        balance.setTenantId(user.getTenantId());
        balance.setCreateBy(user.getUserId());
        balance.setCreateTime(now);
        balance.setUpdateBy(user.getUserId());
        balance.setUpdateTime(now);
        save(balance);
        insertChangeLog(balance, HrAttBalanceChangeEnum.DECREASE, -changeMinutes, BIZ_TYPE_ADMIN,
                balance.getSourceId(), user, reqVo.getRemark());
        return balance.getId();
    }

    /**
     * 单批次可用数量：剩余公式已扣除审批中冻结，不得再次扣减冻结。
     *
     * <p>仅用于单批次上限；负数量批次在此被截为 0，员工总净额必须另用 {@link #activeNetMinutes} 校验。</p>
     *
     * @param batch 余额批次
     * @return 可调减分钟数
     */
    private int batchAvailable(HrAttLeaveBalance batch) {
        return Math.max(0, remainOf(batch));
    }

    /**
     * 锁定并汇总员工指定假期全部有效批次的带符号净额（手动调减形成的负数量批次参与抵扣）。
     *
     * <p>调用方须已持有员工锁；返回后批次行保持 FOR UPDATE 直到事务结束。无档案历史批次沿用按用户归属。</p>
     *
     * @param orgId       组织ID
     * @param employeeId  员工档案ID，可空
     * @param userId      组织用户ID，无档案历史批次按此归属
     * @param leaveTypeId 假期类型ID
     * @return 带符号净额（分钟）
     */
    private int activeNetMinutes(Long orgId, Long employeeId, Long userId, Long leaveTypeId) {
        List<HrAttLeaveBalance> batches = JHLongUtil.isNotNullOrZero(employeeId)
                ? baseMapper.selectActiveForUpdate(orgId, employeeId, leaveTypeId)
                : baseMapper.selectAvailableForUpdate(orgId, userId, leaveTypeId);
        return batches.stream().mapToInt(this::remainOf).sum();
    }

    /**
     * 批次是否有可定位的所属人（员工档案或组织账号）；两者皆空的历史孤儿批次无法按主体汇总净额。
     */
    private boolean hasBalanceOwner(Long employeeId, Long userId) {
        return JHLongUtil.isNotNullOrZero(employeeId) || JHLongUtil.isNotNullOrZero(userId);
    }

    /**
     * 调休按有效月数计算，普通假/年假按发放规则计算；到期累计返回空。
     *
     * @param orgId     组织ID
     * @param leaveType 假期类型
     * @param entryDate 员工入职日期，普通假/年假缺失时返回空，调休不依赖此值
     * @param grantDate 发放日期
     * @return 过期日期，空表示持续累计
     */
    private Date resolveManualExpireDate(Long orgId, HrAttLeaveType leaveType, Date entryDate, Date grantDate) {
        if (Objects.equals(leaveType.getTemplateType(), HrAttLeaveTemplateTypeEnum.COMPENSATORY.getCode())) {
            // 调休没有周期发放规则，且有效期不依赖员工入职日期。
            return resolveCompExpireDate(leaveType, grantDate);
        }
        if (entryDate == null) {
            return null;
        }
        HrAttLeaveGrantRule rule = grantRuleService.listByLeaveTypeId(leaveType.getId(), orgId).stream()
                .findFirst()
                .orElse(null);
        if (rule == null) {
            return null;
        }
        HrAttGrantPeriodDto period = calculateService.resolvePeriodAt(rule, entryDate, grantDate);
        return calculateService.resolveExpireDate(rule, period);
    }

    /**
     * 撤回假期余额批次（仅手动发放且未使用、未冻结时可撤回，PRD 3.4.13.3）。
     *
     * <p>假期已停用时只读不可撤回；撤回后员工该假期总净额不得为负；撤回写入冲销流水。</p>
     *
     * @param reqVo 撤回请求
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> revoke(HrAttBalanceRevokeReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        HrAttLeaveBalance owned = getById(reqVo.getBalanceId());
        if (owned == null || !Objects.equals(owned.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 1. 先锁员工再锁批次：与请假冻结、后台调整共用同一员工串行边界，锁内重读批次
        useTransferService.lockOwner(orgId, owned.getEmployeeId(), owned.getUserId());
        HrAttLeaveBalance balance = lockApplyBalance(orgId, owned.getId());
        if (balance == null) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 2. 假期必须仍为启用且限额：历史停用假期只读，不可撤回（PRD 1289）
        HrAttLeaveType leaveType = validateLeaveType(orgId, balance.getLeaveTypeId());
        // 3. 仅手动发放且未使用、未冻结的生效批次可撤回
        if (!Objects.equals(balance.getStatus(), HrAttBalanceStatusEnum.ACTIVE.getCode())
                || !Objects.equals(balance.getSource(), HrAttBalanceSourceEnum.MANUAL.getCode())
                || (balance.getUsedMinutes() != null && balance.getUsedMinutes() > NumberConstants.ZERO)
                || (balance.getFrozenMinutes() != null && balance.getFrozenMinutes() > NumberConstants.ZERO)) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_REVOKE_FORBID);
        }
        // 4. 撤回后该员工该假期总净额不得为负：正批次撤回会整体移除其剩余，存在负数量批次时必须拦截
        //    （无归属的历史孤儿批次没有可汇总的同主体批次，跳过净额校验）
        if (hasBalanceOwner(balance.getEmployeeId(), balance.getUserId())
                && activeNetMinutes(orgId, balance.getEmployeeId(), balance.getUserId(), balance.getLeaveTypeId())
                - remainOf(balance) < NumberConstants.ZERO) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_NET_NEGATIVE);
        }
        balance.setStatus(HrAttBalanceStatusEnum.REVOKED.getCode());
        balance.setUpdateBy(user.getUserId());
        balance.setUpdateTime(new Date());
        if (StrUtil.isNotBlank(reqVo.getRemark())) {
            balance.setRemark(reqVo.getRemark());
        }
        // 仅改撤回字段，且校验读到的数量快照，避免并发使用/调整后仍撤回或覆盖余额。
        boolean updated = update(new LambdaUpdateWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getId, balance.getId())
                .eq(HrAttLeaveBalance::getOrgId, orgId)
                .eq(HrAttLeaveBalance::getStatus, HrAttBalanceStatusEnum.ACTIVE.getCode())
                .eq(HrAttLeaveBalance::getSource, HrAttBalanceSourceEnum.MANUAL.getCode())
                .eq(HrAttLeaveBalance::getRemainMinutes, balance.getRemainMinutes())
                .eq(HrAttLeaveBalance::getTotalMinutes, balance.getTotalMinutes())
                .and(wrapper -> wrapper.isNull(HrAttLeaveBalance::getUsedMinutes)
                        .or().eq(HrAttLeaveBalance::getUsedMinutes, 0))
                .and(wrapper -> wrapper.isNull(HrAttLeaveBalance::getFrozenMinutes)
                        .or().eq(HrAttLeaveBalance::getFrozenMinutes, 0))
                .set(HrAttLeaveBalance::getStatus, balance.getStatus())
                .set(HrAttLeaveBalance::getUpdateBy, balance.getUpdateBy())
                .set(HrAttLeaveBalance::getUpdateTime, balance.getUpdateTime())
                .set(StrUtil.isNotBlank(reqVo.getRemark()), HrAttLeaveBalance::getRemark, reqVo.getRemark()));
        if (!updated) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_REVOKE_FORBID);
        }
        // 5. 撤回写冲销流水：按被移除的批次剩余记反向变动，使该批次流水合计归零、与 remain_minutes 可对账
        insertChangeLog(balance, HrAttBalanceChangeEnum.REVOKE, -remainOf(balance), BIZ_TYPE_ADMIN,
                balance.getSourceId(), user,
                StrUtil.isBlank(reqVo.getRemark()) ? "撤回手动批次" : "撤回手动批次：" + reqVo.getRemark());
        saveBatchOperationLog(balance, leaveType, false, reqVo.getRemark());
        return BaseResult.ofSuccess();
    }

    // ==================== 私有方法 ====================

    /**
     * 查询组织内启用且限额的假期类型。
     *
     * @param orgId 组织ID
     * @return 假期类型列表
     */
    private List<HrAttLeaveType> listEnabledLimitedLeaveTypes(Long orgId) {
        return leaveTypeService.list(new LambdaQueryWrapper<HrAttLeaveType>()
                .eq(HrAttLeaveType::getOrgId, orgId)
                .eq(HrAttLeaveType::getStatus, EnableDisableEnum.ENABLE.getValue())
                .eq(HrAttLeaveType::getLimitFlag, NumberConstants.INTEGER_ONE));
    }

    /**
     * 按适用条件组过滤员工（组间或、组内不同类型且、同类型多值或；无条件组=全部）。
     *
     * @param orgId       组织ID
     * @param leaveTypeId 假期类型ID
     * @param employees   候选员工列表
     * @return 命中员工列表
     */
    private List<HrAttGrantEmployeeDto> filterScopeEmployees(Long orgId, Long leaveTypeId,
                                                             List<HrAttGrantEmployeeDto> employees) {
        List<HrAttLeaveScopeGroup> groups = scopeGroupService.listByLeaveTypeId(leaveTypeId, orgId);
        if (CollUtil.isEmpty(groups)) {
            return employees;
        }
        List<HrAttLeaveScopeCond> conds = scopeCondService.listByLeaveTypeId(leaveTypeId, orgId);
        // 按组归集条件
        Map<Long, List<HrAttLeaveScopeCond>> condByGroup = conds.stream()
                .collect(Collectors.groupingBy(HrAttLeaveScopeCond::getGroupId));
        // 部门展开：与申请类型列表共用部门父子关系（根部门上级为 null，内部用 HashMap 装载）
        Map<Long, Long> parentMap = eligibilityService.loadDepartmentParentMap(orgId);
        return employees.stream().filter(emp -> groups.stream().anyMatch(group -> {
            List<HrAttLeaveScopeCond> groupConds = condByGroup.getOrDefault(group.getId(), Collections.emptyList());
            // 与申请类型列表、提交校验共用匹配逻辑，避免多选条件在发放时口径不一致。
            return eligibilityService.matchesConditionGroup(groupConds, emp, parentMap);
        })).collect(Collectors.toList());
    }

    /**
     * 将SQL聚合出的角色文本转换为条件匹配使用的角色ID集合。
     *
     * @param employee 员工条件匹配投影
     */
    private void parseRoleIds(HrAttGrantEmployeeDto employee) {
        if (StrUtil.isBlank(employee.getRoleIdsText())) {
            employee.setRoleIds(Collections.emptyList());
            return;
        }
        List<Long> roleIds = new ArrayList<>();
        for (String value : StrUtil.splitTrim(employee.getRoleIdsText(), ',')) {
            try {
                roleIds.add(Long.valueOf(value));
            } catch (NumberFormatException ignored) {
                // 无法解析的角色值不影响其他合法条件匹配。
            }
        }
        employee.setRoleIds(roleIds);
    }

    /**
     * 校验假期类型（启用且限额）。
     *
     * @param orgId       组织ID
     * @param leaveTypeId 假期类型ID
     * @return 假期类型
     */
    private HrAttLeaveType validateLeaveType(Long orgId, Long leaveTypeId) {
        HrAttLeaveType leaveType = leaveTypeService.getOne(new LambdaQueryWrapper<HrAttLeaveType>()
                .eq(HrAttLeaveType::getId, leaveTypeId)
                .eq(HrAttLeaveType::getOrgId, orgId));
        if (!enabledLimited(leaveType)) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_LEAVE_TYPE_INVALID);
        }
        return leaveType;
    }

    private boolean enabledLimited(HrAttLeaveType leaveType) {
        return leaveType != null
                && Objects.equals(leaveType.getStatus(), EnableDisableEnum.ENABLE.getValue())
                && Objects.equals(leaveType.getLimitFlag(), NumberConstants.INTEGER_ONE);
    }

    /**
     * 按到期日优先冻结请假申请的余额。
     *
     * <p>冻结明细以余额流水的 {@code balanceId + bizType + bizId} 保存，后续审批通过、
     * 驳回仍操作原冻结批次；取消按原消费叠加显式迁移后的分摊退款，不重新按到期日分配。</p>
     *
     * <p>驳回回草稿后可再次提交，冻结随轮次反复；幂等只看当前轮次的冻结段
     * （见 {@link #currentRoundFreezeLogs}），历史轮次已终结的冻结流水不阻断新一轮冻结。</p>
     *
     * @param orgId       组织ID
     * @param userId      考勤业务主体用户ID
     * @param leaveTypeId 假期类型ID
     * @param minutes     需要冻结的分钟数
     * @param applyId     考勤申请ID
     * @param operator    操作人，系统任务可为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeForApply(Long orgId, Long userId, Long leaveTypeId, int minutes,
                               Long applyId, SimpleUserInfo operator) {
        if (minutes <= NumberConstants.ZERO) {
            return;
        }
        useTransferService.lockOwner(orgId, userId);
        List<HrAttLeaveBalanceLog> frozenLogs = currentRoundFreezeLogs(orgId, applyId);
        if (CollUtil.isNotEmpty(frozenLogs)) {
            // 当前轮次已冻结，重复提交幂等跳过
            log.info("请假余额冻结幂等跳过（当前轮次已存在冻结段），applyId={}，冻结流水数={}，冻结总分钟数={}",
                    applyId, frozenLogs.size(), roundFrozenMinutes(frozenLogs));
            return;
        }
        freezeBalanceQuantity(orgId, userId, leaveTypeId, minutes, applyId, BIZ_TYPE_LEAVE_APPLY,
                operator, "请假申请冻结");
    }

    /**
     * 按到期顺序冻结指定数量；冻结前先校验全部有效批次的带符号净额，手动调减形成的负数量批次必须参与抵扣。
     */
    private void freezeBalanceQuantity(Long orgId, Long userId, Long leaveTypeId, int minutes, Long applyId,
                                       int bizType, SimpleUserInfo operator, String remark) {
        List<HrAttLeaveBalance> balances = baseMapper.selectAvailableForUpdate(orgId, userId, leaveTypeId);
        log.info("余额冻结开始，bizType={}，applyId={}，leaveTypeId={}，需要={}分钟，候选批次={}",
                bizType, applyId, leaveTypeId, minutes, batchSummary(balances));
        // 请假与加班取消共用同一口径：循环内逐批次取可用量会跳过负数量批次，必须先按带符号合计拦截，
        // 否则正批次足额但总净额不足时仍会冻结成功，审批通过后员工净额为负。
        if (balances.stream().mapToLong(this::remainOf).sum() < minutes) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_BALANCE_INSUFFICIENT);
        }
        int remain = minutes;
        for (HrAttLeaveBalance balance : balances) {
            // 请假与加班取消共用可用量，审批中占用只在剩余公式中扣除一次。
            int available = batchAvailable(balance);
            if (available <= NumberConstants.ZERO) {
                continue;
            }
            int take = Math.min(available, remain);
            balance.setFrozenMinutes(sumMinutes(zero(balance.getFrozenMinutes()), take));
            balance.setRemainMinutes(remainOf(balance));
            fillBalanceUpdater(balance, operator);
            updateById(balance);
            insertChangeLog(balance, HrAttBalanceChangeEnum.FREEZE, -take, bizType,
                    applyId, operator, remark);
            log.info("余额冻结批次明细，bizType={}，applyId={}，balanceId={}，本批冻结={}分钟，冻结后剩余={}分钟",
                    bizType, applyId, balance.getId(), take, balance.getRemainMinutes());
            remain -= take;
            if (remain == NumberConstants.ZERO) {
                break;
            }
        }
        if (remain > NumberConstants.ZERO) {
            log.warn("余额冻结不足，bizType={}，applyId={}，leaveTypeId={}，缺口={}分钟",
                    bizType, applyId, leaveTypeId, remain);
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_BALANCE_INSUFFICIENT);
        }
    }

    /**
     * 将申请当前轮次已冻结的余额转为已使用。该动作只兑换冻结额度，不再次校验可用余额。
     *
     * <p>兑换产生的 USE 流水终结当前冻结段，审批事件重试时当前轮冻结段为空，天然幂等。</p>
     *
     * @param apply    已加锁的申请
     * @param operator 操作人，系统任务可为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void consumeFrozenForApply(HrAttApply apply, SimpleUserInfo operator) {
        Long orgId = apply.getOrgId();
        Long applyId = apply.getId();
        useTransferService.lockOwner(orgId, apply.getUserId());
        List<HrAttLeaveBalanceLog> frozenLogs = currentRoundFreezeLogs(orgId, applyId);
        if (CollUtil.isEmpty(frozenLogs)) {
            log.info("请假冻结转已用幂等跳过（当前轮次无冻结段），applyId={}", applyId);
            return;
        }
        log.info("请假冻结转已用开始，applyId={}，当前轮冻结流水数={}，冻结总分钟数={}",
                applyId, frozenLogs.size(), roundFrozenMinutes(frozenLogs));
        for (HrAttLeaveBalanceLog frozenLog : frozenLogs) {
            HrAttLeaveBalance balance = lockApplyBalance(orgId, frozenLog.getBalanceId());
            int amount = Math.abs(zero(frozenLog.getChangeMinutes()));
            if (balance == null || zero(balance.getFrozenMinutes()) < amount) {
                log.warn("请假冻结转已用校验失败，applyId={}，balanceId={}，流水冻结={}分钟，批次冻结余额={}",
                        applyId, frozenLog.getBalanceId(), amount,
                        balance == null ? "批次不存在" : String.valueOf(zero(balance.getFrozenMinutes())));
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_BALANCE_INSUFFICIENT);
            }
            int frozenBefore = zero(balance.getFrozenMinutes());
            balance.setFrozenMinutes(frozenBefore - amount);
            balance.setUsedMinutes(zero(balance.getUsedMinutes()) + amount);
            balance.setRemainMinutes(remainOf(balance));
            fillBalanceUpdater(balance, operator);
            updateById(balance);
            // 冻结转已用不改变剩余可用额；0 用于保持批次流水与 remain_minutes 可对账。
            insertChangeLog(balance, HrAttBalanceChangeEnum.USE, NumberConstants.ZERO, BIZ_TYPE_LEAVE_APPLY,
                    applyId, operator, "请假申请审批通过，冻结转已用：" + amount + "分钟");
            log.info("请假冻结转已用批次明细，applyId={}，balanceId={}，转用={}分钟，冻结={}→{}分钟，累计已用={}分钟",
                    applyId, balance.getId(), amount, frozenBefore, zero(balance.getFrozenMinutes()),
                    zero(balance.getUsedMinutes()));
        }
    }

    /**
     * 释放审批拒绝、撤回或取消申请的冻结余额，只释放当前轮次的冻结段。
     *
     * <p>释放产生的 RELEASE 流水终结当前冻结段，重复调用幂等跳过；历史轮次已释放的
     * 冻结流水不参与本轮释放，避免跨轮双重释放。</p>
     *
     * @param apply    已加锁的申请
     * @param operator 操作人，系统任务可为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void releaseFrozenForApply(HrAttApply apply, SimpleUserInfo operator) {
        Long orgId = apply.getOrgId();
        Long applyId = apply.getId();
        useTransferService.lockOwner(orgId, apply.getUserId());
        List<HrAttLeaveBalanceLog> frozenLogs = currentRoundFreezeLogs(orgId, applyId);
        if (CollUtil.isEmpty(frozenLogs)) {
            log.info("请假冻结释放幂等跳过（当前轮次无冻结段），applyId={}", applyId);
            return;
        }
        log.info("请假冻结释放开始，applyId={}，当前轮冻结流水数={}，冻结总分钟数={}",
                applyId, frozenLogs.size(), roundFrozenMinutes(frozenLogs));
        for (HrAttLeaveBalanceLog frozenLog : frozenLogs) {
            HrAttLeaveBalance balance = lockApplyBalance(orgId, frozenLog.getBalanceId());
            int amount = Math.abs(zero(frozenLog.getChangeMinutes()));
            if (balance == null || zero(balance.getFrozenMinutes()) < amount) {
                log.warn("请假冻结释放校验失败，applyId={}，balanceId={}，流水冻结={}分钟，批次冻结余额={}",
                        applyId, frozenLog.getBalanceId(), amount,
                        balance == null ? "批次不存在" : String.valueOf(zero(balance.getFrozenMinutes())));
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_BALANCE_INSUFFICIENT);
            }
            int frozenBefore = zero(balance.getFrozenMinutes());
            balance.setFrozenMinutes(frozenBefore - amount);
            balance.setRemainMinutes(remainOf(balance));
            fillBalanceUpdater(balance, operator);
            updateById(balance);
            insertChangeLog(balance, HrAttBalanceChangeEnum.RELEASE, amount, BIZ_TYPE_LEAVE_APPLY,
                    applyId, operator, "请假申请终止，释放冻结");
            log.info("请假冻结释放批次明细，applyId={}，balanceId={}，释放={}分钟，冻结={}→{}分钟",
                    applyId, balance.getId(), amount, frozenBefore, zero(balance.getFrozenMinutes()));
        }
        log.info("请假冻结释放完成，applyId={}，释放流水数={}，释放总分钟数={}",
                applyId, frozenLogs.size(), roundFrozenMinutes(frozenLogs));
    }

    /**
     * 按原审批轮次叠加消费迁移后的有效分摊退回已取消请假。
     *
     * <p>保留原冻结历史；加班取消引起的消费转移计入退款归属，避免退回已撤回批次。</p>
     *
     * @param apply    已加锁的申请
     * @param operator 操作人，系统任务可为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void refundByOriginalBatches(HrAttApply apply, SimpleUserInfo operator) {
        Long orgId = apply.getOrgId();
        Long applyId = apply.getId();
        useTransferService.lockOwner(orgId, apply.getUserId());
        if (CollUtil.isNotEmpty(operationLogs(orgId, applyId, HrAttBalanceChangeEnum.REFUND))) {
            return;
        }
        Map<Long, Integer> usage = useTransferService.currentUsage(orgId, applyId);
        for (Map.Entry<Long, Integer> entry : usage.entrySet()) {
            HrAttLeaveBalance balance = lockApplyBalance(orgId, entry.getKey());
            int amount = entry.getValue();
            if (balance == null || zero(balance.getUsedMinutes()) - zero(balance.getRefundMinutes()) < amount) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_BALANCE_INSUFFICIENT);
            }
            balance.setRefundMinutes(sumMinutes(zero(balance.getRefundMinutes()), amount));
            balance.setRemainMinutes(remainOf(balance));
            fillBalanceUpdater(balance, operator);
            updateById(balance);
            insertChangeLog(balance, HrAttBalanceChangeEnum.REFUND, amount, BIZ_TYPE_LEAVE_APPLY,
                    applyId, operator, "请假整单取消，按当前有效消费批次退回");
        }
    }

    /**
     * 锁定原余额批次，防止不同申请并发修改时覆盖冻结、已用或退回数量。
     */
    private HrAttLeaveBalance lockApplyBalance(Long orgId, Long balanceId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getId, balanceId)
                .eq(HrAttLeaveBalance::getOrgId, orgId)
                .last("FOR UPDATE"));
    }

    /**
     * 按逐日结算快照逐目标兑现调休；旧申请维持原算法，任何目标失败回滚整笔发放。
     * 调用方须持有申请行锁，和取消发起、取消事件共用同一串行边界。
     *
     * @return 工作日预发调休按实际分钟回扣时，因原发放量已被使用或冻结而未能回扣的分钟（异常差额）
     */
    @Transactional(rollbackFor = Exception.class)
    public int grantForOvertimeComp(HrAttApply apply, HrAttOvertime overtime) {
        if (!Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())) {
            return 0;
        }
        useTransferService.lockOwner(apply.getOrgId(), apply.getUserId());
        HrAttOvertimeSettlementSnapshotDto snapshot = HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
        Map<Long, Integer> minutesByLeave = new TreeMap<>();
        // 工作日审批时已按申请分钟预发，日结回扣不足时只记异常差额，不阻断打卡落库。
        Set<Long> tolerantLeaves = new HashSet<>();
        boolean reconcile = false;
        if (snapshot != null) {
            for (HrAttOvertimeSettlementDayDto day : snapshot.getDays()) {
                if (!Objects.equals(day.getSettleType(), 2)) {
                    continue;
                }
                int minutes = day.getCompMinutes();
                if (HrAttApplyOvertimeService.usesActualSettlement(overtime, day)) {
                    reconcile = true;
                    minutes = HrAttApplyOvertimeService.payableCompMinutes(overtime, day);
                    if (Integer.valueOf(1).equals(day.getDateType())) {
                        tolerantLeaves.add(day.getCompLeaveTypeId());
                    }
                }
                minutesByLeave.merge(day.getCompLeaveTypeId(), minutes, this::sumMinutes);
            }
        } else if (Objects.equals(overtime.getSettleType(), 2)
                && JHLongUtil.isNotNullOrZero(overtime.getCompLeaveTypeId())
                && overtime.getCompRatio() != null && overtime.getCompRatio().signum() > 0
                && apply.getDurationMinutes() != null && apply.getDurationMinutes() > 0) {
            // 历史已提交申请不套新规则，仍按自然分钟及原30分钟入账精度处理。
            int minutes;
            try {
                minutes = BigDecimal.valueOf(apply.getDurationMinutes()).multiply(overtime.getCompRatio())
                        .divide(BigDecimal.valueOf(COMP_STEP_MINUTES), 0, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(COMP_STEP_MINUTES)).intValueExact();
            } catch (ArithmeticException exception) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
            }
            if (minutes > 0) {
                minutesByLeave.put(overtime.getCompLeaveTypeId(), minutes);
            }
        }
        boolean cancelling = Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.PENDING.getCode());
        if (reconcile) {
            Map<Long, Integer> issued = issuedOvertimeMinutes(apply);
            if (cancelling && minutesByLeave.entrySet().stream()
                    .anyMatch(entry -> entry.getValue() < issued.getOrDefault(entry.getKey(), 0))) {
                finishOvertimeCancel(apply, null, true);
            }
        }
        int pendingDeduct = 0;
        for (Map.Entry<Long, Integer> entry : minutesByLeave.entrySet()) {
            pendingDeduct += grantOvertimeTarget(apply, entry.getKey(), entry.getValue(), reconcile,
                    tolerantLeaves.contains(entry.getKey()));
        }
        if (cancelling) {
            // 取消先发起、审批发放事件后到达时，新发额度同事务纳入预占，不能留下未预占的可用额。
            reserveForOvertimeCancel(apply, null);
        }
        return pendingDeduct;
    }

    /**
     * 按申请和目标假期防重，不因目标配置被修改而重新计算历史结算分钟。
     *
     * @param tolerant 回扣不足时是否只记异常差额而不阻断，仅用于工作日预发后的差额回扣
     * @return 未能回扣的调休分钟
     */
    private int grantOvertimeTarget(HrAttApply apply, Long leaveTypeId, int compMinutes,
                                    boolean reconcile, boolean tolerant) {
        HrAttLeaveBalance existing = getOne(new LambdaQueryWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getOrgId, apply.getOrgId())
                .eq(HrAttLeaveBalance::getUserId, apply.getUserId())
                .eq(HrAttLeaveBalance::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeaveBalance::getSource, HrAttBalanceSourceEnum.OVERTIME_TRANSFER.getCode())
                .eq(HrAttLeaveBalance::getSourceId, apply.getId()).last("FOR UPDATE"));
        if (existing != null) {
            int delta = compMinutes - zero(existing.getTotalMinutes());
            if (reconcile && delta != 0) {
                return reconcileOvertimeTarget(apply, existing, compMinutes, delta, tolerant);
            }
            return 0;
        }
        if (compMinutes == 0) {
            return 0;
        }
        HrAttLeaveType leaveType = leaveTypeService.lockReferenceType(apply.getTenantId(), apply.getOrgId(), leaveTypeId);
        if (leaveType == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
        }
        Date grantDate = DateUtil.beginOfDay(new Date());
        HrAttLeaveBalance balance = new HrAttLeaveBalance();
        balance.setUserId(apply.getUserId());
        balance.setEmployeeId(apply.getEmployeeId());
        balance.setLeaveTypeId(leaveTypeId);
        // 开始月份固定幂等周期，事件跨月重试不能生成第二笔。
        balance.setPeriodKey(manualPeriodKey(apply.getStartTime()));
        balance.setTotalMinutes(compMinutes);
        balance.setRemainMinutes(compMinutes);
        balance.setAdjustType(HrAttBalanceAdjustDirectionEnum.INCREASE.getCode());
        balance.setStatus(HrAttBalanceStatusEnum.ACTIVE.getCode());
        balance.setGrantDate(grantDate);
        balance.setExpireDate(resolveCompExpireDate(leaveType, grantDate));
        balance.setSource(HrAttBalanceSourceEnum.OVERTIME_TRANSFER.getCode());
        balance.setSourceId(apply.getId());
        balance.setRemark("加班转入：" + apply.getBillCode());
        balance.setOrgId(apply.getOrgId());
        balance.setTenantId(apply.getTenantId());
        balance.setCreateTime(new Date());
        save(balance);
        insertChangeLog(balance, HrAttBalanceChangeEnum.GRANT, compMinutes, BIZ_TYPE_OVERTIME_SETTLE,
                apply.getId(), null, "加班转调休，申请单号：" + apply.getBillCode());
        return 0;
    }

    /**
     * 同一申请、同一目标假期按已入账与实际应入账的差额调整。
     *
     * @param tolerant 回扣不足时是否只记异常差额而不阻断：只回扣可用与已过期部分，缺口留给人工处理
     * @return 未能回扣的调休分钟
     */
    private int reconcileOvertimeTarget(HrAttApply apply, HrAttLeaveBalance batch, int minutes, int delta,
                                        boolean tolerant) {
        int shortfall = 0;
        if (tolerant && delta < 0) {
            // 已过期部分随发放量同额调减、不改变可用余额；其余只能从当前可用量回扣。
            int recoverable = Math.max(0, remainOf(batch)) + zero(batch.getExpiredMinutes());
            shortfall = Math.max(0, -delta - recoverable);
            minutes += shortfall;
            delta += shortfall;
        }
        batch.setTotalMinutes(minutes);
        if (batch.getExpireDate() != null && batch.getExpireDate().before(DateUtil.beginOfDay(new Date()))) {
            batch.setExpiredMinutes(Math.max(0, Math.addExact(zero(batch.getExpiredMinutes()), delta)));
        }
        int remain = remainOf(batch);
        if (remain < 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_BALANCE_INSUFFICIENT);
        }
        batch.setRemainMinutes(remain);
        fillBalanceUpdater(batch, null);
        updateById(batch);
        if (shortfall > 0) {
            log.warn("加班调休差额未能全额回扣，applyId={}，balanceId={}，leaveTypeId={}，未回扣={}分钟",
                    apply.getId(), batch.getId(), batch.getLeaveTypeId(), shortfall);
        }
        if (delta == 0) {
            // 回扣量为零不写流水：零金额调减会被加班取消兑现误认作已处理。
            return shortfall;
        }
        // 系统差额流水与取消预占流水分开，避免误终结取消轮次。
        insertChangeLog(batch, delta > 0 ? HrAttBalanceChangeEnum.INCREASE : HrAttBalanceChangeEnum.DECREASE,
                delta, BIZ_TYPE_SYSTEM, apply.getId(), null, "按实际加班结算，申请单号：" + apply.getBillCode()
                        + (shortfall > 0 ? "；原发放调休已使用或冻结，未能回扣" + shortfall + "分钟" : ""));
        return shortfall;
    }

    /**
     * 为加班整单取消预占实际已发放量；各目标假期在同一事务中足额冻结。
     * 预占优先锁定本加班单自身发放的来源批次，来源批次被在途请假冻结时拦截取消；
     * 原发放批次可能已经使用或过期，取消量取原发放量，缺口从该假期当前可用批次按到期顺序补足。
     */
    @Transactional(rollbackFor = Exception.class)
    public void reserveForOvertimeCancel(HrAttApply apply, SimpleUserInfo operator) {
        if (!Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())) {
            return;
        }
        useTransferService.lockOwner(apply.getOrgId(), apply.getUserId());
        reserveOvertimeCancelQuantities(apply, operator);
    }

    /**
     * 原实际批次为数量依据，不读取当前规则、当前比例或假期单位。
     *
     * <p>预占优先锁定本加班单自身发放的来源批次（source=OVERTIME_TRANSFER，source_id=申请ID），
     * 避免按到期顺序扣掉最早到期的其他调休、把本单长有效期调休留在账上；来源批次已被
     * 休掉或过期的缺口，再按到期顺序从其他有效批次补扣，补扣额同时承接消费迁移容量。</p>
     */
    private void reserveOvertimeCancelQuantities(HrAttApply apply, SimpleUserInfo operator) {
        Map<Long, Integer> issued = issuedOvertimeMinutes(apply);
        Map<Long, Integer> reserved = new TreeMap<>();
        for (HrAttLeaveBalanceLog frozen : currentRoundFreezeLogs(apply.getOrgId(), apply.getId(), BIZ_TYPE_OVERTIME_SETTLE)) {
            reserved.merge(frozen.getLeaveTypeId(), Math.abs(zero(frozen.getChangeMinutes())), this::sumMinutes);
        }
        for (Map.Entry<Long, Integer> entry : reserved.entrySet()) {
            if (entry.getValue() > issued.getOrDefault(entry.getKey(), 0)) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
            }
        }
        for (Map.Entry<Long, Integer> entry : issued.entrySet()) {
            int additional = entry.getValue() - reserved.getOrDefault(entry.getKey(), 0);
            if (additional > 0) {
                int residual = freezeFromOvertimeSource(apply, entry.getKey(), additional, operator);
                if (residual > 0) {
                    freezeBalanceQuantity(apply.getOrgId(), apply.getUserId(), entry.getKey(), residual, apply.getId(),
                            BIZ_TYPE_OVERTIME_SETTLE, operator, "加班取消预占，申请单号：" + apply.getBillCode());
                }
            }
        }
    }

    /**
     * 加班取消预占优先锁定本加班单自身发放的来源批次，返回未锁足的剩余分钟数。
     *
     * <p>来源批次存在在途请假冻结（frozen_minutes &gt; 0）时直接拦截：此时吊销与消费迁移
     * 都无法闭环，须先撤回关联请假单再发起取消；审批期间新出现的冻结由
     * {@link #consumeForOvertimeCancel} 在兑现前兜底拦截。</p>
     */
    private int freezeFromOvertimeSource(HrAttApply apply, Long leaveTypeId, int minutes, SimpleUserInfo operator) {
        List<HrAttLeaveBalance> sources = list(new LambdaQueryWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getOrgId, apply.getOrgId())
                .eq(HrAttLeaveBalance::getUserId, apply.getUserId())
                .eq(HrAttLeaveBalance::getSource, HrAttBalanceSourceEnum.OVERTIME_TRANSFER.getCode())
                .eq(HrAttLeaveBalance::getSourceId, apply.getId())
                .eq(HrAttLeaveBalance::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeaveBalance::getStatus, HrAttBalanceStatusEnum.ACTIVE.getCode())
                .orderByAsc(HrAttLeaveBalance::getId).last("FOR UPDATE"));
        log.info("加班取消来源批次预占，applyId={}，leaveTypeId={}，需要={}分钟，来源批次={}",
                apply.getId(), leaveTypeId, minutes, batchSummary(sources));
        int remain = minutes;
        for (HrAttLeaveBalance source : sources) {
            if (zero(source.getFrozenMinutes()) > 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_CANCEL_COMP_FROZEN,
                        zero(source.getFrozenMinutes()));
            }
            int available = batchAvailable(source);
            if (available <= NumberConstants.ZERO) {
                continue;
            }
            int take = Math.min(available, remain);
            source.setFrozenMinutes(sumMinutes(zero(source.getFrozenMinutes()), take));
            source.setRemainMinutes(remainOf(source));
            fillBalanceUpdater(source, operator);
            updateById(source);
            insertChangeLog(source, HrAttBalanceChangeEnum.FREEZE, -take, BIZ_TYPE_OVERTIME_SETTLE,
                    apply.getId(), operator, "加班取消预占（本单发放批次），申请单号：" + apply.getBillCode());
            log.info("加班取消来源批次预占明细，applyId={}，balanceId={}，本批冻结={}分钟，冻结后剩余={}分钟",
                    apply.getId(), source.getId(), take, source.getRemainMinutes());
            remain -= take;
            if (remain == NumberConstants.ZERO) {
                break;
            }
        }
        return remain;
    }

    /**
     * 汇总原加班转入批次总额，后续已用、冻结、过期或调减均不改变原生成量。
     */
    private Map<Long, Integer> issuedOvertimeMinutes(HrAttApply apply) {
        Map<Long, Integer> issued = new TreeMap<>();
        for (HrAttLeaveBalance balance : list(new LambdaQueryWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getOrgId, apply.getOrgId())
                .eq(HrAttLeaveBalance::getUserId, apply.getUserId())
                .eq(HrAttLeaveBalance::getSource, HrAttBalanceSourceEnum.OVERTIME_TRANSFER.getCode())
                .eq(HrAttLeaveBalance::getSourceId, apply.getId())
                .select(HrAttLeaveBalance::getLeaveTypeId, HrAttLeaveBalance::getTotalMinutes))) {
            if (zero(balance.getTotalMinutes()) > 0) {
                issued.merge(balance.getLeaveTypeId(), balance.getTotalMinutes(), this::sumMinutes);
            }
        }
        return issued;
    }

    /**
     * 取消通过后本轮冻结转调减；不记员工请假使用，且不重复减少可用余额。
     */
    @Transactional(rollbackFor = Exception.class)
    public void consumeForOvertimeCancel(HrAttApply apply, SimpleUserInfo operator) {
        useTransferService.lockOwner(apply.getOrgId(), apply.getUserId());
        List<HrAttLeaveBalanceLog> frozen = currentRoundFreezeLogs(apply.getOrgId(), apply.getId(), BIZ_TYPE_OVERTIME_SETTLE);
        if (frozen.isEmpty()) {
            if (lifecycleLogs(apply.getOrgId(), apply.getId(), BIZ_TYPE_OVERTIME_SETTLE).stream()
                    .anyMatch(row -> Objects.equals(row.getChangeType(), HrAttBalanceChangeEnum.DECREASE.getCode()))) {
                useTransferService.settleCancelledBatches(apply, operator);
                return;
            }
            // 升级前已发起的取消没有预占，补做足额冻结后才扣回，不能静默保留已发余额。
            reserveOvertimeCancelQuantities(apply, operator);
        }
        finishOvertimeCancel(apply, operator, false);
        // 兑现后兜底：审批期间新冻结到来源批次的在途请假会让吊销静默跳过，必须拦截而不是漏回收。
        assertOvertimeSourceCleared(apply);
        useTransferService.settleCancelledBatches(apply, operator);
    }

    /**
     * 取消拒绝、驳回或撤回只释放当前轮冻结，历史轮流水保留。
     */
    @Transactional(rollbackFor = Exception.class)
    public void releaseForOvertimeCancel(HrAttApply apply, SimpleUserInfo operator) {
        useTransferService.lockOwner(apply.getOrgId(), apply.getUserId());
        finishOvertimeCancel(apply, operator, true);
    }

    /**
     * 按原冻结批次结束本轮取消预占；终结流水保证可靠事件重投不会重复操作。
     */
    private void finishOvertimeCancel(HrAttApply apply, SimpleUserInfo operator, boolean release) {
        for (HrAttLeaveBalanceLog frozen : currentRoundFreezeLogs(apply.getOrgId(), apply.getId(), BIZ_TYPE_OVERTIME_SETTLE)) {
            HrAttLeaveBalance balance = lockApplyBalance(apply.getOrgId(), frozen.getBalanceId());
            int amount = Math.abs(zero(frozen.getChangeMinutes()));
            if (balance == null || !Objects.equals(balance.getUserId(), apply.getUserId())
                    || zero(balance.getFrozenMinutes()) < amount) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_BALANCE_INSUFFICIENT);
            }
            balance.setFrozenMinutes(zero(balance.getFrozenMinutes()) - amount);
            if (!release) {
                balance.setAdjustedMinutes(sumMinutes(zero(balance.getAdjustedMinutes()), amount));
            }
            balance.setRemainMinutes(remainOf(balance));
            fillBalanceUpdater(balance, operator);
            updateById(balance);
            insertChangeLog(balance, release ? HrAttBalanceChangeEnum.RELEASE : HrAttBalanceChangeEnum.DECREASE,
                    release ? amount : 0, BIZ_TYPE_OVERTIME_SETTLE, apply.getId(), operator,
                    (release ? "加班取消终止，释放预占：" : "加班取消通过，冻结转调减：") + amount + "分钟");
        }
    }

    /**
     * 加班取消兑现后校验本单来源批次已收口：残留冻结或剩余分钟都不允许静默保留。
     *
     * <p>该校验在 {@code finishOvertimeCancel} 之后执行，本取消轮次的冻结已转调减，
     * 此时来源批次上剩余的冻结只能来自审批期间新发起的请假；剩余分钟不为0说明预占
     * 之后有额度回吐。两种情况都会让吊销迁移静默跳过，统一拦截阻断，交由事件重试
     * 或人工处理后重新兑现。</p>
     */
    private void assertOvertimeSourceCleared(HrAttApply apply) {
        for (HrAttLeaveBalance source : list(new LambdaQueryWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getOrgId, apply.getOrgId())
                .eq(HrAttLeaveBalance::getUserId, apply.getUserId())
                .eq(HrAttLeaveBalance::getSource, HrAttBalanceSourceEnum.OVERTIME_TRANSFER.getCode())
                .eq(HrAttLeaveBalance::getSourceId, apply.getId())
                .eq(HrAttLeaveBalance::getStatus, HrAttBalanceStatusEnum.ACTIVE.getCode())
                .last("FOR UPDATE"))) {
            int frozen = zero(source.getFrozenMinutes());
            if (frozen > 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_CANCEL_COMP_FROZEN, frozen);
            }
            if (remainOf(source) != 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
            }
        }
    }

    /**
     * 余额分钟落INT前检查溢出，禁止绕回负数造成错误发放或超额冻结。
     */
    private int sumMinutes(int left, int right) {
        long minutes = (long) left + right;
        if (minutes < 0 || minutes > Integer.MAX_VALUE) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
        }
        return (int) minutes;
    }

    /**
     * 按调休假有效月数计算批次到期日，加班转入和人工记账共用。
     *
     * @param leaveType 目标调休假类型
     * @param grantDate 发放日期（已归零时点）
     * @return 发放日期顺延有效月数后的过期日期，月底无对应日时取目标月末
     */
    private Date resolveCompExpireDate(HrAttLeaveType leaveType, Date grantDate) {
        int months = leaveType.getCompValidMonths() == null ? 3 : leaveType.getCompValidMonths();
        if (months < 1 || months > 12) {
            throw new ServiceException(HrErrorCode.HR_ATT_COMP_VALID_MONTHS_INVALID);
        }
        // 以本批次实际发放日为锚点，不以未来加班日或员工入职日计算到期日期。
        return DateUtil.beginOfDay(DateUtil.offsetMonth(grantDate, months));
    }

    /**
     * 查询某申请在余额批次上的操作流水。
     */
    private List<HrAttLeaveBalanceLog> operationLogs(Long orgId, Long applyId,
                                                     HrAttBalanceChangeEnum changeType) {
        return balanceLogService.list(new LambdaQueryWrapper<HrAttLeaveBalanceLog>()
                .eq(HrAttLeaveBalanceLog::getOrgId, orgId)
                .eq(HrAttLeaveBalanceLog::getBizType, BIZ_TYPE_LEAVE_APPLY)
                .eq(HrAttLeaveBalanceLog::getBizId, applyId)
                .eq(HrAttLeaveBalanceLog::getChangeType, changeType.getCode())
                .orderByAsc(HrAttLeaveBalanceLog::getId).last("FOR UPDATE"));
    }

    /**
     * 查询请假申请的全部生命周期流水（冻结/释放/使用/退回，按流水ID升序）。
     *
     * <p>驳回回草稿后可再次提交，冻结与释放随轮次反复而流水只增不删，轮次边界只能从
     * 流水顺序推导：状态机保证每轮以 FREEZE 段开始，以 RELEASE 或 USE 段终结
     * （REFUND 仅出现在 USE 之后的取消终态）。</p>
     *
     * @param orgId   组织ID
     * @param applyId 申请ID
     * @return 生命周期流水，升序
     */
    private List<HrAttLeaveBalanceLog> lifecycleLogs(Long orgId, Long applyId) {
        return lifecycleLogs(orgId, applyId, BIZ_TYPE_LEAVE_APPLY);
    }

    /**
     * 按业务来源隔离请假和加班取消的冻结生命周期，发放流水不参与轮次判定。
     */
    private List<HrAttLeaveBalanceLog> lifecycleLogs(Long orgId, Long applyId, int bizType) {
        return balanceLogService.list(new LambdaQueryWrapper<HrAttLeaveBalanceLog>()
                .eq(HrAttLeaveBalanceLog::getOrgId, orgId)
                .eq(HrAttLeaveBalanceLog::getBizType, bizType)
                .eq(HrAttLeaveBalanceLog::getBizId, applyId)
                .in(HrAttLeaveBalanceLog::getChangeType,
                        HrAttBalanceChangeEnum.FREEZE.getCode(),
                        HrAttBalanceChangeEnum.RELEASE.getCode(),
                        HrAttBalanceChangeEnum.USE.getCode(),
                        HrAttBalanceChangeEnum.REFUND.getCode(),
                        HrAttBalanceChangeEnum.DECREASE.getCode())
                .orderByAsc(HrAttLeaveBalanceLog::getId).last("FOR UPDATE"));
    }

    /**
     * 提取当前轮次的冻结流水：最近一条轮次终结流水（RELEASE/USE/REFUND）之后的 FREEZE 段。
     *
     * <p>冻结、释放、兑换的幂等判断均基于该段：轮次已终结则段为空，新一轮动作
     * 不会误命中历史轮次流水；同轮重复动作时该段仍存在（冻结中）或已被终结
     * （释放/兑换后为空），两种情况都能得到正确的幂等结论。</p>
     *
     * @param orgId   组织ID
     * @param applyId 申请ID
     * @return 当前轮次冻结流水，可能为空
     */
    private List<HrAttLeaveBalanceLog> currentRoundFreezeLogs(Long orgId, Long applyId) {
        return currentRoundFreezeLogs(orgId, applyId, BIZ_TYPE_LEAVE_APPLY);
    }

    /**
     * 最近终结流水之后的冻结段为当前轮次，释放/扣回在各自事务中整批完成。
     */
    private List<HrAttLeaveBalanceLog> currentRoundFreezeLogs(Long orgId, Long applyId, int bizType) {
        List<HrAttLeaveBalanceLog> logs = lifecycleLogs(orgId, applyId, bizType);
        int start = 0;
        for (int i = 0; i < logs.size(); i++) {
            if (!Objects.equals(logs.get(i).getChangeType(), HrAttBalanceChangeEnum.FREEZE.getCode())) {
                start = i + 1;
            }
        }
        List<HrAttLeaveBalanceLog> roundLogs = start >= logs.size()
                ? Collections.emptyList() : logs.subList(start, logs.size());
        log.info("余额冻结轮次推导，bizType={}，applyId={}，生命周期流水数={}，当前轮冻结流水数={}，当前轮冻结总分钟数={}",
                bizType, applyId, logs.size(), roundLogs.size(), roundFrozenMinutes(roundLogs));
        return roundLogs;
    }

    /**
     * 汇总冻结流水段的分钟数（流水为负数记账，取绝对值求和）。
     */
    private int roundFrozenMinutes(List<HrAttLeaveBalanceLog> frozenLogs) {
        return frozenLogs.stream()
                .mapToInt(log -> Math.abs(zero(log.getChangeMinutes())))
                .sum();
    }

    /**
     * 生成批次概要文本，供冻结不足等告警日志定位批次构成。
     */
    private String batchSummary(List<HrAttLeaveBalance> balances) {
        if (CollUtil.isEmpty(balances)) {
            return "无候选批次";
        }
        return balances.stream()
                .map(balance -> "{balanceId=" + balance.getId()
                        + ", available=" + batchAvailable(balance)
                        + ", frozen=" + zero(balance.getFrozenMinutes()) + "}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    /**
     * 填充余额批次的修改审计字段。
     */
    private void fillBalanceUpdater(HrAttLeaveBalance balance, SimpleUserInfo operator) {
        if (operator != null) {
            balance.setUpdateBy(operator.getUserId());
        }
        balance.setUpdateTime(new Date());
    }


    /**
     * 构建发放备注（规则摘要）
     *
     * @param period 发放周期
     * @return 周期说明
     */
    private String buildGrantRemark(HrAttGrantPeriodDto period) {
        return "周期发放：" + period.getPeriodKey() + "，周期" + DateUtil.format(period.getStartDate(), "yyyy-MM-dd")
                + "至" + DateUtil.format(DateUtil.offsetDay(period.getEndDate(), -1), "yyyy-MM-dd");
    }

    /**
     * 手动发放周期标识（按发放日期所在年/月）。
     */
    private String manualPeriodKey(Date grantDate) {
        return DateUtil.format(grantDate, "yyyy-MM");
    }

    /**
     * 写入余额流水（append-only）。
     */
    private void insertChangeLog(HrAttLeaveBalance balance, HrAttBalanceChangeEnum changeType,
                                 Integer changeMinutes, Integer bizType, Long bizId, SimpleUserInfo operator,
                                 String remark) {
        HrAttLeaveBalanceLog log = new HrAttLeaveBalanceLog();
        log.setBalanceId(balance.getId());
        log.setUserId(balance.getUserId());
        log.setEmployeeId(balance.getEmployeeId());
        log.setLeaveTypeId(balance.getLeaveTypeId());
        log.setChangeType(changeType.getCode());
        log.setChangeMinutes(changeMinutes);
        log.setBizType(bizType);
        log.setBizId(bizId);
        if (operator != null) {
            log.setOperatorId(operator.getUserId());
            log.setOperatorName(operator.getRealName());
        }
        log.setRemark(remark);
        log.setCreateTime(new Date());
        log.setOrgId(balance.getOrgId());
        log.setTenantId(balance.getTenantId());
        balanceLogService.save(log);
    }

    /**
     * 计算批次剩余数量（total − used − frozen − expired − adjusted + refund）。
     */
    private int remainOf(HrAttLeaveBalance balance) {
        return balance.getTotalMinutes()
                - zero(balance.getUsedMinutes()) - zero(balance.getFrozenMinutes())
                - zero(balance.getExpiredMinutes()) - zero(balance.getAdjustedMinutes())
                + zero(balance.getRefundMinutes());
    }

    private int zero(Integer value) {
        return value == null ? NumberConstants.ZERO : value;
    }

    /**
     * 一次性取回某组织某假期系统发放批次（含已撤回行，与唯一键语义一致），
     * 按员工ID映射到周期键集合，供首轮判定与防重做内存判断。
     *
     * @param orgId       组织ID
     * @param leaveTypeId 假期类型ID
     * @return 员工ID → 周期键集合
     */
    private Map<Long, Set<String>> loadExistingPeriodKeys(Long orgId, Long leaveTypeId) {
        List<HrAttLeaveBalance> rows = list(new LambdaQueryWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getOrgId, orgId)
                .eq(HrAttLeaveBalance::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeaveBalance::getSource, HrAttBalanceSourceEnum.SYSTEM_GRANT.getCode())
                .select(HrAttLeaveBalance::getEmployeeId, HrAttLeaveBalance::getPeriodKey));
        Map<Long, Set<String>> map = new HashMap<>();
        for (HrAttLeaveBalance row : rows) {
            if (JHLongUtil.isNotNullOrZero(row.getEmployeeId())) {
                map.computeIfAbsent(row.getEmployeeId(), k -> new HashSet<>()).add(row.getPeriodKey());
            }
        }
        return map;
    }

    /**
     * 换算假期类型配置的小时数为内部分钟。
     *
     * @param leaveType 假期类型
     * @return 一天对应分钟数
     */
    private int unitMinutes(HrAttLeaveType leaveType) {
        return leaveType.getUnitHours() == null ? 0
                : leaveType.getUnitHours().multiply(BigDecimal.valueOf(NumberConstants.SIXTY)).intValue();
    }
}
