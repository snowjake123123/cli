package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.co.entity.CoHoliday;
import com.huake.erp.co.service.CoHolidayService;
import com.huake.erp.hr.dao.attendance.HrAttShiftVersionMapper;
import com.huake.erp.hr.entity.attendance.HrAttAntiCheat;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantLadder;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantRule;
import com.huake.erp.hr.entity.attendance.HrAttLeavePrenatalRule;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeCond;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeGroup;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeDateRule;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeRule;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.entity.attendance.HrAttShiftVersion;
import com.huake.erp.hr.entity.attendance.HrAttSignInSetting;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeCalcTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeDateTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeIsDefaultEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeRestDeductTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeRoundModeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeSettleTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttShiftDateTypeEnum;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 行政考勤初始化服务：新组织初始化时生成默认班次、9 条默认假期类型、法定节假日、
 * 签到设置、全公司默认加班规则与防作弊配置
 * （PRD 3.3.8 验收场景「初始班次」、3.4.3「假期类型列表」、3.5.4「日期类型规则」）。
 *
 * <p>由 {@code SysInitializeDataService} 异步线程通过反射调用，不依赖登录用户；
 * 各初始化方法分别按组织已有对应配置或默认数据判断幂等，已存在时跳过。</p>
 *
 * @author lwk
 * @since 2026-09-17
 */
@Slf4j
@Service
public class HrAttInitDataService {

    @Resource
    private HrAttAntiCheatService hrAttAntiCheatService;
    @Resource
    private HrAttShiftService hrAttShiftService;
    @Resource
    private HrAttShiftVersionMapper shiftVersionMapper;
    @Resource
    private HrAttShiftSegmentService hrAttShiftSegmentService;
    @Resource
    private HrAttShiftRestService hrAttShiftRestService;
    @Resource
    private HrAttLeaveTypeService hrAttLeaveTypeService;
    @Resource
    private HrAttLeaveGrantRuleService hrAttLeaveGrantRuleService;
    @Resource
    private HrAttLeaveGrantLadderService hrAttLeaveGrantLadderService;
    @Resource
    private HrAttLeavePrenatalRuleService hrAttLeavePrenatalRuleService;
    @Resource
    private HrAttLeaveScopeGroupService hrAttLeaveScopeGroupService;
    @Resource
    private HrAttLeaveScopeCondService hrAttLeaveScopeCondService;
    @Resource
    private HrAttSignInSettingService hrAttSignInSettingService;
    @Resource
    private HrAttOvertimeRuleService hrAttOvertimeRuleService;
    @Resource
    private HrAttOvertimeDateRuleService hrAttOvertimeDateRuleService;
    @Resource
    private CoHolidayService coHolidayService;
    @Resource
    private HrAttHolidayService hrAttHolidayService;

