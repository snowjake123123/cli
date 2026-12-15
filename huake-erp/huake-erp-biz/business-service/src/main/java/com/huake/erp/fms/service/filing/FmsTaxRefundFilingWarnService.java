package com.huake.erp.fms.service.filing;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.redis.util.RedisUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.fms.service.workbench.FmsTaxRefundOperationLogService;
import com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.fms.dao.FmsTaxRefundFilingWarnRuleMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingWarnRuleRemindMapper;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingWarnRule;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingWarnRuleRemind;
import com.huake.erp.fms.filing.enums.FilingOverdueUnitEnum;
import com.huake.erp.fms.filing.enums.WarnRemindTypeEnum;
import com.huake.erp.fms.filing.vo.req.WarnRuleSaveReqVo;
import com.huake.erp.fms.filing.vo.resp.WarnRuleRespVo;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysDeptMapper;
import com.huake.erp.user.dao.SysPostMapper;
import com.huake.erp.user.dao.SysRoleMapper;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysRole;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.concurrent.TimeUnit;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 退税备案库预警服务。
 * 提供预警规则回显/保存（组织级一行配置,uk_tenant_org）。
 *
 * <p><b>产品确认口径（2026-11-11）:预警记录不再业务侧落库</b>——预警提醒经消息推送发送,留痕由消息
 * 系统自带;备案逾期为持续状态,由本规则表 + 货物报关单主表逾期标识（overdue_flag,任务置位/8-8 消除）承担。</p>
 *
 * <p>规则驱动两个定时任务（xxl-job 每日,待实现）,各取规则的字段组:</p>
 * <ul>
 *   <li>任务① 备案逾期:取逾期线字段组（overdue_value/unit）,圈「有到账 && 进度&lt;8/8 &&
 *       今天 &gt; 到账+逾期线」的票置主表逾期标识并推送催办;完成备案 8/8 消除标识;
 *       规则未配置的组织兜底默认 3 个月（1月=30天口径,与列表逾期判定共用同一读取方法,保证口径一致）;</li>
 *   <li>任务② 预警提醒:取预警点字段组（warn_points/custom_value/custom_unit）,圈「有到账 && 进度&lt;8/8 &&
 *       预警触发日 ≤ 今天」的票直接向触达人推送提醒——<b>只推送不落库</b>,同票同点是否重发
 *       依赖消息去重/催办节奏（产品口径 Q3,待确认）;规则未配置或不勾预警点 = 该组织提醒关闭;</li>
 *   <li>触达对象为两任务共用:关联表 fms_tax_refund_filing_warn_rule_remind 承载（规则 1:N,四类并存,
 *       WarnRemindTypeEnum 分型）;人员 ID 直用,岗位/部门/角色发送时实时解析为用户列表;
 *       名称不落库,回显时按类型实时解析展示（改名永不滞后）。</li>
 * </ul>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Service
public class FmsTaxRefundFilingWarnService {

    /** 逾期规则默认值：数值 3（产品确认：规则未配置的组织,定时任务与列表逾期判定兜底按 3 个月） */
    private static final Integer DEFAULT_OVERDUE_VALUE = 3;

    /** 逾期规则默认单位：3 月（FilingOverdueUnitEnum,1月=30天 → 默认 90 天） */
    private static final Integer DEFAULT_OVERDUE_UNIT = 3;

    /** 逾期单位 → 天数换算（与 FmsTaxRefundFilingService.OVERDUE_UNIT_DAYS 同口径：1日/2周=7/3月=30） */
    private static final Map<Integer, Integer> OVERDUE_UNIT_DAYS = Map.of(
            FilingOverdueUnitEnum.DAY.getValue(), 1,
            FilingOverdueUnitEnum.WEEK.getValue(), 7,
            FilingOverdueUnitEnum.MONTH.getValue(), 30);

    @Resource
    private FmsTaxRefundFilingWarnRuleMapper warnRuleMapper;
    @Resource
    private FmsTaxRefundFilingWarnRuleRemindMapper warnRuleRemindMapper;
    @Resource
    private SysUserMapper sysUserMapper;
    @Resource
    private SysPostMapper sysPostMapper;
    @Resource
    private SysDeptMapper sysDeptMapper;
    @Resource
    private FmsTaxRefundOperationLogService operationLogService;
    @Resource
    private SysRoleMapper sysRoleMapper;

