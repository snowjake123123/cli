package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttAdjustRecordMapper;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttDayResultMapper;
import com.huake.erp.hr.dao.attendance.HrAttPunchEventMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftSegmentMapper;
import com.huake.erp.hr.entity.attendance.HrAttAdjustRecord;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.enums.attendance.HrAttAdjustTargetTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttAdjustTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttSlotResultEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.HrEmployeePermissionService;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.HrAttDayChangeLocks;
import com.huake.erp.hr.service.attendance.internal.model.HrAttDayCalcInput;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcContext;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcReasonEnum;
import com.huake.erp.hr.service.attendance.internal.result.HrAttDayCalcOutput;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.req.HrEmployeeFilePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordAdjustCalculateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordAdjustDetailReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordAdjustReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordApplyRecalculateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordAdjustDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordAdjustNodeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordAdjustRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordDaySummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordPageResultRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StopWatch;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 考勤记录分页和管理员调整服务，详情查询独立只读。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Slf4j
@Service
public class HrAttRecordService extends ServiceImpl<HrAttDayResultMapper, HrAttDayResult> {

    /**
     * 管理员调整事实被新的调整替换时的失效原因类型，沿用其他失效口径。
     */
    private static final int ADJUST_REPLACED_INVALID_REASON = 5;

    @Resource
    private HrAttAdjustRecordMapper hrAttAdjustRecordMapper;

    @Resource
    private HrAttDayCalcService hrAttDayCalcService;
    @Resource
    private HrAttDayNodeSyncService hrAttDayNodeSyncService;
    @Resource
    private HrAttPunchEventMapper hrAttPunchEventMapper;
    @Resource
    private HrAttApplyMapper hrAttApplyMapper;
    @Resource
    private HrAttAdminService hrAttAdminService;
    @Resource
    private HrAttApplyResultPortAdapter hrAttApplyResultPortAdapter;

    @Resource
    private HrEmployeePermissionService hrEmployeePermissionService;

    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private HrAttShiftMapper hrAttShiftMapper;
    @Resource
    private HrAttShiftSegmentMapper hrAttShiftSegmentMapper;

    /**
     * 分页查询员工档案权限内的考勤日结果，动态段列不受业务筛选影响。
     *
     * @param reqVo 查询条件
     * @return 组织权限内最大段号和筛选后的分页结果
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<HrAttRecordPageResultRespVo> page(HrAttRecordPageReqVo reqVo) {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start("permission");
        // 1. 组织和员工权限来自服务端，同一份权限同时用于明细与最大段号。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttRecordPageReqVo query = prepareQuery(reqVo, simpleUser);
        validateSelectedIds(query.getEmployeeIds());
        validateSelectedIds(query.getDeptIds());
        log.debug("考勤记录分页开始，orgId={}，pageNum={}，pageSize={}",
                simpleUser.getOrgId(), reqVo.getPageNum(), reqVo.getPageSize());
        stopWatch.stop();
        // 2. 明细带业务筛选，最大段号只带组织和权限，空分页仍保留权限内表头。
        Page<HrAttRecordPageRespVo> page = new Page<>(query.getPageNum(), query.getPageSize());
        HrAttRecordPageResultRespVo result = new HrAttRecordPageResultRespVo();
        stopWatch.start("pageQuery");
        result.setPage(baseMapper.selectRecordPage(page, query));
        stopWatch.stop();
        fillPageDisplay(result.getPage(), simpleUser.getOrgId(), stopWatch);
        stopWatch.start("maxSegment");
        result.setMaxSegmentNo(baseMapper.selectOrgMaxSegmentNo(query));
        stopWatch.stop();
        String stages = Arrays.stream(stopWatch.getTaskInfo())
                .map(task -> String.format(Locale.ROOT, "%s=%dms", task.getTaskName(), task.getTimeMillis()))
                .collect(Collectors.joining(","));
        log.info("考勤记录分页完成，orgId={}，pageNum={}，pageSize={}，total={}，maxSegmentNo={}，totalMs={}，stages=[{}]",
                simpleUser.getOrgId(), query.getPageNum(), query.getPageSize(), result.getPage().getTotal(),
                result.getMaxSegmentNo(), stopWatch.getTotalTimeMillis(), stages);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询后只为当前页补充四类申请条数及国际化出勤时长，不逐行查询数据库。
     *
     * @param page      已完成数据库分页且授权过滤的结果
     * @param orgId     可信组织ID
     * @param stopWatch 本次分页的分段计时器
     */
    private void fillPageDisplay(Page<HrAttRecordPageRespVo> page, Long orgId, StopWatch stopWatch) {
        List<HrAttRecordPageRespVo> rows = page.getRecords();
        if (rows.isEmpty()) {
            return;
        }
        // 1. 只读取已冻结版本及班次时段，不装配完整组配置或公共日历。
        stopWatch.start("applyRange");
        fillApplyRanges(rows, orgId);
        stopWatch.stop();
        // 2. 用同一归属片段一次聚合四类条数；多个请假覆盖片段不能重复计单。
        stopWatch.start("applyCounts");
        Map<Long, HrAttRecordPageRespVo> counts = baseMapper.selectPageApplyCounts(orgId, rows).stream()
                .collect(Collectors.toMap(HrAttRecordPageRespVo::getId, Function.identity()));
        stopWatch.stop();
        stopWatch.start("format");
        Locale locale = UserLocaleContextHolder.getLocale();
        String minutesPattern = i18nConverter.convertConstant("hr.att.sign.in.duration.minutes", locale);
        String hoursPattern = i18nConverter.convertConstant("hr.att.sign.in.duration.hours", locale);
        String combinedPattern = i18nConverter.convertConstant("hr.att.sign.in.duration.hours.minutes", locale);
        for (HrAttRecordPageRespVo row : rows) {
            HrAttRecordPageRespVo count = counts.get(row.getId());
            row.setLeaveApplyCount(count == null ? 0 : count.getLeaveApplyCount());
            row.setOutApplyCount(count == null ? 0 : count.getOutApplyCount());
            row.setTravelApplyCount(count == null ? 0 : count.getTravelApplyCount());
            row.setOvertimeApplyCount(count == null ? 0 : count.getOvertimeApplyCount());
            Integer minutes = row.getAttendanceMinutes();
            if (minutes == null || minutes <= 0) {
                row.setAttendanceDurationText(null);
                continue;
            }
            int hours = minutes / 60;
            int remainingMinutes = minutes % 60;
            if (hours == 0) {
                row.setAttendanceDurationText(String.format(Locale.ROOT, minutesPattern, remainingMinutes));
            } else if (remainingMinutes == 0) {
                row.setAttendanceDurationText(String.format(Locale.ROOT, hoursPattern, hours));
            } else {
                row.setAttendanceDurationText(String.format(Locale.ROOT, combinedPattern, hours, remainingMinutes));
            }
        }
        stopWatch.stop();
        stopWatch.start("slotResults");
        fillSlotResultTexts(rows, orgId);
        stopWatch.stop();
    }