    /**
     * 初始化组织级防作弊配置：总开关、代打与换机判定默认开启，最多绑定 2 台设备。
     *
     * <p>已有配置直接跳过，唯一索引作为并发初始化兜底，不覆盖管理员已保存的设置。</p>
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    @ReflectionMethod
    public void initAntiCheat(Long tenantId, Long orgId) {
        if (hrAttAntiCheatService.getByOrgId(orgId) != null) {
            log.info("组织 {} 已存在防作弊配置，跳过初始化", orgId);
            return;
        }

        Date now = new Date();
        HrAttAntiCheat config = hrAttAntiCheatService.buildDefaultConfig();
        config.setOrgId(orgId);
        config.setTenantId(tenantId);
        config.setCreateBy(CommonConstants.SYSTEM_BY);
        config.setCreateTime(now);
        config.setUpdateBy(CommonConstants.SYSTEM_BY);
        config.setUpdateTime(now);
        try {
            hrAttAntiCheatService.save(config);
        } catch (DuplicateKeyException e) {
            // 并发初始化时另一请求已写入同一组织配置，按幂等成功处理
            log.info("组织 {} 防作弊配置已由并发请求初始化，跳过重复写入", orgId);
            return;
        }
        log.info("初始化防作弊配置完成，组织：{}，配置ID：{}", orgId, config.getId());
    }

    /**
     * 初始化默认班次：工作日、固定时间班次、09:00-18:00、休息 12:00-13:00（不计入工作时长）。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    @ReflectionMethod
    @Transactional(rollbackFor = Exception.class)
    public void initData(Long tenantId, Long orgId) {
        // 幂等：组织已存在默认班次则跳过
        long exists = hrAttShiftService.count(new LambdaQueryWrapper<HrAttShift>()
                .eq(HrAttShift::getOrgId, orgId)
                .eq(HrAttShift::getDefaultFlag, NumberConstants.INTEGER_ONE));
        if (exists > 0) {
            log.info("组织 {} 已存在默认班次，跳过初始化", orgId);
            return;
        }

        Date now = new Date();
        Long shiftId = IdWorker.getId();

        // 1. 班次主表
        HrAttShift shift = new HrAttShift();
        shift.setId(shiftId);
        shift.setVersionNo(NumberConstants.INTEGER_ONE);
        shift.setShiftName("默认班次");
        shift.setDateType(HrAttShiftDateTypeEnum.WORKDAY.getCode());
        shift.setShiftType(NumberConstants.INTEGER_ONE);
        shift.setRestInWorkFlag(NumberConstants.INTEGER_ONE);
        shift.setLateStayFlag(NumberConstants.INTEGER_ZERO);
        shift.setWorkMinutes(480);
        shift.setTimeSummary("09:00-18:00");
        shift.setSevereLateFlag(NumberConstants.INTEGER_ZERO);
        shift.setSevereLateMinutes(30);
        shift.setAbsentLateFlag(NumberConstants.INTEGER_ZERO);
        shift.setAbsentLateMinutes(120);
        shift.setFlexLateMinutes(60);
        shift.setFlexEarlyMinutes(60);
        shift.setDefaultFlag(NumberConstants.INTEGER_ONE);
        shift.setOrgId(orgId);
        shift.setTenantId(tenantId);
        shift.setCreateBy(CommonConstants.SYSTEM_BY);
        shift.setCreateTime(now);
        shift.setUpdateBy(CommonConstants.SYSTEM_BY);
        shift.setUpdateTime(now);
        hrAttShiftService.save(shift);
        HrAttShiftVersion version = BeanUtil.copyProperties(shift, HrAttShiftVersion.class);
        version.setId(null);
        version.setShiftId(shift.getId());
        version.setShiftVersionNo(1L);
        shiftVersionMapper.insert(version);

        // 2. 上班时段（1 段 09:00-18:00）
        HrAttShiftSegment segment = new HrAttShiftSegment();
        segment.setId(IdWorker.getId());
        segment.setShiftVersionId(version.getId());
        segment.setSegmentNo(NumberConstants.INTEGER_ONE);
        segment.setOnTime(DateUtil.parse("09:00", "HH:mm"));
        segment.setOffTime(DateUtil.parse("18:00", "HH:mm"));
        segment.setOffNextDayFlag(NumberConstants.INTEGER_ZERO);
        segment.setOnPunchFlag(NumberConstants.INTEGER_ONE);
        segment.setOnEarlyMinutes(360);
        segment.setOnLateMinutes(NumberConstants.INTEGER_ZERO);
        segment.setOnAbsentMinutes(240);
        segment.setOffPunchFlag(NumberConstants.INTEGER_ONE);
        segment.setOffDelayMinutes(600);
        segment.setOffEarlyMinutes(NumberConstants.INTEGER_ZERO);
        segment.setOrgId(orgId);
        segment.setTenantId(tenantId);
        segment.setCreateBy(CommonConstants.SYSTEM_BY);
        segment.setCreateTime(now);
        segment.setUpdateBy(CommonConstants.SYSTEM_BY);
        segment.setUpdateTime(now);
        hrAttShiftSegmentService.save(segment);

        // 3. 工作时段内休息（1 段 12:00-13:00，不计入工作时长）
        HrAttShiftRest rest = new HrAttShiftRest();
        rest.setId(IdWorker.getId());
        rest.setShiftVersionId(version.getId());
        rest.setRestNo(NumberConstants.INTEGER_ONE);
        rest.setStartTime(DateUtil.parse("12:00", "HH:mm"));
        rest.setEndTime(DateUtil.parse("13:00", "HH:mm"));
        rest.setEndNextDayFlag(NumberConstants.INTEGER_ZERO);
        rest.setCountWorkFlag(NumberConstants.INTEGER_ZERO);
        rest.setOrgId(orgId);
        rest.setTenantId(tenantId);
        rest.setCreateBy(CommonConstants.SYSTEM_BY);
        rest.setCreateTime(now);
        rest.setUpdateBy(CommonConstants.SYSTEM_BY);
        rest.setUpdateTime(now);
        hrAttShiftRestService.save(rest);

        log.info("初始化默认班次完成，组织：{}，班次ID：{}", orgId, shiftId);
    }

    /**
     * 初始化 9 条默认假期类型（PRD 3.4.3）：事假、调休假、年假、病假、产假、产检假、陪产假、婚假、丧假。
     *
     * <p>调休假/年假/产假/产检假使用对应固定模板，其余使用普通假模板；各字段取 PRD 各模板默认值：
     * 年假默认限额并带按工龄阶梯，产假固定项目与产检假月份规则随主表/子表落库。
     * 创建人/修改人对齐默认班次：系统账号（SYSTEM_BY）。</p>
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    @ReflectionMethod
    @Transactional(rollbackFor = Exception.class)
    public void initLeaveTypes(Long tenantId, Long orgId) {
        // 幂等：组织已存在任意假期类型则跳过
        long exists = hrAttLeaveTypeService.count(new LambdaQueryWrapper<HrAttLeaveType>()
                .eq(HrAttLeaveType::getOrgId, orgId));
        if (exists > 0) {
            log.info("组织 {} 已存在假期类型，跳过初始化", orgId);
            return;
        }

        Date now = new Date();
        // 1. 组装 9 条假期（顺序=PRD 列举顺序），主键显式预生成供子表关联
        List<HrAttLeaveType> leaveTypes = buildLeaveTypes(tenantId, orgId, now);
        hrAttLeaveTypeService.saveBatch(leaveTypes);
        saveLeaveGenderScopes(leaveTypes, now);

        // 2. 年假发放规则 + 按工龄阶梯 4 行（PRD 3.4.7.2 默认阶梯）
        HrAttLeaveType annual = leaveTypes.stream()
                .filter(item -> "年假".equals(item.getLeaveName())).findFirst().orElse(null);
        if (annual != null) {
            HrAttLeaveGrantRule rule = buildAnnualGrantRule(annual, now);
            hrAttLeaveGrantRuleService.save(rule);
            hrAttLeaveGrantLadderService.saveBatch(buildAnnualLadders(rule, now));
        }

        // 3. 产检假默认月份规则 4 行（PRD 3.4.10.1）
        HrAttLeaveType prenatal = leaveTypes.stream()
                .filter(item -> "产检假".equals(item.getLeaveName())).findFirst().orElse(null);
        if (prenatal != null) {
            hrAttLeavePrenatalRuleService.saveBatch(buildPrenatalRules(prenatal, now));
        }
        log.info("初始化默认假期类型完成，组织：{}，共 {} 条", orgId, leaveTypes.size());
    }

    /**
     * 构建 9 条默认假期实体。
     *
     * <p>主键显式预生成：假期名称列表顺序固定，年假/产检假子表需按 leaveName 反查关联 ID，
     * 因此落库前必须取得主键（父子关联场景，IdWorker 预生成例外）。</p>
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @param now      当前时间
     * @return 9 条假期实体
     */
    private List<HrAttLeaveType> buildLeaveTypes(Long tenantId, Long orgId, Date now) {
        // 名称 + 模板类型（1普通假 2年假 3产假 4产检假 5调休假）+ 是否限额（1限额 0不限额）
        String[][] seeds = {
                {"事假", "1", "0"},
                {"调休假", "5", "1"},
                {"年假", "2", "1"},
                {"病假", "1", "0"},
                {"产假", "3", "0"},
                {"产检假", "4", "0"},
                {"陪产假", "1", "0"},
                {"婚假", "1", "0"},
                {"丧假", "1", "0"}
        };
        List<HrAttLeaveType> list = new ArrayList<>(seeds.length);
        for (String[] seed : seeds) {
            HrAttLeaveType leaveType = new HrAttLeaveType();
            leaveType.setId(IdWorker.getId());
            leaveType.setLeaveName(seed[0]);
            leaveType.setTemplateType(Integer.valueOf(seed[1]));
            leaveType.setLimitFlag(Integer.valueOf(seed[2]));
            fillCommonDefaults(leaveType);
            // 与发布初始化脚本一致：病假、事假按小时，婚假、产假按自然日。
            if ("病假".equals(seed[0]) || "事假".equals(seed[0])) {
                leaveType.setDurationUnit(3);
            }
            if ("婚假".equals(seed[0]) || "产假".equals(seed[0])) {
                leaveType.setCountDateType("1,2,3");
            }
            leaveType.setPaidFlag("事假".equals(seed[0]) ? 0 : 1);
            if ("产假".equals(seed[0]) || "产检假".equals(seed[0]) || "陪产假".equals(seed[0])) {
                leaveType.setScopeType(2);
            }
            // 调休假固定按加班转入，有效期默认 3 个月（PRD 3.4.11）
            if ("调休假".equals(seed[0])) {
                leaveType.setCompValidMonths(3);
            }
            // 产假固定项目默认天数（PRD 3.4.9.1，主表冗余列）
            if ("产假".equals(seed[0])) {
                leaveType.setMaternityBaseDays(98);
                leaveType.setMaternityPreBirthDays(15);
                leaveType.setMaternityMiscLt4Days(15);
                leaveType.setMaternityMiscGe4Days(42);
                leaveType.setMaternityDystociaDays(15);
                leaveType.setMaternityMultipleDays(15);
            }
            leaveType.setOrgId(orgId);
            leaveType.setTenantId(tenantId);
            leaveType.setCreateBy(CommonConstants.SYSTEM_BY);
            leaveType.setCreateTime(now);
            leaveType.setUpdateBy(CommonConstants.SYSTEM_BY);
            leaveType.setUpdateTime(now);
            list.add(leaveType);
        }
        return list;
    }