    /**
     * 预警规则回显（组织级唯一规则）。
     * <ul>
     *   <li>未配置（无行）：返回默认值约定——逾期线兜底 3 个月、其余空、id=null,
     *       标识"未落库,当前按默认执行";让用户看到系统正在按什么跑,避免黑箱兜底;</li>
     *   <li>已配置：按行组装,触达对象查关联表按类型分组并实时解析名称
     *       （人员→sys_user.real_name、岗位→sys_post.post_name、部门→sys_organization.org_name、
     *       角色→sys_role.role_name;名称不落库,改名永不滞后）。</li>
     * </ul>
     *
     * @return 预警规则（预警时间点、触达人配置等）
     */
    public WarnRuleRespVo warnRuleDetail() {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsTaxRefundFilingWarnRule rule = selectOrgRule(user.getTenantId(), user.getOrgId());
        if (rule == null) {
            // 默认值约定:id=null 标识未落库,逾期线兜底 3 个月（与定时任务/列表逾期判定同一口径）
            WarnRuleRespVo vo = new WarnRuleRespVo();
            vo.setOverdueValue(DEFAULT_OVERDUE_VALUE);
            vo.setOverdueUnit(DEFAULT_OVERDUE_UNIT);
            vo.setWarnPoints(new ArrayList<>());
            vo.setRemindUserIds(new ArrayList<>());
            vo.setRemindPostIds(new ArrayList<>());
            vo.setRemindDeptIds(new ArrayList<>());
            vo.setRemindRoleIds(new ArrayList<>());
            return vo;
        }

        WarnRuleRespVo vo = new WarnRuleRespVo();
        vo.setId(rule.getId());
        vo.setOverdueValue(rule.getOverdueValue());
        vo.setOverdueUnit(rule.getOverdueUnit());
        vo.setWarnPoints(StrUtil.isBlank(rule.getWarnPoints())
                ? new ArrayList<>() : Arrays.asList(rule.getWarnPoints().split(",")));
        vo.setCustomValue(rule.getCustomValue());
        vo.setCustomUnit(rule.getCustomUnit());

        // 触达对象:关联表按类型分组,名称按类型实时解析
        List<FmsTaxRefundFilingWarnRuleRemind> reminds = warnRuleRemindMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundFilingWarnRuleRemind>()
                        .eq(FmsTaxRefundFilingWarnRuleRemind::getRuleId, rule.getId()));
        Map<Integer, List<FmsTaxRefundFilingWarnRuleRemind>> byType = reminds.stream()
                .collect(Collectors.groupingBy(FmsTaxRefundFilingWarnRuleRemind::getRemindType));
        fillRemindGroup(vo::setRemindUserIds, vo::setRemindUserNames,
                byType.get(WarnRemindTypeEnum.USER.getValue()), WarnRemindTypeEnum.USER);
        fillRemindGroup(vo::setRemindPostIds, vo::setRemindPostNames,
                byType.get(WarnRemindTypeEnum.POST.getValue()), WarnRemindTypeEnum.POST);
        fillRemindGroup(vo::setRemindDeptIds, vo::setRemindDeptNames,
                byType.get(WarnRemindTypeEnum.DEPT.getValue()), WarnRemindTypeEnum.DEPT);
        fillRemindGroup(vo::setRemindRoleIds, vo::setRemindRoleNames,
                byType.get(WarnRemindTypeEnum.ROLE.getValue()), WarnRemindTypeEnum.ROLE);
        return vo;
    }

    /**
     * 保存组织预警规则（upsert,事务）:
     * <ol>
     *   <li>校验:逾期线数值必填（注解已覆盖）;四类触达对象可并存但<b>至少一类非空</b>
     *       （E74210,类级条件校验注解写不了,在此手工校验）;</li>
     *   <li>规则行 upsert:按 tenant+org 查已有行——有则 update（version+1,乐观锁）,无则 insert
     *       （uk_tenant_org 兜底并发,撞键即转更新语义）;warnPoints List → 逗号分隔落库;</li>
     *   <li>触达对象"删旧插新":按 rule_id 逻辑删除关联行后整批重建（每类展开为
     *       rule_id + remind_type + remind_id 行,uk_rule_type_remind 防重）。</li>
     * </ol>
     * 保存后立即生效:列表逾期计算、两个定时任务的下次扫描均按新规则执行。
     *
     * @param req 预警规则保存参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void warnRuleSave(WarnRuleSaveReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        int overdueUnit = req.getOverdueUnit() == null ? DEFAULT_OVERDUE_UNIT : req.getOverdueUnit();
        validateDuration(req.getOverdueValue(), overdueUnit, "逾期规则");
        List<String> points = req.getWarnPoints() == null ? List.of() : req.getWarnPoints().stream()
                .filter(StrUtil::isNotBlank).map(String::trim).distinct().toList();
        if (points.contains("CUSTOM")) {
            validateDuration(req.getCustomValue(), req.getCustomUnit(), "自定义预警时间");
        }
        if (points.stream().anyMatch(point ->
                resolveWarnPointOffsetDays(point, req.getCustomValue(), req.getCustomUnit()) == null)) {
            throw new ServiceException(FmsErrorCode.E74214, "预警时间点无效");
        }

        // ② 规则行 upsert
        FmsTaxRefundFilingWarnRule existing = selectOrgRule(user.getTenantId(), user.getOrgId());
        FmsTaxRefundFilingWarnRule rule = existing == null ? new FmsTaxRefundFilingWarnRule() : existing;
        boolean isNew = existing == null;
        rule.setTenantId(user.getTenantId());
        rule.setOrgId(user.getOrgId());
        rule.setOverdueValue(req.getOverdueValue());
        rule.setOverdueUnit(overdueUnit);
        rule.setWarnPoints(points.isEmpty() ? null : String.join(",", points));
        rule.setCustomValue(points.contains("CUSTOM") ? req.getCustomValue() : null);
        rule.setCustomUnit(points.contains("CUSTOM") ? req.getCustomUnit() : null);
        rule.setUpdateBy(user.getUserId());
        rule.setUpdateTime(new java.util.Date());
        List<FmsTaxRefundFilingWarnRuleRemind> reminds = new ArrayList<>();
        collectReminds(rule, user, WarnRemindTypeEnum.USER, req.getRemindUserIds(), reminds);
        collectReminds(rule, user, WarnRemindTypeEnum.POST, req.getRemindPostIds(), reminds);
        collectReminds(rule, user, WarnRemindTypeEnum.DEPT, req.getRemindDeptIds(), reminds);
        collectReminds(rule, user, WarnRemindTypeEnum.ROLE, req.getRemindRoleIds(), reminds);
        if (resolveReceiverUserIds(reminds, user.getOrgId()).isEmpty()) {
            throw new ServiceException(FmsErrorCode.E74210);
        }
        if (isNew) {
            rule.setVersion(1);
            rule.setCreateBy(user.getUserId());
            rule.setCreateTime(rule.getUpdateTime());
            warnRuleMapper.insert(rule);
        } else {
            rule.setVersion(rule.getVersion() == null ? 1 : rule.getVersion() + 1);
            warnRuleMapper.update(rule, new LambdaUpdateWrapper<FmsTaxRefundFilingWarnRule>()
                    .eq(FmsTaxRefundFilingWarnRule::getId, rule.getId())
                    .set(rule.getWarnPoints() == null, FmsTaxRefundFilingWarnRule::getWarnPoints, null)
                    .set(rule.getCustomValue() == null, FmsTaxRefundFilingWarnRule::getCustomValue, null)
                    .set(rule.getCustomUnit() == null, FmsTaxRefundFilingWarnRule::getCustomUnit, null));
        }

        warnRuleRemindMapper.deleteForRule(rule.getId(), user.getOrgId());
        for (FmsTaxRefundFilingWarnRuleRemind remind : reminds) {
            remind.setRuleId(rule.getId());
            warnRuleRemindMapper.insert(remind);
        }
        operationLogService.record(TaxRefundOperationTypeEnum.FILING_WARN_RULE_SAVE, 1);
    }

    private void validateDuration(Integer value, Integer unit, String label) {
        Integer unitDays = unit == null ? null : OVERDUE_UNIT_DAYS.get(unit);
        if (value == null || unitDays == null || value <= 0 || value > Integer.MAX_VALUE / unitDays) {
            throw new ServiceException(FmsErrorCode.E74214, label + "须填写有效数值及日、周、月单位");
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 查当前组织的有效规则行（delete_flag 逻辑删除由 @TableLogic 自动过滤）。
     */
    private FmsTaxRefundFilingWarnRule selectOrgRule(Long tenantId, Long orgId) {
        return warnRuleMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundFilingWarnRule>()
                        .eq(FmsTaxRefundFilingWarnRule::getTenantId, tenantId)
                        .eq(FmsTaxRefundFilingWarnRule::getOrgId, orgId))
                .stream().findFirst().orElse(null);
    }

    /**
     * 组装一类触达对象:ids 按类型实时解析名称（批量 in 查询各自主数据表,查不到的 ID 跳过不占位——
     * 触达对象被删除的场景,发送时同样解析不到,自然不收提醒）。
     */
    private void fillRemindGroup(java.util.function.Consumer<List<Long>> idsSetter,
                                 java.util.function.Consumer<String> namesSetter,
                                 List<FmsTaxRefundFilingWarnRuleRemind> rows, WarnRemindTypeEnum type) {
        List<Long> ids = rows == null ? new ArrayList<>()
                : rows.stream().map(FmsTaxRefundFilingWarnRuleRemind::getRemindId)
                        .filter(Objects::nonNull).collect(Collectors.toList());
        idsSetter.accept(ids);
        if (ids.isEmpty()) {
            namesSetter.accept(null);
            return;
        }
        Map<Long, String> nameMap;
        switch (type) {
            case USER:
                nameMap = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                                .select(SysUser::getUserId, SysUser::getRealName)
                                .in(SysUser::getUserId, ids))
                        .stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName, (a, b) -> a));
                break;
            case POST:
                nameMap = sysPostMapper.selectList(new LambdaQueryWrapper<SysPost>()
                                .select(SysPost::getPostId, SysPost::getPostName)
                                .in(SysPost::getPostId, ids))
                        .stream().collect(Collectors.toMap(SysPost::getPostId, SysPost::getPostName, (a, b) -> a));
                break;
            case DEPT:
                nameMap = sysDeptMapper.selectList(new LambdaQueryWrapper<SysDept>()
                                .select(SysDept::getDeptId, SysDept::getDeptName)
                                .eq(SysDept::getOrgId, SecurityUtil.getUser().getOrgId())
                                .in(SysDept::getDeptId, ids))
                        .stream().collect(Collectors.toMap(SysDept::getDeptId, SysDept::getDeptName, (a, b) -> a));
                break;
            case ROLE:
                nameMap = sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                                .select(SysRole::getRoleId, SysRole::getRoleName)
                                .in(SysRole::getRoleId, ids))
                        .stream().collect(Collectors.toMap(SysRole::getRoleId, SysRole::getRoleName, (a, b) -> a));
                break;
            default:
                nameMap = Collections.emptyMap();
                break;
        }
        namesSetter.accept(ids.stream()
                .map(id -> {
                    String name = nameMap.get(id);
                    // 已删除/不存在的触达对象:名称缺失,以 ID 兜底展示并保留位置（与 ids 逐位对应）
                    return StrUtil.isNotBlank(name) ? name : String.valueOf(id);
                })
                .collect(Collectors.joining(",")));
    }

    /**
     * 收集一类触达对象为关联行（rule_id + remind_type + remind_id,逐 ID 一行）。
     */
    private void collectReminds(FmsTaxRefundFilingWarnRule rule, SecurityUserInfo user,
                                WarnRemindTypeEnum type, List<Long> ids,
                                List<FmsTaxRefundFilingWarnRuleRemind> sink) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        for (Long remindId : ids.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList())) {
            FmsTaxRefundFilingWarnRuleRemind remind = new FmsTaxRefundFilingWarnRuleRemind();
            remind.setTenantId(user.getTenantId());
            remind.setOrgId(user.getOrgId());
            remind.setRuleId(rule.getId());
            remind.setRemindType(type.getValue());
            remind.setRemindId(remindId);
            remind.setDeleteFlag(0);
            remind.setCreateBy(user.getUserId());
            remind.setUpdateBy(user.getUserId());
            remind.setCreateTime(rule.getUpdateTime());
            remind.setUpdateTime(rule.getUpdateTime());
            sink.add(remind);
        }
    }

    // ==================== 定时任务(xxl-job handler 在 job-service) ====================

    /** 定时任务按组织恢复租户上下文，所有业务查询继续由租户拦截器隔离。 */
    public int runForFilingOrganizations(IntSupplier check) {
        int failed = 0;
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            for (FmsTaxRefundFiling scope : warnRuleRemindMapper.selectFilingOrganizations()) {
                SecurityUserInfo user = new SecurityUserInfo();
                user.setTenantId(scope.getTenantId());
                user.setOrgId(scope.getOrgId());
                user.setUserId(-1L);
                user.setRealName("系统");
                HuakeSecurityContextHolder.setContext(user);
                try {
                    if (check.getAsInt() > 0) {
                        failed++;
                    }
                } catch (Exception e) {
                    failed++;
                    log.error("备案预警组织执行失败, tenantId={}, orgId={}", scope.getTenantId(), scope.getOrgId(), e);
                }
            }
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
        return failed;
    }

    /**
     * 任务① 备案逾期检查（每日,xxl-job handler 调用）:
     * 圈「有首笔到账 && 进度&lt;8/8」的候选票,按组织规则(无规则兜底默认 3 个月,1月=30天)判定:
     * <ul>
     *   <li>已过逾期线 && 未标识 → 置主表逾期标识(overdue_flag=1,overdue_time=当天,首逾)+ 推送催办
     *       (仅首逾推送一次,重复催办节奏待产品 Q3 定稿);</li>
     *   <li>已完成备案(8/8) && 已标识 → 消除标识(overdue_flag=0,overdue_time 保留追溯)。</li>
     * </ul>
     * 推送失败单票吞异常仅记日志,不阻断整体扫描。
     */
    public int checkFilingOverdue() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Map<String, Object>> billRows = warnRuleRemindMapper.selectOverdueCandidates(user.getOrgId());
        FmsTaxRefundFilingWarnRule orgRule = selectOrgRule(user.getTenantId(), user.getOrgId());
        Date today = new Date();
        int marked = 0;
        int cleared = 0;
        int failed = 0;
        for (Map<String, Object> row : billRows) {
            try {
                Long filingId = asLong(row.get("filingId"));
                Long orgId = asLong(row.get("orgId"));
                Long tenantId = asLong(row.get("tenantId"));
                String customsNo = StrUtil.toStringOrNull(row.get("customsNo"));
                int progressCount = asInt(row.get("progressCount"));
                Date firstReceipt = (Date) row.get("firstReceiptDate");
                Object flag = row.get("overdueFlag");
                boolean overdueFlag = Boolean.TRUE.equals(flag) || (flag instanceof Number n && n.intValue() == 1);
                FmsTaxRefundFilingWarnRule rule = orgRule;
                int days = resolveOverdueDays(rule);
                boolean overdue = progressCount < 8 && firstReceipt != null
                        && today.after(DateUtil.endOfDay(DateUtil.offsetDay(firstReceipt, days)));
                if (!overdue) {
                    if (overdueFlag) {
                        cleared += warnRuleRemindMapper.clearOverdueFlag(filingId);
                    }
                    continue;
                }
                if (!overdueFlag) {
                    if (row.get("overdueTime") == null) {
                        sendOnce("overdue:" + tenantId + ":" + orgId + ":" + filingId,
                                () -> pushFilingMessage(rule, orgId, tenantId, filingId, asLong(row.get("ownerId")), customsNo, progressCount, days));
                    }
                    marked += warnRuleRemindMapper.markOverdueFlag(filingId, today);
                }
            } catch (Exception e) {
                // 单票处理失败不阻断整体扫描
                failed++;
                log.error("备案逾期检查单票处理失败, row={}", row, e);
            }
        }
        log.info("备案逾期检查完成:新逾期 {} 票,消除 {} 票,失败 {} 票", marked, cleared, failed);
        return failed;
    }

    /** 同一票、到账日期及预警偏移仅提醒一次，发送异常由下次扫描重试。 */
    public int checkFilingWarnRemind() {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsTaxRefundFilingWarnRule rule = selectOrgRule(user.getTenantId(), user.getOrgId());
        if (rule == null || StrUtil.isBlank(rule.getWarnPoints())) {
            return 0;
        }
        List<Integer> offsets = Arrays.stream(rule.getWarnPoints().split(","))
                .map(point -> resolveWarnPointOffsetDays(point, rule.getCustomValue(), rule.getCustomUnit()))
                .filter(Objects::nonNull).distinct().sorted().toList();
        if (offsets.isEmpty()) {
            return 0;
        }
        int pushed = 0;
        int failed = 0;
        Date now = new Date();
        for (Map<String, Object> row : warnRuleRemindMapper.selectWarnRemindCandidates(rule.getOrgId(), offsets)) {
            try {
                Long tenantId = asLong(row.get("tenantId"));
                Long filingId = asLong(row.get("filingId"));
                String customsNo = StrUtil.toStringOrNull(row.get("customsNo"));
                int progressCount = asInt(row.get("progressCount"));
                Date receipt = (Date) row.get("firstReceiptDate");
                String receiptDay = DateUtil.formatDate(receipt);
                for (Integer days : offsets) {
                    if (now.before(DateUtil.beginOfDay(DateUtil.offsetDay(receipt, days)))) {
                        break;
                    }
                    String event = "warn:" + tenantId + ":" + rule.getOrgId() + ":"
                            + filingId + ":" + receiptDay + ":" + days;
                    if (sendOnce(event, () -> pushFilingMessage(rule, rule.getOrgId(), tenantId,
                            filingId, asLong(row.get("ownerId")), customsNo, progressCount, days))) {
                        pushed++;
                    }
                }
            } catch (Exception e) {
                failed++;
                log.error("备案预警提醒单票推送失败, row={}", row, e);
            }
        }
        log.info("备案预警提醒完成:推送 {} 票次,失败 {} 票", pushed, failed);
        return failed;
    }

    // ==================== 任务私有方法 ====================

    /**
     * 逾期线天数解析:规则存在且配置有效 → 数值×单位系数;无规则 → 兜底默认 3×30=90 天
     * (产品确认口径,与列表逾期判定 page() 共用同一换算标准:1周=7天,1月=30天)。
     */
    static int resolveOverdueDays(FmsTaxRefundFilingWarnRule rule) {
        if (rule != null && rule.getOverdueValue() != null && rule.getOverdueUnit() != null) {
            Integer unitDays = OVERDUE_UNIT_DAYS.get(rule.getOverdueUnit());
            if (unitDays != null) {
                return rule.getOverdueValue() * unitDays;
            }
        }
        return DEFAULT_OVERDUE_VALUE * 30;
    }

    /**
     * 预警点偏移天数解析(AFTER_1_MONTH=30/AFTER_2_MONTH=60/AFTER_3_MONTH=90/CUSTOM=数值×单位系数,
     * 1月=30天口径),未识别的点返回 null 跳过。
     */
    private Integer resolveWarnPointOffsetDays(String point, Integer customValue, Integer customUnit) {
        switch (point) {
            case "AFTER_1_MONTH":
                return 30;
            case "AFTER_2_MONTH":
                return 60;
            case "AFTER_3_MONTH":
                return 90;
            case "CUSTOM":
                if (customValue == null || customUnit == null) {
                    return null;
                }
                Integer unitDays = OVERDUE_UNIT_DAYS.get(customUnit);
                return unitDays == null ? null : customValue * unitDays;
            default:
                return null;
        }
    }

    /** 业务去重以备案票和提醒节点为单位，消息明细由消息系统留存。 */
    private boolean sendOnce(String event, BooleanSupplier send) {
        String key = "tax-refund:filing:reminder:" + event;
        String lock = key + ":lock";
        String token = UUID.randomUUID().toString();
        if (!Boolean.TRUE.equals(RedisUtil.tryLock(lock, token, 10, TimeUnit.MINUTES))) {
            throw new IllegalStateException("同一备案提醒正在发送");
        }
        try {
            if (RedisUtil.strGet(key) != null) {
                return false;
            }
            if (!send.getAsBoolean()) {
                return false;
            }
            RedisUtil.strSet(key, "sent");
            return true;
        } finally {
            RedisUtil.unlock(lock, token);
        }
    }

    private boolean pushFilingMessage(FmsTaxRefundFilingWarnRule rule, Long orgId, Long tenantId,
                                      Long filingId, Long ownerId, String customsNo, int progressCount, int days) {
        Set<Long> receiverIds = new LinkedHashSet<>();
        if (rule != null) {
            List<FmsTaxRefundFilingWarnRuleRemind> reminds = warnRuleRemindMapper.selectList(
                    new LambdaQueryWrapper<FmsTaxRefundFilingWarnRuleRemind>()
                            .eq(FmsTaxRefundFilingWarnRuleRemind::getOrgId, orgId)
                            .eq(FmsTaxRefundFilingWarnRuleRemind::getRuleId, rule.getId()));
            receiverIds.addAll(resolveReceiverUserIds(reminds, orgId));
        }
        receiverIds.addAll(warnRuleRemindMapper.selectMissingContractOwnerIds(filingId, orgId));
        if (receiverIds.isEmpty()) {
            return false;
        }
        MessagePushParam param = new MessagePushParam();
        param.setToIds(new ArrayList<>(receiverIds));
        param.setTenantId(tenantId);
        param.setOrgId(orgId);
        param.setBodyParam(new MessageBodyParam(new Object[]{customsNo,
                progressCount + "/8", days + "天"}));
        param.setMessageJumpParamVos(param.addMessageJump(filingId, BizSourceBillTypeEnum.TAX_REFUND_FILING,
                customsNo, ownerId));
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.FILING_OVERDUE_MSG, param);
        return true;
    }

    private List<Long> resolveReceiverUserIds(List<FmsTaxRefundFilingWarnRuleRemind> reminds, Long orgId) {
        if (reminds.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> receiverIds = new LinkedHashSet<>();
        for (FmsTaxRefundFilingWarnRuleRemind remind : reminds) {
            if (Objects.equals(remind.getRemindType(), WarnRemindTypeEnum.USER.getValue())) {
                // 人员直用:发送时过滤禁用账号
                SysUser u = sysUserMapper.selectById(remind.getRemindId());
                if (u != null && Objects.equals(orgId, u.getOrgId())
                        && Integer.valueOf(0).equals(u.getUserStatus())) {
                    receiverIds.add(remind.getRemindId());
                }
            } else if (Objects.equals(remind.getRemindType(), WarnRemindTypeEnum.POST.getValue())) {
                receiverIds.addAll(warnRuleRemindMapper.selectUserIdsByPost(remind.getRemindId(), orgId));
            } else if (Objects.equals(remind.getRemindType(), WarnRemindTypeEnum.DEPT.getValue())) {
                receiverIds.addAll(warnRuleRemindMapper.selectUserIdsByDept(remind.getRemindId(), orgId));
            } else if (Objects.equals(remind.getRemindType(), WarnRemindTypeEnum.ROLE.getValue())) {
                receiverIds.addAll(warnRuleRemindMapper.selectUserIdsByRole(remind.getRemindId(), orgId));
            }
        }
        return new ArrayList<>(receiverIds);
    }

    private long asLong(Object o) {
        return o instanceof Number ? ((Number) o).longValue() : 0L;
    }

    private int asInt(Object o) {
        return o instanceof Number ? ((Number) o).intValue() : 0;
    }
}