    /**
     * 批量计算当前页申请结束边界，只使用已保存的冻结版本，不重查人员范围或最新排班。
     *
     * @param rows  已授权当前页记录
     * @param orgId 可信组织ID
     */
    private void fillApplyRanges(List<HrAttRecordPageRespVo> rows, Long orgId) {
        List<HrAttRecordPageRespVo> nativeRows = rows.stream()
                .filter(row -> Integer.valueOf(1).equals(row.getSource())).toList();
        List<Long> boundIds = nativeRows.stream().filter(row -> row.getGroupVersionId() != null)
                .map(HrAttRecordPageRespVo::getId).toList();
        Map<Long, HrAttGroupVersion> versions = boundIds.isEmpty() ? Map.of()
                : baseMapper.selectPageVersionIdentities(orgId, boundIds).stream()
                .collect(Collectors.toMap(HrAttGroupVersion::getId, Function.identity()));
        List<Long> shiftIds = nativeRows.stream().map(HrAttRecordPageRespVo::getShiftVersionId)
                .filter(Objects::nonNull).distinct().toList();
        // 班次主档即使后来删除，显式版本仍按原查询允许读取；缺失版本不能当成无排班。
        Map<Long, HrAttShift> shifts = shiftIds.isEmpty() ? Map.of()
                : hrAttShiftMapper.selectByVersionIds(orgId, shiftIds).stream()
                .collect(Collectors.toMap(HrAttShift::getShiftVersionId, Function.identity()));
        if (shifts.size() != shiftIds.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        Map<Long, List<HrAttShiftSegment>> segments = shiftIds.isEmpty() ? Map.of()
                : hrAttShiftSegmentMapper.listByVersionIds(shiftIds, orgId).stream()
                .collect(Collectors.groupingBy(HrAttShiftSegment::getShiftVersionId));
        Long tenantId = nativeRows.isEmpty() ? null : nativeRows.get(0).getTenantId();
        for (HrAttRecordPageRespVo row : rows) {
            boolean nativeSource = Integer.valueOf(1).equals(row.getSource());
            if (nativeSource) {
                validatePageBasis(row, orgId, tenantId, versions, shifts);
            }
            List<HrAttShiftSegment> daySegments = nativeSource && row.getShiftVersionId() != null
                    ? segments.getOrDefault(row.getShiftVersionId(), List.of()) : List.of();
            row.setApplyRangeEnd(HrAttDayCalcService.applyRangeEnd(row.getAttendanceDate(), daySegments));
        }
    }

    /**
     * 轻量边界计算仍校验明确冻结版本的存在性与身份，不因移除完整配置装配而放宽隔离。
     *
     * @param row      原生日结果
     * @param orgId    可信组织ID
     * @param tenantId 本批次的租户身份
     * @param versions 已绑定组版本索引
     * @param shifts   已绑定班次版本索引
     */
    private void validatePageBasis(HrAttRecordPageRespVo row, Long orgId, Long tenantId,
                                   Map<Long, HrAttGroupVersion> versions, Map<Long, HrAttShift> shifts) {
        if (!Objects.equals(orgId, row.getOrgId()) || !Objects.equals(tenantId, row.getTenantId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        if (row.getGroupVersionId() != null) {
            HrAttGroupVersion version = versions.get(row.getGroupVersionId());
            if (version == null || !Objects.equals(orgId, version.getOrgId()) || !Objects.equals(tenantId, version.getTenantId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
            }
        }
        if (row.getShiftVersionId() != null) {
            HrAttShift shift = shifts.get(row.getShiftVersionId());
            if (shift == null || !Objects.equals(orgId, shift.getOrgId()) || !Objects.equals(tenantId, shift.getTenantId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
            }
        }
    }

    /**
     * 按最终固定槽编码格式化结果，仅在有迟到/早退时批量加载可靠节点分钟。
     *
     * @param rows  已授权当前页记录
     * @param orgId 可信组织ID
     */
    private void fillSlotResultTexts(List<HrAttRecordPageRespVo> rows, Long orgId) {
        // 1. 只查询需要异常分钟的原生行，避免正常页额外加载节点；查询在循环外完成。
        List<Long> ids = rows.stream().filter(row -> Integer.valueOf(1).equals(row.getSource()))
                .filter(row -> HrAttDaySlotProjector.SLOT_PREFIXES.stream().anyMatch(prefix -> {
                    Integer code = BeanUtil.getProperty(row, prefix + "Result");
                    return code != null && (code == 4 || code == 5 || code == 7 || code == 8);
                })).map(HrAttRecordPageRespVo::getId).toList();
        List<HrAttDayNode> nodes = ids.isEmpty() ? List.of() : baseMapper.selectPageResultNodes(orgId, ids);
        Map<String, List<HrAttDayNode>> byDay = nodes.stream().collect(Collectors.groupingBy(node ->
                node.getUserId() + ":" + node.getEmployeeId() + ":" + HrAttBusinessDate.of(node.getAttendanceDate())));
        Map<Integer, String> labels = new HashMap<>();
        for (HrAttSlotResultEnum value : HrAttSlotResultEnum.values()) {
            labels.put(value.getCode(), i18nConverter.convertConstant("hr.att.record.slot.result." + value.getCode(),
                    UserLocaleContextHolder.getLocale()));
        }
        String pattern = i18nConverter.convertConstant("hr.att.record.slot.result.minutes", UserLocaleContextHolder.getLocale());
        // 2. 结果名称以槽为准，分钟以唯一匹配且事实时间一致的节点为准，不采用全天汇总。
        for (HrAttRecordPageRespVo row : rows) {
            String dayKey = row.getUserId() + ":" + row.getEmployeeId() + ":" + HrAttBusinessDate.of(row.getAttendanceDate());
            List<HrAttDayNode> candidates = byDay.getOrDefault(dayKey, List.of());
            for (String prefix : HrAttDaySlotProjector.SLOT_PREFIXES) {
                Integer code = BeanUtil.getProperty(row, prefix + "Result");
                String label = code == null ? null : labels.get(code);
                Integer minutes = slotResultMinutes(row, prefix, candidates);
                String text = label != null && minutes != null && minutes > 0
                        ? String.format(Locale.ROOT, pattern, label, minutes) : label;
                BeanUtil.setProperty(row, prefix + "ResultText", text);
            }
        }
    }

    /**
     * 指定日固定槽文案复用分页口径，仅有异常时查询已保存的节点分钟。
     *
     * @param row   指定日结果，无结果时为空
     * @param orgId 已授权组织
     */
    public void fillDaySlotResultTexts(HrAttRecordDaySummaryRespVo row, Long orgId) {
        if (row == null) {
            return;
        }
        HrAttRecordPageRespVo display = BeanUtil.copyProperties(row, HrAttRecordPageRespVo.class);
        display.setId(row.getResultId());
        fillSlotResultTexts(List.of(display), orgId);
        for (String prefix : HrAttDaySlotProjector.SLOT_PREFIXES) {
            BeanUtil.setProperty(row, prefix + "ResultText", BeanUtil.getProperty(display, prefix + "ResultText"));
        }
    }

    /**
     * 读取唯一基础端点对应的已计算异常分钟，不做时间差或阈值重算。
     *
     * @param row    已保存固定槽结果
     * @param prefix 固定槽前缀
     * @param nodes  本员工业务日有效基础节点
     * @return 可靠分钟数，无法确定时为空
     */
    private Integer slotResultMinutes(HrAttRecordPageRespVo row, String prefix, List<HrAttDayNode> nodes) {
        Integer code = BeanUtil.getProperty(row, prefix + "Result");
        if (code == null || code != 4 && code != 5 && code != 7 && code != 8) {
            return null;
        }
        Date scheduled = BeanUtil.getProperty(row, prefix + "ScheduledTime");
        Date actual = BeanUtil.getProperty(row, prefix + "ActualTime");
        if (scheduled == null || actual == null) {
            return null;
        }
        int segment = Integer.parseInt(prefix.substring(prefix.length() - 1));
        int direction = prefix.startsWith("on") ? 1 : 2;
        List<HrAttDayNode> matches = nodes.stream().filter(node -> Objects.equals(node.getSegmentNo(), segment)
                && Objects.equals(node.getNodeDirection(), direction)
                && node.getShiftScheduledTime() != null && node.getShiftScheduledTime().getTime() == scheduled.getTime()
                && node.getActualTime() != null && node.getActualTime().getTime() == actual.getTime()).limit(2).toList();
        // 人工改异常但无可靠分钟、历史缺依据或节点归属不唯一，只展示名称，不伪造0分钟。
        if (matches.size() != 1) {
            return null;
        }
        return code == 8 ? matches.get(0).getEarlyMinutes() : matches.get(0).getLateMinutes();
    }

    /**
     * 姓名动态漏斗，候选来自当前权限可见日结果，不受已选漏斗值联动限制。
     *
     * @param reqVo 普通查询上下文及漏斗搜索、已选置顶
     * @return 数据库分页的员工档案ID与名称
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<Page<DownListVo>> funnelEmployee(HrAttRecordPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤姓名漏斗开始，orgId={}，pageNum={}", simpleUser.getOrgId(), reqVo.getPageNum());
        // 1. 复制查询并覆盖可信权限，清除全部漏斗筛选，不修改调用方原请求。
        HrAttRecordPageReqVo query = prepareFunnelQuery(reqVo, simpleUser);
        // 2. 数据库完成去重、置顶和分页，只在内存补空值国际化展示。
        Page<DownListVo> page = baseMapper.funnelEmployee(new Page<>(query.getPageNum(), query.getPageSize()), query);
        fillNullLabels(page, query.getNullFunnelLabel());
        log.debug("考勤姓名漏斗完成，orgId={}，total={}", simpleUser.getOrgId(), page.getTotal());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 部门动态漏斗，保留普通搜索/日期上下文，不受姓名或其他漏斗选择限制。
     *
     * @param reqVo 普通查询上下文及漏斗搜索、已选置顶
     * @return 数据库分页的部门ID与名称
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<Page<DownListVo>> funnelDept(HrAttRecordPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤部门漏斗开始，orgId={}，pageNum={}", simpleUser.getOrgId(), reqVo.getPageNum());
        // 1. 部门与姓名漏斗共用同一权限和普通查询上下文。
        HrAttRecordPageReqVo query = prepareFunnelQuery(reqVo, simpleUser);
        // 2. 不在内存截取分页，空桶统一使用-99并国际化展示。
        Page<DownListVo> page = baseMapper.funnelDept(new Page<>(query.getPageNum(), query.getPageSize()), query);
        fillNullLabels(page, query.getNullFunnelLabel());
        log.debug("考勤部门漏斗完成，orgId={}，total={}", simpleUser.getOrgId(), page.getTotal());
        return BaseResult.ofSuccess(page);
    }

    private HrAttRecordPageReqVo prepareQuery(HrAttRecordPageReqVo request, SimpleUserInfo simpleUser) {
        HrAttRecordPageReqVo query = BeanUtil.copyProperties(request, HrAttRecordPageReqVo.class);
        // 交互查询还会补查节点、申请和动态表头；大批量数据走独立导出链路。
        if (query.getPageNum() == null || query.getPageNum() < 1 || query.getPageSize() == null
                || query.getPageSize() < 1 || query.getPageSize() > 200) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        query.setOrgId(simpleUser.getOrgId());
        query.setUserId(simpleUser.getUserId());
        applyEmployeePermission(query);
        if (Objects.nonNull(request.getEndDate())) {
            query.setEndDate(DateUtil.endOfDay(request.getEndDate()));
        }
        return query;
    }

    /**
     * 考勤管理员可查询组织内全部人员，其余用户沿用员工档案权限；覆盖客户端权限值。
     *
     * @param query 待覆盖的查询副本
     */
    private void applyEmployeePermission(HrAttRecordPageReqVo query) {
        query.setHasAllPermission(false);
        query.setPermissionDeptIds(null);
        query.setPermissionEmployeeIds(null);
        if (hrAttAdminService.isCurrentUserAdmin()) {
            query.setHasAllPermission(true);
            return;
        }
        HrEmployeeFilePageReqVo permission = new HrEmployeeFilePageReqVo();
        hrEmployeePermissionService.applyPermission(permission, SecurityUtil.getUser());
        query.setHasAllPermission(permission.getHasAllPermission());
        query.setPermissionDeptIds(permission.getPermissionDeptIds());
        query.setPermissionEmployeeIds(permission.getPermissionEmployeeIds());
    }

    private HrAttRecordPageReqVo prepareFunnelQuery(HrAttRecordPageReqVo request, SimpleUserInfo simpleUser) {
        HrAttRecordPageReqVo query = prepareQuery(request, simpleUser);
        query.setEmployeeIds(null);
        query.setDeptIds(null);
        query.setDayStatuses(null);
        query.setSources(null);
        query.setSorts(null);
        query.setNullFunnelLabel(i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale()));
        if (query.getFunnelSorts() != null) {
            try {
                List<Long> ids = query.getFunnelSorts().stream().map(Long::valueOf).toList();
                validateSelectedIds(ids);
            } catch (NumberFormatException exception) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
        }
        return query;
    }

    /**
     * 测试使用：管理员对有员工数据权限的已保存原生日补算生效或已取消申请的影响。
     *
     * @param request 原生日结果、版本及关联申请
     * @return 补算完成
     */
    public BaseResult<Void> recalculateApplication(HrAttRecordApplyRecalculateReqVo request) {
        SimpleUserInfo operator = SecurityUtil.getSimpleUser();
        // 1. 功能权限和员工数据权限均需满足，不允许普通员工借已通过申请重建他人结果。
        if (!SecurityUtil.getUser().isOrgGeneralManager() && !hrAttAdminService.isCurrentUserAdmin()) {
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
        HrAttRecordPageReqVo scope = new HrAttRecordPageReqVo();
        scope.setOrgId(operator.getOrgId());
        // 测试补算仍校验原有员工权限，不沿用查询场景的管理员全组织范围。
        HrEmployeeFilePageReqVo permission = new HrEmployeeFilePageReqVo();
        hrEmployeePermissionService.applyPermission(permission, SecurityUtil.getUser());
        scope.setHasAllPermission(permission.getHasAllPermission());
        scope.setPermissionDeptIds(permission.getPermissionDeptIds());
        scope.setPermissionEmployeeIds(permission.getPermissionEmployeeIds());
        HrAttRecordPageRespVo permitted = baseMapper.selectRecalculationRecord(request.getResultId(), scope);
        if (permitted == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        // 2. 员工和业务日只从已授权记录读取，持两锁后再经代理开启事务。
        List<String> locks = HrAttDayChangeLocks.acquire(operator.getTenantId(), operator.getOrgId(),
                permitted.getUserId(), permitted.getAttendanceDate());
        try {
            return SpringUtil.getBean(HrAttRecordService.class).doRecalculateApplication(request, operator, permitted);
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    /**
     * 在员工业务日锁内仅重算申请结果，复用冻结依据与CAS，不兑现审批资源。
     *
     * @param request   指定补算及版本
     * @param operator  已通过功能权限的操作人
     * @param permitted 已授权的员工日身份
     * @return 补算完成
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> doRecalculateApplication(HrAttRecordApplyRecalculateReqVo request,
                                                     SimpleUserInfo operator, HrAttRecordPageRespVo permitted) {
        HrAttDayResult before = baseMapper.selectDay(operator.getOrgId(), permitted.getUserId(),
                HrAttBusinessDate.of(permitted.getAttendanceDate()), true);
        if (before == null || !Objects.equals(before.getId(), request.getResultId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        if (!Objects.equals(before.getVersion(), request.getVersion())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        HrAttApply apply = hrAttApplyMapper.selectById(request.getApplyId());
        // 取消审批已通过即为取消口径：可能已落「已取消」，也可能仍在「已通过」等待退账事件完成。
        boolean cancelled = apply != null
                && PcsFlowStateEnum.AGREED.getCode().equals(apply.getCancelFlowStatus());
        if (!HrAttSourceEnum.NATIVE.getCode().equals(before.getSource()) || !JHLongUtil.isNotNullOrZero(before.getGroupVersionId())
                || HrAttBusinessDate.of(before.getAttendanceDate()).isAfter(HrAttBusinessDate.of(new Date()))
                || apply == null || !Objects.equals(apply.getOrgId(), operator.getOrgId())
                || !Objects.equals(apply.getTenantId(), operator.getTenantId())
                || !Objects.equals(apply.getUserId(), before.getUserId())
                || !Objects.equals(apply.getEmployeeId(), before.getEmployeeId())
                || !Integer.valueOf(1).equals(apply.getSource())
                || (!cancelled && (!HrAttBusinessStatusEnum.APPROVED.getCode().equals(apply.getBusinessStatus())
                || PcsFlowStateEnum.AGREED.getCode().equals(apply.getCancelFlowStatus())))
                || apply.getApplyType() == null || !List.of(1, 2, 3, 4).contains(apply.getApplyType())
                || !hrAttApplyResultPortAdapter.affectsDay(apply, HrAttBusinessDate.of(before.getAttendanceDate()))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 3. 仅进入申请结果重算，不重放可靠事件、审批、额度兑现或补卡落账。
        hrAttDayCalcService.recalculate(HrAttDayCalcService.buildUser(operator.getTenantId(), operator.getOrgId(), before.getUserId()),
                before.getAttendanceDate(), null,
                HrAttRecalcContext.of(cancelled ? HrAttRecalcReasonEnum.APPLY_CANCEL : HrAttRecalcReasonEnum.APPLY_EFFECT,
                        before.getAttendanceDate(), apply.getId(),
                        "manual-apply-result:" + before.getId() + ":" + before.getVersion()));
        log.info("申请结果指定日补算完成，operatorId={}，resultId={}，applyId={}，day={}",
                operator.getUserId(), before.getId(), apply.getId(), before.getAttendanceDate());
        return BaseResult.ofSuccess();
    }

    private void validateSelectedIds(List<Long> ids) {
        if (ids != null && ids.stream().anyMatch(id -> !Objects.equals(id, NullDefaultConstants.NULL_LONG)
                && (!JHLongUtil.isNotNullOrZero(id) || id < 0))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    private void fillNullLabels(Page<DownListVo> page, String label) {
        page.getRecords().stream().filter(item -> Objects.equals(item.getId(), NullDefaultConstants.NULL_LONG))
                .forEach(item -> item.setValue(label));
    }

    /**
     * 使用业务日锁和乐观锁调整指定固定槽，日汇总派生更新并写入审计。
     *
     * @param reqVo 调整内容
     * @return 保存后的日结果ID与CAS版本
     */
    public BaseResult<HrAttRecordAdjustRespVo> adjust(HrAttRecordAdjustReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤记录调整入口，orgId={}，resultId={}，operatorId={}",
                simpleUser.getOrgId(), reqVo.getId(), simpleUser.getUserId());
        // 1. 事务外校验组织归属并确定锁目标，避免事务快照早于并发重算提交。
        HrAttRecordPageRespVo permitted = baseMapper.selectRecordDetail(reqVo.getId(), simpleUser.getOrgId());
        if (permitted == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        List<String> locks = HrAttDayChangeLocks.acquire(simpleUser.getTenantId(), simpleUser.getOrgId(),
                permitted.getUserId(), permitted.getAttendanceDate());
        try {
            // 2. 持锁后经代理开启事务，节点有效性校验与结果更新不可被重算穿插。
            return SpringUtil.getBean(HrAttRecordService.class).doAdjust(reqVo, simpleUser);
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    /**
     * 按日结果ID读取考勤调整详情：人员日摘要及实际存在的固定槽节点，不重算。
     *
     * @param reqVo 日结果ID
     * @return 调整详情
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<HrAttRecordAdjustDetailRespVo> adjustDetail(HrAttRecordAdjustDetailReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤调整详情开始，orgId={}，resultId={}", simpleUser.getOrgId(), reqVo.getId());
        // 1. 按组织边界校验日结果，再读取已保存的固定槽和原生节点。
        HrAttRecordPageRespVo permitted = baseMapper.selectRecordDetail(reqVo.getId(), simpleUser.getOrgId());
        if (permitted == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttDayResult result = baseMapper.selectById(reqVo.getId());
        if (result == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        List<HrAttDayNode> nodes = hrAttDayNodeSyncService.listExistingNativeNodes(simpleUser.getOrgId(),
                result.getUserId(), result.getAttendanceDate());
        HrAttRecordAdjustDetailRespVo response = summary(result);
        response.setNodes(adjustNodes(result, nodes, Set.of()));
        log.debug("考勤调整详情完成，resultId={}，nodeCount={}", reqVo.getId(), response.getNodes().size());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 按调整后的节点时间试算节点结果和日汇总，复用正式计算内核，不写库、不写审计和确认变化。
     *
     * @param reqVo 日结果、页面版本、组版本和调整时间
     * @return 试算后的调整详情
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public BaseResult<HrAttRecordAdjustDetailRespVo> calculate(HrAttRecordAdjustCalculateReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤调整试算开始，orgId={}，resultId={}", simpleUser.getOrgId(), reqVo.getId());
        // 1. 组织归属、页面版本和组版本须与当前结果一致，过期页面不能用于试算。
        HrAttRecordPageRespVo permitted = baseMapper.selectRecordDetail(reqVo.getId(), simpleUser.getOrgId());
        if (permitted == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttDayResult before = baseMapper.selectById(reqVo.getId());
        requirePageVersion(reqVo.getVersion(), before);
        HrAttDayCalcInput input = hrAttDayCalcService.loadResultInput(simpleUser, before);
        requireGroupVersion(reqVo.getGroupVersionId(), input);
        // 2. 内存替换管理员调整事实后计算，节点和日汇总均来自同一份输出。
        List<String> timePrefixes = timePrefixes(reqVo);
        TimeAdjustment adjustment = prepareTimeAdjustment(reqVo, before, input, timePrefixes, simpleUser);
        HrAttRecordAdjustDetailRespVo response = summary(adjustment.getOutput().getDayResult());
        response.setNodes(adjustNodes(adjustment.getOutput().getDayResult(), adjustment.getOutput().getNodes(),
                adjustment.getFacts().keySet()));
        log.debug("考勤调整试算完成，resultId={}，adjustedSlots={}", reqVo.getId(), timePrefixes.size());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 在员工业务日锁内调整固定槽，事务完成后由入口释放锁。
     *
     * <p>至少调整一个实际时间，先落管理员调整事实，再由统一日计算生成节点结果、固定槽和日汇总。</p>
     *
     * @param reqVo      调整内容
     * @param simpleUser 当前操作人
     * @return 保存后的日结果ID与CAS版本
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttRecordAdjustRespVo> doAdjust(HrAttRecordAdjustReqVo reqVo, SimpleUserInfo simpleUser) {
        log.info("考勤结果调整开始，resultId={}，operatorId={}", reqVo.getId(), simpleUser.getUserId());
        // 1. 校验组织归属与页面版本，过期页面不能基于新结果重算。
        HrAttRecordPageRespVo permitted = baseMapper.selectRecordDetail(reqVo.getId(), simpleUser.getOrgId());
        if (permitted == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttDayResult before = baseMapper.selectById(reqVo.getId());
        requirePageVersion(reqVo.getVersion(), before);
        List<String> timePrefixes = timePrefixes(reqVo);
        return adjustTimes(reqVo, simpleUser, before, timePrefixes);
    }

    /**
     * 调整节点实际时间：原事实失效保留，新增管理员调整事实后重算节点、固定槽与日汇总。
     */
    private BaseResult<HrAttRecordAdjustRespVo> adjustTimes(HrAttRecordAdjustReqVo reqVo, SimpleUserInfo simpleUser,
                                                            HrAttDayResult before, List<String> timePrefixes) {
        // 1. 装配当前班次、申请和节点，并校验调整时间能命中目标节点。
        HrAttDayCalcInput input = hrAttDayCalcService.loadResultInput(simpleUser, before);
        requireGroupVersion(reqVo.getGroupVersionId(), input);
        TimeAdjustment adjustment = prepareTimeAdjustment(reqVo, before, input, timePrefixes, simpleUser);
        // 2. 原事实失效保留，管理员调整事实落库；任一步失败整体回滚。
        Date now = new Date();
        invalidateReplacedFacts(adjustment.getReplacedIds(), simpleUser.getUserId(), now);
        adjustment.getFacts().values().forEach(hrAttPunchEventMapper::insert);
        // 3. 持锁重算节点、固定槽和日汇总，确认变化由重算入口按管理员调整统一登记。
        hrAttDayCalcService.recalculateLocked(input.getUser(), before.getAttendanceDate(), input.getContext(),
                HrAttRecalcContext.of(HrAttRecalcReasonEnum.MANUAL_ADJUST, before.getAttendanceDate(), IdWorker.getId(), null));
        // 4. 审计直接保存正式计算结果，不再叠加人工结果或写入结果锁定标记。
        HrAttDayResult after = baseMapper.selectById(reqVo.getId());
        if (after == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        HrAttAdjustRecord audit = buildAdjustRecord(before, after, reqVo.getReason(), simpleUser);
        hrAttAdjustRecordMapper.insert(audit);
        evictAfterCommit(before, simpleUser);
        log.info("考勤节点时间调整完成，resultId={}，timeSlotCount={}", reqVo.getId(), timePrefixes.size());
        return adjustResponse(after);
    }

    /**
     * 按调整时间装配管理员调整事实并完成内存试算。
     *
     * <p>目标节点为固定槽对应的原班次端点节点；目标节点当前证据和指向该节点的历史管理员调整
     * 一并失效，缺卡节点没有旧事实。管理员调整事实使用普通上下班方向并绑定目标节点，
     * 以沿用班次判定、弹性下班联动等既有匹配规则。试算后核对目标节点实际时间，
     * 未命中说明调整时间不在该节点打卡窗口内。</p>
     *
     * @param request      携带 on1Time～off3Time 的请求
     * @param before       调整前的日结果
     * @param input        已装载的日计算输入，事实与重算来源会被改写为试算状态
     * @param timePrefixes 需要调整时间的固定槽前缀
     * @param operator     当前操作人
     * @return 待落库的管理员调整事实、需失效的旧事实和试算输出
     */
    private TimeAdjustment prepareTimeAdjustment(Object request, HrAttDayResult before, HrAttDayCalcInput input,
                                                 List<String> timePrefixes, SimpleUserInfo operator) {
        Date day = before.getAttendanceDate();
        Map<String, HrAttDayNode> targets = new LinkedHashMap<>();
        for (String prefix : timePrefixes) {
            HrAttDayNode node = resolveSlotNode(input.getExistingNodes(), before, prefix);
            if (node == null || !HrAttPunchFactMatcher.requiresPunch(node)) {
                throw new ServiceException(HrErrorCode.HR_ATT_RECORD_ADJUST_NODE_INVALID);
            }
            targets.put(prefix, node);
        }
        // 1. 目标节点当前证据和指向这些节点的历史管理员调整均需失效。
        Set<Long> replaced = new LinkedHashSet<>();
        List<Long> nodeIds = new ArrayList<>();
        for (HrAttDayNode node : targets.values()) {
            nodeIds.add(node.getId());
            if (node.getEvidenceId() != null && (Integer.valueOf(2).equals(node.getEvidenceType())
                    || Integer.valueOf(3).equals(node.getEvidenceType()))) {
                replaced.add(node.getEvidenceId());
            }
        }
        hrAttPunchEventMapper.selectList(new LambdaQueryWrapper<HrAttPunchEvent>()
                        .eq(HrAttPunchEvent::getOrgId, before.getOrgId())
                        .eq(HrAttPunchEvent::getUserId, before.getUserId())
                        .eq(HrAttPunchEvent::getAttendanceDate, HrAttBusinessDate.of(day))
                        .eq(HrAttPunchEvent::getValidStatus, 1)
                        .eq(HrAttPunchEvent::getSource, HrAttSourceEnum.ADMIN.getCode())
                        .in(HrAttPunchEvent::getTargetNodeId, nodeIds))
                .forEach(fact -> replaced.add(fact.getId()));
        // 2. 组装绑定目标节点的管理员调整事实。
        Date now = new Date();
        Map<String, HrAttPunchEvent> facts = new LinkedHashMap<>();
        targets.forEach((prefix, node) -> facts.put(prefix, buildAdjustFact(before, input.getContext(), node,
                BeanUtil.getProperty(request, prefix + "Time"), operator, now)));
        // 3. 内存中用管理员调整事实替换旧事实后试算，再核对是否命中目标节点。
        List<HrAttPunchEvent> simulated = new ArrayList<>(input.getFacts().stream()
                .filter(fact -> !replaced.contains(fact.getId())).toList());
        simulated.addAll(facts.values());
        input.setFacts(simulated);
        input.setRecalcContext(HrAttRecalcContext.of(HrAttRecalcReasonEnum.MANUAL_ADJUST, day));
        HrAttDayCalcOutput output = HrAttDayCalculator.calculate(input, now);
        if (output.getDayResult() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        facts.forEach((prefix, fact) -> requireNodeHit(output, targets.get(prefix), fact.getEventTime()));
        return new TimeAdjustment(facts, new ArrayList<>(replaced), output);
    }

    /**
     * 校验试算结果中目标节点采用了本次调整时间，否则按节点窗口提示。
     */
    private void requireNodeHit(HrAttDayCalcOutput output, HrAttDayNode target, Date actualTime) {
        HrAttDayNode hit = output.getNodes().stream()
                .filter(node -> Objects.equals(node.getId(), target.getId())).findFirst().orElse(null);
        if (hit != null && Objects.equals(hit.getActualTime(), actualTime)) {
            return;
        }
        Date windowStart = hit == null ? target.getWindowStart() : hit.getWindowStart();
        Date windowEnd = hit == null ? target.getWindowEnd() : hit.getWindowEnd();
        throw new ServiceException(HrErrorCode.HR_ATT_RECORD_ADJUST_TIME_OUT_OF_WINDOW,
                DateUtil.formatDateTime(windowStart), DateUtil.formatDateTime(windowEnd));
    }

    /**
     * 组装管理员调整事实；不携带设备和现场信息，来源为管理员。
     */
    private HrAttPunchEvent buildAdjustFact(HrAttDayResult result, HrAttPunchDayContext context, HrAttDayNode node,
                                            Date actualTime, SimpleUserInfo operator, Date now) {
        HrAttPunchEvent event = new HrAttPunchEvent();
        event.setId(IdWorker.getId());
        event.setUserId(result.getUserId());
        event.setEmployeeId(result.getEmployeeId());
        event.setEmployeeNo(result.getEmployeeNo());
        event.setEmployeeName(result.getEmployeeName());
        event.setDeptId(result.getDeptId());
        event.setDeptName(result.getDeptName());
        event.setOrgId(result.getOrgId());
        event.setTenantId(result.getTenantId());
        event.setGroupId(context == null || context.getGroup() == null ? null : context.getGroup().getId());
        event.setAttendanceDate(node.getAttendanceDate());
        event.setEventType(node.getNodeDirection());
        event.setEventTime(actualTime);
        event.setTargetScheduledTime(node.getScheduledTime());
        event.setTargetNodeScene(node.getNodeScene());
        event.setTargetNodeId(node.getId());
        event.setTargetNodeDirection(node.getNodeDirection());
        event.setUpdatedFlag(0);
        event.setFieldFlag(0);
        event.setValidStatus(1);
        event.setCountResultFlag(1);
        event.setSource(HrAttSourceEnum.ADMIN.getCode());
        event.setCreateBy(operator.getUserId());
        event.setCreateTime(now);
        event.setUpdateBy(operator.getUserId());
        event.setUpdateTime(now);
        return event;
    }

    /**
     * 员工业务日锁内把被管理员调整替换的事实置为失效，保留原始记录。
     */
    private void invalidateReplacedFacts(List<Long> replacedIds, Long operatorId, Date now) {
        if (replacedIds.isEmpty()) {
            return;
        }
        hrAttPunchEventMapper.update(null, new LambdaUpdateWrapper<HrAttPunchEvent>()
                .in(HrAttPunchEvent::getId, replacedIds)
                .eq(HrAttPunchEvent::getValidStatus, 1)
                .set(HrAttPunchEvent::getValidStatus, 2)
                .set(HrAttPunchEvent::getInvalidReasonType, ADJUST_REPLACED_INVALID_REASON)
                .set(HrAttPunchEvent::getUpdateBy, operatorId)
                .set(HrAttPunchEvent::getUpdateTime, now));
    }

    /**
     * 收集携带调整时间的固定槽前缀；试算与保存均至少需要一个时间。
     *
     * @param request 携带 on1Time～off3Time 的请求
     * @return 调整了时间的固定槽前缀
     */
    private List<String> timePrefixes(Object request) {
        List<String> prefixes = new ArrayList<>();
        for (String prefix : HrAttDaySlotProjector.SLOT_PREFIXES) {
            if (BeanUtil.getProperty(request, prefix + "Time") == null) {
                continue;
            }
            prefixes.add(prefix);
        }
        if (prefixes.isEmpty()) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return prefixes;
    }

    /**
     * 找出固定槽对应的原班次端点节点：有效、正常班次、同段同方向且保留原班次端点。
     *
     * <p>优先返回仍需打卡的节点，已被申请覆盖的免卡节点仅用于展示；段不存在时返回空。</p>
     *
     * @param nodes  该员工业务日原生节点
     * @param result 已保存或试算的日结果
     * @param prefix 固定槽前缀
     * @return 对应节点，没有时为空
     */
    private static HrAttDayNode resolveSlotNode(List<HrAttDayNode> nodes, HrAttDayResult result, String prefix) {
        if (nodes == null || BeanUtil.getProperty(result, prefix + "ScheduledTime") == null) {
            return null;
        }
        int segmentNo = Integer.parseInt(prefix.substring(prefix.length() - 1));
        int direction = prefix.startsWith("on") ? 1 : 2;
        HrAttDayNode exempt = null;
        for (HrAttDayNode node : nodes) {
            if (!HrAttDayNodeComposer.isValid(node) || !Integer.valueOf(1).equals(node.getNodeScene())
                    || !Objects.equals(node.getSegmentNo(), segmentNo)
                    || !Objects.equals(node.getNodeDirection(), direction)
                    || node.getShiftScheduledTime() == null) {
                continue;
            }
            if (HrAttPunchFactMatcher.requiresPunch(node)) {
                return node;
            }
            exempt = node;
        }
        return exempt;
    }

    /**
     * 把日结果转换为调整详情摘要。
     */
    private HrAttRecordAdjustDetailRespVo summary(HrAttDayResult result) {
        HrAttRecordAdjustDetailRespVo response = new HrAttRecordAdjustDetailRespVo();
        response.setResultId(result.getId());
        response.setEmployeeId(result.getEmployeeId());
        response.setEmployeeName(result.getEmployeeName());
        response.setDeptName(result.getDeptName());
        response.setAttendanceDate(result.getAttendanceDate());
        response.setVersion(result.getVersion());
        response.setGroupVersionId(result.getGroupVersionId());
        response.setDayStatus(result.getDayStatus());
        response.setDayExceptionType(result.getDayExceptionType());
        response.setLateCount(result.getLateCount());
        response.setSevereLateCount(result.getSevereLateCount());
        response.setAbsentLateCount(result.getAbsentLateCount());
        response.setEarlyLeaveCount(result.getEarlyLeaveCount());
        response.setMissingCount(result.getMissingCount());
        response.setPunchFlag(result.getPunchFlag());
        response.setActualAttendanceFlag(result.getActualAttendanceFlag());
        response.setAttendanceMinutes(result.getAttendanceMinutes());
        return response;
    }

    /**
     * 按日结果固定槽组装调整节点，只返回实际存在的段。
     *
     * @param result       已保存或试算的日结果
     * @param nodes        对应的原生或试算节点
     * @param timePrefixes 本次调整了时间的槽，试算结果中标记为管理员调整
     * @return 固定槽节点，按段号和方向排列
     */
    private List<HrAttRecordAdjustNodeRespVo> adjustNodes(HrAttDayResult result, List<HrAttDayNode> nodes,
                                                          Set<String> timePrefixes) {
        // 调整展示从有效管理员事实识别，不能为展示标记重新锁定日结果；整批读取避免逐节点查库。
        List<Long> evidenceIds = nodes.stream().filter(HrAttDayNodeComposer::isValid)
                .filter(node -> node.getActualTime() != null).map(HrAttDayNode::getEvidenceId)
                .filter(Objects::nonNull).distinct().toList();
        Set<Long> adminFactIds = evidenceIds.isEmpty() ? Set.of() : hrAttPunchEventMapper.selectList(
                        new LambdaQueryWrapper<HrAttPunchEvent>()
                                .eq(HrAttPunchEvent::getOrgId, result.getOrgId())
                                .eq(HrAttPunchEvent::getUserId, result.getUserId())
                                .eq(HrAttPunchEvent::getValidStatus, 1)
                                .eq(HrAttPunchEvent::getSource, HrAttSourceEnum.ADMIN.getCode())
                                .in(HrAttPunchEvent::getId, evidenceIds).select(HrAttPunchEvent::getId))
                .stream().map(HrAttPunchEvent::getId).collect(Collectors.toSet());
        List<HrAttRecordAdjustNodeRespVo> response = new ArrayList<>();
        for (String prefix : HrAttDaySlotProjector.SLOT_PREFIXES) {
            Date scheduledTime = BeanUtil.getProperty(result, prefix + "ScheduledTime");
            if (scheduledTime == null) {
                continue;
            }
            Date actualTime = BeanUtil.getProperty(result, prefix + "ActualTime");
            Integer slotResult = BeanUtil.getProperty(result, prefix + "Result");
            Integer adminAdjusted = BeanUtil.getProperty(result, prefix + "AdminAdjusted");
            HrAttDayNode node = resolveSlotNode(nodes, result, prefix);
            boolean adjustable = node != null && HrAttPunchFactMatcher.requiresPunch(node);
            HrAttRecordAdjustNodeRespVo item = new HrAttRecordAdjustNodeRespVo();
            item.setSegmentNo(Integer.parseInt(prefix.substring(prefix.length() - 1)));
            item.setNodeDirection(prefix.startsWith("on") ? 1 : 2);
            item.setScheduledTime(scheduledTime);
            item.setActualTime(actualTime);
            item.setResult(slotResult);
            // 未打卡节点的证据ID为空，Set.of()等不可变集合不允许contains(null)。
            item.setAdminAdjusted(timePrefixes.contains(prefix)
                    || node != null && node.getEvidenceId() != null && adminFactIds.contains(node.getEvidenceId())
                    ? Integer.valueOf(1) : adminAdjusted);
            item.setAdjustable(adjustable ? 1 : 0);
            if (node != null) {
                item.setNodeId(node.getId());
                item.setWindowStart(node.getWindowStart());
                item.setWindowEnd(node.getWindowEnd());
                item.setExemptFlag(node.getExemptFlag());
                if (adjustable) {
                    item.setNodeResult(node.getNodeResult());
                }
                // 分钟只取与槽实际时间一致的节点，避免展示旧时间对应的异常分钟。
                if (Objects.equals(node.getActualTime(), actualTime)) {
                    item.setLateMinutes(node.getLateMinutes());
                    item.setEarlyMinutes(node.getEarlyMinutes());
                }
            }
            item.setResultText(slotResultText(slotResult, Integer.valueOf(8).equals(slotResult)
                    ? item.getEarlyMinutes() : item.getLateMinutes()));
            response.add(item);
        }
        return response;
    }

    /**
     * 按固定槽结果编码格式化展示文本，迟到、早退等异常附带分钟。
     *
     * @param code    固定槽结果1至9
     * @param minutes 节点迟到或早退分钟，可为空
     * @return 结果展示文本
     */
    public String slotResultText(Integer code, Integer minutes) {
        if (code == null) {
            return null;
        }
        String label = i18nConverter.convertConstant("hr.att.record.slot.result." + code,
                UserLocaleContextHolder.getLocale());
        if (label == null || minutes == null || minutes <= 0) {
            return label;
        }
        String pattern = i18nConverter.convertConstant("hr.att.record.slot.result.minutes",
                UserLocaleContextHolder.getLocale());
        return String.format(Locale.ROOT, pattern, label, minutes);
    }

    /**
     * 校验页面版本与当前日结果一致。
     */
    private void requirePageVersion(Integer pageVersion, HrAttDayResult current) {
        if (current == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        if (!Objects.equals(pageVersion, current.getVersion())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
    }

    /**
     * 校验页面组版本与当前计算采用的组版本一致。
     */
    private void requireGroupVersion(Long groupVersionId, HrAttDayCalcInput input) {
        if (!JHLongUtil.isNotNullOrZero(groupVersionId)
                || !Objects.equals(groupVersionId, input.getContext().getGroupVersionId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
    }

    private void evictAfterCommit(HrAttDayResult before, SimpleUserInfo simpleUser) {
        HrAttDayCalcService.evictAfterCommit(simpleUser.getTenantId(), simpleUser.getOrgId(),
                List.of(before.getUserId()), before.getAttendanceDate());
    }

    private BaseResult<HrAttRecordAdjustRespVo> adjustResponse(HrAttDayResult after) {
        HrAttRecordAdjustRespVo response = new HrAttRecordAdjustRespVo();
        response.setResultId(after.getId());
        response.setVersion(after.getVersion());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 一次时间调整的准备结果。
     */
    private static final class TimeAdjustment {

        /**
         * 固定槽前缀到待落库管理员调整事实。
         */
        private final Map<String, HrAttPunchEvent> facts;

        /**
         * 需要失效的旧事实ID。
         */
        private final List<Long> replacedIds;

        /**
         * 内存试算输出。
         */
        private final HrAttDayCalcOutput output;

        private TimeAdjustment(Map<String, HrAttPunchEvent> facts, List<Long> replacedIds, HrAttDayCalcOutput output) {
            this.facts = facts;
            this.replacedIds = replacedIds;
            this.output = output;
        }

        private Map<String, HrAttPunchEvent> getFacts() {
            return facts;
        }

        private List<Long> getReplacedIds() {
            return replacedIds;
        }

        private HrAttDayCalcOutput getOutput() {
            return output;
        }
    }

    private HrAttAdjustRecord buildAdjustRecord(HrAttDayResult before, HrAttDayResult after, String reason,
                                                SimpleUserInfo operator) {
        HrAttAdjustRecord record = new HrAttAdjustRecord();
        record.setAdjustCode("ATTADJ" + DateUtil.format(new Date(), "yyyyMMddHHmmss"));
        record.setEmployeeId(before.getEmployeeId());
        record.setEmployeeNo(before.getEmployeeNo());
        record.setEmployeeName(before.getEmployeeName());
        record.setDeptId(before.getDeptId());
        record.setDeptName(before.getDeptName());
        record.setAttendanceDate(before.getAttendanceDate());
        record.setTargetType(HrAttAdjustTargetTypeEnum.DAY_RESULT.getCode());
        record.setTargetId(before.getId());
        record.setAdjustType(HrAttAdjustTypeEnum.UPDATE.getCode());
        record.setBeforeJson(JSON.toJSONString(before));
        record.setAfterJson(JSON.toJSONString(after));
        record.setReason(reason);
        record.setOperatorId(operator.getUserId());
        record.setOperatorName(operator.getRealName());
        record.setOrgId(operator.getOrgId());
        record.setTenantId(operator.getTenantId());
        return record;
    }
}