    /**
     * 填充假期公共默认值（PRD 3.4.6 基本信息、3.4.12.1 使用规则默认值）。
     *
     * @param leaveType 假期实体
     */
    private void fillCommonDefaults(HrAttLeaveType leaveType) {
        leaveType.setScopeType(1);
        leaveType.setDurationUnit(1);
        leaveType.setUnitHours(new BigDecimal("8"));
        leaveType.setStatus(NumberConstants.INTEGER_ZERO);
        leaveType.setProofRequired(1);
        leaveType.setCountDateType("1");
        leaveType.setMinDurationMode(2);
        leaveType.setMinDuration(new BigDecimal("0.5"));
        leaveType.setMaxDurationMode(2);
        leaveType.setMaxDuration(new BigDecimal("30"));
        leaveType.setCumulativeLimitFlag(NumberConstants.INTEGER_ZERO);
        leaveType.setSubmitLimitType(1);
        leaveType.setQualification(1);
        leaveType.setVersionNo(NumberConstants.INTEGER_ONE);
    }

    /**
     * 为三类生育假批量创建性别条件组，与默认假期初始化 SQL 保持一致。
     *
     * @param leaveTypes 本次新增的假期类型
     * @param now 初始化时间
     */
    private void saveLeaveGenderScopes(List<HrAttLeaveType> leaveTypes, Date now) {
        List<HrAttLeaveScopeGroup> groups = new ArrayList<>();
        List<HrAttLeaveScopeCond> conditions = new ArrayList<>();
        for (HrAttLeaveType leaveType : leaveTypes) {
            if (!Integer.valueOf(2).equals(leaveType.getScopeType())) {
                continue;
            }
            HrAttLeaveScopeGroup group = new HrAttLeaveScopeGroup();
            // 条件明细批量写入前需要引用条件组 ID。
            group.setId(IdWorker.getId());
            group.setLeaveTypeId(leaveType.getId());
            group.setGroupNo(1);
            group.setOrgId(leaveType.getOrgId());
            group.setTenantId(leaveType.getTenantId());
            group.setCreateBy(CommonConstants.SYSTEM_BY);
            group.setCreateTime(now);
            groups.add(group);

            HrAttLeaveScopeCond condition = new HrAttLeaveScopeCond();
            condition.setLeaveTypeId(leaveType.getId());
            condition.setGroupId(group.getId());
            condition.setCondType(4);
            condition.setCondValue("陪产假".equals(leaveType.getLeaveName()) ? 0L : 1L);
            condition.setOrgId(leaveType.getOrgId());
            condition.setTenantId(leaveType.getTenantId());
            condition.setCreateBy(CommonConstants.SYSTEM_BY);
            condition.setCreateTime(now);
            conditions.add(condition);
        }
        hrAttLeaveScopeGroupService.saveBatch(groups);
        hrAttLeaveScopeCondService.saveBatch(conditions);
    }

