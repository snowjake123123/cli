package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.column.SimpleColumnWidthStyleStrategy;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttRecordExportMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.service.HrEmployeePermissionService;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.req.HrEmployeeFilePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttRecordExportReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttRecordPageRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 员工权限内的考勤记录多Sheet导出，仅读取已保存结果，不调用重算。
 *
 * @author lwk
 * @since 2026-10-18
 */
@Slf4j
@Service
public class HrAttRecordExportService {
    @Resource
    private HrAttImportedDisplayService importedDisplayService;
    private static final int BATCH_SIZE = 300;
    private static final int MAX_ROWS = 1_048_575;
    @Resource
    private HrAttRecordExportMapper mapper;
    @Resource
    private HrEmployeePermissionService permissionService;
    @Resource
    private HrAttAdminService hrAttAdminService;
    @Resource
    private HrAttGroupSnapshotCache snapshotCache;
    @Resource
    private HrAttRecordExportDisplay display;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 先完整生成临时文件并复核权限，再写HTTP响应；异常不交付半个文件。
     *
     * @param request 导出内容及范围
     * @param response 下载响应
     * @throws IOException 文件生成或传输失败
     */
    public void export(HrAttRecordExportReqVo request, HttpServletResponse response) throws IOException {
        // 1. 不信任客户端权限和分页参数，使用登录组织及员工档案权限。
        HrAttRecordExportReqVo query = prepare(request);
        log.info("考勤记录导出开始，orgId={}, selectedCount={}, contents={}", query.getOrgId(),
                query.getIds() == null ? 0 : query.getIds().size(), query.getContents());
        Path file = Files.createTempFile("attendance-record-", ".xlsx");
        try {
            // 2. 独立只读快照事务内生成，HTTP传输不持有数据库事务。
            Set<Long> employees = SpringUtil.getBean(HrAttRecordExportService.class).generate(query, file);
            SpringUtil.getBean(HrAttRecordExportService.class).checkDownload(query, employees);
            String stamp = HrAttBusinessDate.localDateTime(new Date()).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String name = text("filename") + "-" + dateName(query.getStartDate()) + "-" + dateName(query.getEndDate()) + "-" + stamp;
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''"
                    + URLEncoder.encode(name + ".xlsx", StandardCharsets.UTF_8).replace("+", "%20"));
            Files.copy(file, response.getOutputStream());
            log.info("考勤记录导出完成，orgId={}, employees={}", query.getOrgId(), employees.size());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * 一个数据库快照内完成动态列预检及所有数据页，内存只保留当前批和人员ID集合。
     *
     * @param query 已校验且覆盖权限的请求
     * @param file 本次私有临时文件
     * @return 已输出员工ID，仅供下载前权限复核
     * @throws IOException 写入文件失败
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, propagation = Propagation.REQUIRES_NEW)
    public Set<Long> generate(HrAttRecordExportReqVo query, Path file) throws IOException {
        log.debug("生成考勤导出快照，orgId={}", query.getOrgId());
        // 1. 只有选中每日统计时才读取全部节点预估列数。
        int groups = query.getContents().contains(1) ? maxGroups(query) : 0;
        if (12L + 4L * groups > 16_384) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_EXPORT_OVERFLOW);
        }
        Set<Long> employees = new HashSet<>();
        // 2. EasyExcel流式追加批次，所有异常均在HTTP下载开始前抛出。
        try (OutputStream output = Files.newOutputStream(file)) {
            WriteCellStyle head = new WriteCellStyle();
            head.setFillForegroundColor(IndexedColors.LIGHT_TURQUOISE.getIndex());
            ExcelWriter writer = EasyExcel.write(output).autoCloseStream(false)
                    .registerWriteHandler(new HorizontalCellStyleStrategy(head, new WriteCellStyle())).build();
            try {
                int index = 0;
                for (int content : query.getContents()) {
                    WriteSheet sheet = EasyExcel.writerSheet(index++, text("sheet." + content))
                            .head(display.head(content, groups)).registerWriteHandler(new SimpleColumnWidthStyleStrategy(22)).build();
                    writer.write(List.of(), sheet);
                    if (content == 1) {
                        writeDays(writer, sheet, query, groups, employees);
                    } else {
                        writeApplications(writer, sheet, query, content - 1, employees);
                    }
                }
            } finally {
                writer.finish();
            }
        }
        log.debug("考勤导出快照生成完成，orgId={}, employees={}", query.getOrgId(), employees.size());
        return employees;
    }

    /**
     * 生成事务结束后，以最新权限逐批核对已输出人员，权限收缩则拒绝交付旧文件。
     *
     * @param original 原请求
     * @param employees 文件内员工集合
     */
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED)
    public void checkDownload(HrAttRecordExportReqVo original, Set<Long> employees) {
        log.debug("开始复核考勤导出下载权限，employees={}", employees.size());
        HrAttRecordExportReqVo latest = prepare(original);
        if (Boolean.TRUE.equals(latest.getHasAllPermission())) {
            return;
        }
        if (employees.contains(null) || employees.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id))) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_EXPORT_SCOPE_CHANGED);
        }
        List<Long> ids = new ArrayList<>(employees);
        // 每批复核是导出流处理，不逐员工查询数据库。
        for (int offset = 0; offset < ids.size(); offset += BATCH_SIZE) {
            List<Long> batch = ids.subList(offset, Math.min(ids.size(), offset + BATCH_SIZE));
            if (mapper.countVisibleEmployees(latest, batch) != batch.size()) {
                throw new ServiceException(HrErrorCode.HR_ATT_RECORD_EXPORT_SCOPE_CHANGED);
            }
        }
        log.debug("考勤导出下载权限复核完成，orgId={}, employees={}", latest.getOrgId(), employees.size());
    }

    private HrAttRecordExportReqVo prepare(HrAttRecordExportReqVo request) {
        if (request == null
                || request.getStartDate() == null || request.getEndDate() == null
                || HrAttBusinessDate.of(request.getStartDate()).isAfter(HrAttBusinessDate.of(request.getEndDate()))
                || request.getContents() == null || request.getContents().isEmpty()
                || request.getContents().stream().anyMatch(type -> type == null || type < 1 || type > 5)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (request.getIds() != null && request.getIds().stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id) || id < 0)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (HrAttBusinessDate.of(request.getStartDate()).getYear() < 1000
                || HrAttBusinessDate.of(request.getEndDate()).getYear() > 9998
                || request.getDayStatuses() != null
                    && request.getDayStatuses().stream()
                        .anyMatch(status -> status == null || status != -99 && (status < 1 || status > 6))
                || request.getSources() != null
                    && request.getSources().stream().anyMatch(source -> source == null || source < 1 || source > 3)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        for (List<Long> ids : Arrays.asList(request.getEmployeeIds(), request.getDeptIds())) {
            if (ids != null && ids.stream().anyMatch(id -> id == null || id != -99 && id <= 0)) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
        }
        HrAttRecordExportReqVo query = BeanUtil.copyProperties(request, HrAttRecordExportReqVo.class);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        query.setOrgId(simpleUser.getOrgId());
        query.setUserId(simpleUser.getUserId());
        query.setStartDate(HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(request.getStartDate())));
        query.setEndDate(HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(request.getEndDate())));
        query.setContents(request.getContents().stream().distinct().sorted().toList());
        query.setIds(request.getIds() == null ? null : request.getIds().stream().distinct().toList());
        applyEmployeePermission(query);
        return query;
    }

    /**
     * 与记录列表保持相同范围，下载前再次调用时实时复核管理员名单和员工权限。
     *
     * @param query 已绑定当前组织和用户的查询条件
     */
    private void applyEmployeePermission(HrAttRecordExportReqVo query) {
        query.setHasAllPermission(false);
        query.setPermissionDeptIds(null);
        query.setPermissionEmployeeIds(null);
        if (hrAttAdminService.isCurrentUserAdmin()) {
            query.setHasAllPermission(true);
            return;
        }
        HrEmployeeFilePageReqVo permission = new HrEmployeeFilePageReqVo();
        permissionService.applyPermission(permission, SecurityUtil.getUser());
        query.setHasAllPermission(permission.getHasAllPermission());
        query.setPermissionDeptIds(permission.getPermissionDeptIds());
        query.setPermissionEmployeeIds(permission.getPermissionEmployeeIds());
    }

    private int maxGroups(HrAttRecordExportReqVo query) {
        if (mapper.countDays(query) > MAX_ROWS) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_EXPORT_OVERFLOW);
        }
        int max = 1;
        HrAttDayResult after = null;
        while (true) {
            List<HrAttDayResult> batch = mapper.selectDays(query, after, BATCH_SIZE);
            if (batch.isEmpty()) {
                return max;
            }
            Map<String, List<HrAttDayNode>> nodes = nodes(query.getOrgId(), batch);
            for (HrAttDayResult row : batch) {
                max = Math.max(max, display.groups(nodes.getOrDefault(display.dayKey(row), List.of())).size());
            }
            after = batch.get(batch.size() - 1);
        }
    }

    private void writeDays(ExcelWriter writer, WriteSheet sheet, HrAttRecordExportReqVo query,
                           int groups, Set<Long> employees) {
        HrAttDayResult after = null;
        long count = 0;
        while (true) {
            List<HrAttDayResult> batch = mapper.selectDays(query, after, BATCH_SIZE);
            if (batch.isEmpty()) {
                return;
            }
            Map<String, List<HrAttDayNode>> nodes = nodes(query.getOrgId(), batch);
            Map<Long, HrAttPunchDayContext> contexts = contexts(query.getOrgId(), batch, nodes);
            List<HrAttRecordPageRespVo> ranges = ranges(batch, contexts);
            Map<Long, List<Map<String, Object>>> durations = mapper.selectDayDurations(query.getOrgId(), ranges).stream()
                    .collect(Collectors.groupingBy(value -> ((Number) value.get("resultId")).longValue()));
            Map<Long, JSONObject> statistics = importedDisplayService.dailyStatistics(query.getOrgId(), batch.stream()
                    .filter(row -> Integer.valueOf(2).equals(row.getSource())).map(HrAttDayResult::getId).toList());
            List<List<Object>> output = new ArrayList<>();
            for (HrAttDayResult row : batch) {
                output.add(display.day(row, nodes.getOrDefault(display.dayKey(row), List.of()),
                        contexts.get(row.getId()), durations.getOrDefault(row.getId(), List.of()), groups,
                        statistics.get(row.getId())));
                employees.add(row.getEmployeeId());
            }
            count += output.size();
            checkRows(count);
            writer.write(output, sheet);
            after = batch.get(batch.size() - 1);
        }
    }

    private void writeApplications(ExcelWriter writer, WriteSheet sheet, HrAttRecordExportReqVo query,
                                   int type, Set<Long> employees) {
        Map<String, Object> after = null;
        long count = 0;
        while (true) {
            List<Map<String, Object>> batch = mapper.selectApplications(query, type, after, BATCH_SIZE);
            if (batch.isEmpty()) {
                return;
            }
            List<Long> ids = batch.stream().map(value -> ((Number) value.get("applyId")).longValue()).toList();
            List<Map<String, Object>> details = type == 4 ? List.of() : mapper.selectDetails(query.getOrgId(), ids, type);
            Set<Long> matched = matchApplications(query, batch, details);
            Map<Long, List<Map<String, Object>>> indexed = details.stream()
                    .collect(Collectors.groupingBy(value -> ((Number) value.get("applyId")).longValue()));
            // 冻结匹配完成后只改展示副本；保留原始游标，不使用展示时间推进分页。
            Map<String, Object> next = new HashMap<>(batch.get(batch.size() - 1));
            importedDisplayService.restoreTimes(query.getOrgId(), batch.stream()
                            .filter(row -> row.get("source") instanceof Number source && source.intValue() == 2).toList(),
                    row -> ((Number) row.get("applyId")).longValue(),
                    (row, time) -> row.put("startTime", time), (row, time) -> row.put("endTime", time));
            List<List<Object>> output = new ArrayList<>();
            for (Map<String, Object> row : batch) {
                Long id = ((Number) row.get("applyId")).longValue();
                if (matched.contains(id)) {
                    output.add(display.application(row, indexed.getOrDefault(id, List.of())));
                    employees.add(row.get("employeeId") == null ? null : ((Number) row.get("employeeId")).longValue());
                }
            }
            count += output.size();
            checkRows(count);
            writer.write(output, sheet);
            // 即便本批候选均不匹配冻结边界，也必须前进游标，不重复扫描。
            after = next;
        }
    }

    /**
     * 宽SQL只取候选，再按冻结班次精确验证；持久请假覆盖优先于自然起止。
     */
    private Set<Long> matchApplications(HrAttRecordExportReqVo query, List<Map<String, Object>> applications,
                                       List<Map<String, Object>> details) {
        Map<Long, Set<String>> covers = new HashMap<>();
        for (Map<String, Object> detail : details) {
            if ("cover".equals(detail.get("kind"))) {
                covers.computeIfAbsent(((Number) detail.get("applyId")).longValue(), ignored -> new HashSet<>())
                        .add(Objects.toString(detail.get("bizDate"), ""));
            }
        }
        Set<Long> matched = new HashSet<>();
        HrAttDayResult after = null;
        while (matched.size() < applications.size()) {
            List<HrAttDayResult> days = mapper.selectApplicationDays(query, applications, after, BATCH_SIZE);
            if (days.isEmpty()) {
                break;
            }
            Map<Long, HrAttPunchDayContext> contexts = contexts(query.getOrgId(), days, nodes(query.getOrgId(), days));
            for (HrAttRecordPageRespVo day : ranges(days, contexts)) {
                for (Map<String, Object> application : applications) {
                    Long id = ((Number) application.get("applyId")).longValue();
                    if (!(application.get("employeeId") instanceof Number employee)
                            || !Objects.equals(day.getEmployeeId(), employee.longValue())) {
                        continue;
                    }
                    Set<String> own = covers.get(id);
                    Date start = (Date) application.get("startTime");
                    Date end = (Date) application.get("endTime");
                    boolean hit = own != null ? own.contains(HrAttBusinessDate.of(day.getAttendanceDate()).toString())
                            : start != null && end != null && start.before(day.getApplyRangeEnd()) && end.after(day.getAttendanceDate());
                    if (hit) {
                        matched.add(id);
                    }
                }
            }
            after = days.get(days.size() - 1);
        }
        return matched;
    }

    private Map<String, List<HrAttDayNode>> nodes(Long orgId, List<HrAttDayResult> rows) {
        return mapper.selectNodes(orgId, rows.stream().map(HrAttDayResult::getId).toList()).stream()
                .collect(Collectors.groupingBy(display::dayKey));
    }

    private Map<Long, HrAttPunchDayContext> contexts(Long orgId, List<HrAttDayResult> rows,
                                                   Map<String, List<HrAttDayNode>> nodes) {
        List<HrAttDayResult> nativeRows = rows.stream().filter(row -> Integer.valueOf(1).equals(row.getSource())).toList();
        if (nativeRows.isEmpty()) {
            return Map.of();
        }
        Map<Long, HrAttGroupVersion> versions = mapper.selectVersions(orgId, nativeRows.stream().map(HrAttDayResult::getId).toList())
                .stream().collect(Collectors.toMap(HrAttGroupVersion::getId, Function.identity()));
        Map<Long, HrAttPunchDayContext> result = snapshotCache.resolveCalculated(nativeRows, versions);
        for (HrAttDayResult row : nativeRows) {
            display.verifyRevision(row, nodes.getOrDefault(display.dayKey(row), List.of()), result.get(row.getId()));
        }
        return result;
    }

    private List<HrAttRecordPageRespVo> ranges(List<HrAttDayResult> rows, Map<Long, HrAttPunchDayContext> contexts) {
        List<HrAttRecordPageRespVo> result = new ArrayList<>();
        for (HrAttDayResult row : rows) {
            HrAttRecordPageRespVo range = BeanUtil.copyProperties(row, HrAttRecordPageRespVo.class);
            HrAttPunchDayContext context = contexts.get(row.getId());
            range.setApplyRangeEnd(HrAttDayCalcService.applyRangeEnd(row.getAttendanceDate(),
                    context == null || context.getShiftSnapshot() == null ? List.of() : context.getShiftSnapshot().getSegments()));
            result.add(range);
        }
        return result;
    }

    private void checkRows(long count) {
        if (count > MAX_ROWS) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_EXPORT_OVERFLOW);
        }
    }

    private String dateName(Date value) {
        return HrAttBusinessDate.of(value).format(DateTimeFormatter.BASIC_ISO_DATE);
    }

    private String text(String key) {
        return i18nConverter.convertConstant("hr.att.record.export." + key, UserLocaleContextHolder.getLocale());
    }
}