    /**
     * 构建年假发放规则（周期年、开始入职日期、按工龄、取整向下、周期结束后立即失效）。
     *
     * @param annual 年假实体
     * @param now    当前时间
     * @return 发放规则实体
     */
    private HrAttLeaveGrantRule buildAnnualGrantRule(HrAttLeaveType annual, Date now) {
        HrAttLeaveGrantRule rule = new HrAttLeaveGrantRule();
        rule.setId(IdWorker.getId());
        rule.setLeaveTypeId(annual.getId());
        rule.setGrantPeriod(1);
        rule.setPeriodStartType(1);
        rule.setGrantQtyType(3);
        rule.setRoundMode(2);
        rule.setValidType(1);
        rule.setExpireHandle(1);
        rule.setCarryLimitFlag(NumberConstants.INTEGER_ZERO);
        rule.setOrgId(annual.getOrgId());
        rule.setTenantId(annual.getTenantId());
        rule.setCreateBy(CommonConstants.SYSTEM_BY);
        rule.setCreateTime(now);
        rule.setUpdateBy(CommonConstants.SYSTEM_BY);
        rule.setUpdateTime(now);
        return rule;
    }

    /**
     * 构建年假按工龄默认阶梯 4 行（PRD 3.4.7.2：不满1年0天、满1不满10年5天、满10不满20年10天、满20年及以上15天）。
     *
     * @param rule 发放规则
     * @param now  当前时间
     * @return 阶梯列表
     */
    private List<HrAttLeaveGrantLadder> buildAnnualLadders(HrAttLeaveGrantRule rule, Date now) {
        // {起始年, 结束年（空=及以上）, 数量（天）}
        Object[][] seeds = {
                {0, 1, new BigDecimal("0")},
                {1, 10, new BigDecimal("5")},
                {10, 20, new BigDecimal("10")},
                {20, null, new BigDecimal("15")}
        };
        List<HrAttLeaveGrantLadder> list = new ArrayList<>(seeds.length);
        for (int i = 0; i < seeds.length; i++) {
            Object[] seed = seeds[i];
            HrAttLeaveGrantLadder ladder = new HrAttLeaveGrantLadder();
            ladder.setId(IdWorker.getId());
            ladder.setRuleId(rule.getId());
            ladder.setMinYears((Integer) seed[0]);
            ladder.setMaxYears((Integer) seed[1]);
            ladder.setQty((BigDecimal) seed[2]);
            ladder.setSortNo(i + 1);
            ladder.setOrgId(rule.getOrgId());
            ladder.setTenantId(rule.getTenantId());
            ladder.setCreateBy(CommonConstants.SYSTEM_BY);
            ladder.setCreateTime(now);
            list.add(ladder);
        }
        return list;
    }

    /**
     * 构建左闭右开的默认产检假月份规则。
     *
     * @param prenatal 产检假实体
     * @param now      当前时间
     * @return 月份规则列表
     */
    private List<HrAttLeavePrenatalRule> buildPrenatalRules(HrAttLeaveType prenatal, Date now) {
        // {含起始月, 不含结束月（空表示及以上）, 可享天数, 计入产假天数}
        Object[][] seeds = {
                {1, 6, 1, 0},
                {6, 7, 1, 0},
                {7, 9, 2, 0},
                {9, null, 4, 2}
        };
        List<HrAttLeavePrenatalRule> list = new ArrayList<>(seeds.length);
        for (int i = 0; i < seeds.length; i++) {
            Object[] seed = seeds[i];
            HrAttLeavePrenatalRule rule = new HrAttLeavePrenatalRule();
            rule.setId(IdWorker.getId());
            rule.setLeaveTypeId(prenatal.getId());
            rule.setFromMonth((Integer) seed[0]);
            rule.setToMonth((Integer) seed[1]);
            rule.setEntitledDays((Integer) seed[2]);
            rule.setIntoMaternityDays((Integer) seed[3]);
            rule.setSortNo(i + 1);
            rule.setOrgId(prenatal.getOrgId());
            rule.setTenantId(prenatal.getTenantId());
            rule.setCreateBy(CommonConstants.SYSTEM_BY);
            rule.setCreateTime(now);
            rule.setUpdateBy(CommonConstants.SYSTEM_BY);
            rule.setUpdateTime(now);
            list.add(rule);
        }
        return list;
    }

    /**
     * 初始化法定节假日：生成过去三年、当年、次年的法定节假日记录（复用 generateForOrg 幂等生成）。
     *
     * <p>逐年独立执行，单年失败（含次年权威安排未发布）仅告警不阻断建租户流程，
     * 由每日法定节假日任务（HrAttHolidayLegalSyncJob）后续兜底补齐；
     * 节假日不在 PRD 新组织初始化清单（§3.3.8 / §3.4.3 仅班次与九类假期），本方法不向外抛异常。
     * 生成链路全走忽略租户的 Mapper 方法、操作日志自带「系统」兜底，无需登录上下文。</p>
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    @ReflectionMethod
    public void initHolidays(Long tenantId, Long orgId) {
        int currentYear = DateUtil.date().year();
        // generateForOrg 自带 @Transactional，必须经代理调用保证事务生效
        HrAttHolidayService holidayService = SpringUtil.getBean(HrAttHolidayService.class);
        for (int year = currentYear - 3; year <= currentYear + 1; year++) {
            try {
                // 预热标准库并复用查询结果（co_holiday 为权威接口懒加载缓存，避免 generateForOrg 内重复查询）
                List<CoHoliday> standardRows = coHolidayService.getHolidaysByYear(String.valueOf(year));
                holidayService.generateForOrg(tenantId, orgId, year, standardRows);
            } catch (Exception e) {
                log.warn("初始化法定节假日失败，orgId={}，year={}，原因：{}", orgId, year, e.getMessage());
            }
        }
        log.info("初始化法定节假日完成，组织：{}，年份范围：{}~{}", orgId, currentYear - 3, currentYear + 1);
    }

    /**
     * 初始化签到设置：按产品默认值插入组织级单行配置（PRD 签到设置页，红色标注覆盖默认）。
     *
     * <p>默认值：偏差校验开启 100 米、签到签退对比开启 100 米、签退时限开启 2 小时、
     * 持续时长校验关闭（保留 15 分钟便于直接开启）、要求拜访对象/跟进记录/上传图片、
     * 只能拍照、仅签退上传。幂等：组织已有设置行时跳过。</p>
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    @ReflectionMethod
    public void initSignInSetting(Long tenantId, Long orgId) {
        // 幂等：组织已有签到设置则跳过
        if (hrAttSignInSettingService.getBaseMapper().selectCurrentByOrg(orgId) != null) {
            log.info("组织 {} 已存在签到设置，跳过初始化", orgId);
            return;
        }

        Date now = new Date();
        HrAttSignInSetting setting = new HrAttSignInSetting();
        setting.setId(IdWorker.getId());
        setting.setVersionNo(NumberConstants.INTEGER_ONE);
        setting.setLocationDeviationFlag(NumberConstants.INTEGER_ONE);
        setting.setLocationDeviationMeters(100);
        setting.setSignDeviationFlag(NumberConstants.INTEGER_ONE);
        setting.setSignDeviationMeters(100);
        setting.setSignOutLimitFlag(NumberConstants.INTEGER_ONE);
        setting.setSignOutLimitHours(2);
        setting.setDurationLimitFlag(NumberConstants.INTEGER_ZERO);
        setting.setDurationLimitMinutes(15);
        setting.setRequireObjectFlag(NumberConstants.INTEGER_ONE);
        setting.setRequireImageFlag(NumberConstants.INTEGER_ONE);
        setting.setImageUploadType(1);
        setting.setImageUploadTiming(2);
        setting.setRequireFollowUpFlag(NumberConstants.INTEGER_ONE);
        setting.setOrgId(orgId);
        setting.setTenantId(tenantId);
        setting.setCreateBy(CommonConstants.SYSTEM_BY);
        setting.setCreateTime(now);
        setting.setUpdateBy(CommonConstants.SYSTEM_BY);
        setting.setUpdateTime(now);
        hrAttSignInSettingService.save(setting);
        log.info("初始化签到设置完成，组织：{}，设置ID：{}", orgId, setting.getId());
    }

    /**
     * 初始化全公司默认加班规则：1 条规则主表 + 3 条日期类型规则（工作日/休息日/节假日）。
     *
     * <p>默认值取 PRD 3.5.4 / 3.5.5：允许加班、按打卡和申请时段交集计算、结算加班费、
     * 向下取整、班次日时长 8 小时=1 天、最小加班时长不限制、扣除休息时间不扣除；
     * 工作日放开上班前与下班后两段（上班前 0 分钟、下班后 30 分钟不计加班），
     * 休息日与节假日整日可算、不设允许时段；可提交最早时间不限制、最晚加班结束后 3 天内、
     * 起止最多相差 1 天与 24 小时。</p>
     *
     * <p>不落 hr_att_overtime_scope：默认规则适用范围固定全公司（checkScopesRequired 注释
     * 「默认规则适用范围固定全公司、不落范围行」）；不落 quota：0 条表示不启用额度控制；
     * 不落 rest：rest_deduct_type=1 不扣除，无需固定休息时段。</p>
     *
     * <p>负责人写 null：组织总经理角色虽由 SysInitializeDataService.initOrgRole 在建组织时创建，
     * 但「用户 ↔ 总经理角色」的关联是管理员事后在角色管理页手工分配的，预置时刻查不到。
     * 由 HrAttOvertimeRuleService.page 的 fillDefaultRuleOwner 在规则列表首次打开时懒回填。</p>
     *
     * <p>幂等：组织已存在默认加班规则（is_default=1）则跳过。</p>
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    @ReflectionMethod
    @Transactional(rollbackFor = Exception.class)
    public void initOvertimeRule(Long tenantId, Long orgId) {
        // 幂等：组织已存在默认加班规则则跳过
        long exists = hrAttOvertimeRuleService.count(new LambdaQueryWrapper<HrAttOvertimeRule>()
                .eq(HrAttOvertimeRule::getOrgId, orgId)
                .eq(HrAttOvertimeRule::getIsDefault, HrAttOvertimeIsDefaultEnum.DEFAULT.getCode()));
        if (exists > 0) {
            log.info("组织 {} 已存在默认加班规则，跳过初始化", orgId);
            return;
        }

        Date now = new Date();
        Long ruleId = IdWorker.getId();

        // 1. 规则主表（ownerUserId 留空，由分页懒回填）
        HrAttOvertimeRule rule = new HrAttOvertimeRule();
        rule.setId(ruleId);
        rule.setVersionNo(NumberConstants.INTEGER_ONE);
        rule.setRuleName("全公司默认规则");
        rule.setOwnerUserId(null);
        rule.setIsDefault(HrAttOvertimeIsDefaultEnum.DEFAULT.getCode());
        rule.setApplyEarliestType(NumberConstants.INTEGER_ONE);
        rule.setApplyEarliestDays(null);
        rule.setApplyLatestType(NumberConstants.INTEGER_THREE);
        rule.setApplyLatestDays(3);
        rule.setMaxSpanDays(NumberConstants.INTEGER_ONE);
        rule.setMaxSpanHours(new BigDecimal("24.0"));
        rule.setOrgId(orgId);
        rule.setTenantId(tenantId);
        rule.setCreateBy(CommonConstants.SYSTEM_BY);
        rule.setCreateTime(now);
        rule.setUpdateBy(CommonConstants.SYSTEM_BY);
        rule.setUpdateTime(now);
        hrAttOvertimeRuleService.save(rule);

        // 2. 日期类型规则：工作日 / 休息日 / 节假日各一条
        saveOvertimeDateRule(ruleId, HrAttOvertimeDateTypeEnum.WORKDAY, true, tenantId, orgId, now);
        saveOvertimeDateRule(ruleId, HrAttOvertimeDateTypeEnum.RESTDAY, false, tenantId, orgId, now);
        saveOvertimeDateRule(ruleId, HrAttOvertimeDateTypeEnum.HOLIDAY, false, tenantId, orgId, now);

        log.info("初始化默认加班规则完成，组织：{}，规则ID：{}", orgId, ruleId);
    }

    /**
     * 写入单条加班日期类型规则。
     *
     * <p>工作日放开上班前与下班后两段（班次内休息时段不勾选）；
     * 休息日与节假日整日可算，三段标志全置 0——PRD 3.5.4.2 不展示该字段，
     * 且运行时代码仅在 dateType=1 时才读取这三个标志。</p>
     *
     * @param ruleId   加班规则ID
     * @param dateType 日期类型
     * @param workday  是否工作日
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @param now      当前时间
     */
    private void saveOvertimeDateRule(Long ruleId, HrAttOvertimeDateTypeEnum dateType, boolean workday,
                                      Long tenantId, Long orgId, Date now) {
        HrAttOvertimeDateRule dateRule = new HrAttOvertimeDateRule();
        dateRule.setId(IdWorker.getId());
        dateRule.setRuleId(ruleId);
        dateRule.setDateType(dateType.getCode());
        dateRule.setAllowFlag(NumberConstants.INTEGER_ONE);
        dateRule.setCalcType(HrAttOvertimeCalcTypeEnum.INTERSECTION.getCode());
        dateRule.setAllowBeforeWorkFlag(workday ? NumberConstants.INTEGER_ONE : NumberConstants.INTEGER_ZERO);
        dateRule.setAllowRestSegmentFlag(NumberConstants.INTEGER_ZERO);
        dateRule.setAllowAfterWorkFlag(workday ? NumberConstants.INTEGER_ONE : NumberConstants.INTEGER_ZERO);
        dateRule.setBeforeWorkIgnoreMinutes(NumberConstants.INTEGER_ZERO);
        dateRule.setAfterWorkIgnoreMinutes(30);
        dateRule.setRoundMode(HrAttOvertimeRoundModeEnum.ROUND_DOWN.getCode());
        dateRule.setDurationUnit(3);
        dateRule.setDayHours(new BigDecimal("8.0"));
        dateRule.setMinLimitFlag(NumberConstants.INTEGER_ZERO);
        dateRule.setRestDeductType(HrAttOvertimeRestDeductTypeEnum.NONE.getCode());
        dateRule.setSettleType(HrAttOvertimeSettleTypeEnum.OVERTIME_PAY.getCode());
        // 结算方式为加班费，转调休假ID与换算比例不生效，按「不生效就不存」留空
        dateRule.setCompLeaveTypeId(null);
        dateRule.setCompRatio(null);
        dateRule.setOrgId(orgId);
        dateRule.setTenantId(tenantId);
        dateRule.setCreateBy(CommonConstants.SYSTEM_BY);
        dateRule.setCreateTime(now);
        dateRule.setUpdateBy(CommonConstants.SYSTEM_BY);
        dateRule.setUpdateTime(now);
        hrAttOvertimeDateRuleService.save(dateRule);
    }
}
