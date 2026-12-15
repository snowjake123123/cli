package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.hr.dao.attendance.HrAttStatMapper;
import com.huake.erp.hr.vo.dto.attendance.HrAttStatExportPlanDto;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.enums.attendance.HrAttSlotResultEnum;
import com.huake.erp.hr.service.HrEmployeePermissionService;
import com.huake.erp.hr.vo.req.HrEmployeeFilePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttStatQueryReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatAbnormalPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatDeptOptionRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatDeptPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatEmployeeOptionRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatEmployeePageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatEmployeeResultRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatOverviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatPunchNodeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatSegmentColumnRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatSegmentRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttStatTrendRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.service.SysAccountService;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * PC 考勤统计查询与导出服务。
 *
 * @author sunxk
 * @since 2026-10-12
 */
@Service
public class HrAttStatService {

    private static final int MAX_PAGE_SIZE = 500;
    private static final int EXPORT_BATCH_SIZE = 500;
    private static final int MAX_WORKBOOK_SHEETS = 250;
    private static final long MAX_SHEET_DATA_ROWS = 1_048_574L;

    @Resource
    private HrAttStatMapper hrAttStatMapper;

    @Resource
    private HrEmployeePermissionService hrEmployeePermissionService;

    @Resource
    private HrAttAdminService hrAttAdminService;

    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private SysAccountService sysAccountService;

    /**
     * 查询顶部指标。
     */
    public BaseResult<HrAttStatOverviewRespVo> overview(HrAttStatQueryReqVo reqVo) {
        prepare(reqVo, false);
        HrAttStatOverviewRespVo overviewRespVo = hrAttStatMapper.selectOverview(reqVo);
        overviewRespVo.setNormalRate(AmountUtil.setDecimalTwoScale(overviewRespVo.getNormalRate()));
        overviewRespVo.setAverageAttendanceHours(AmountUtil.setDecimalTwoScale(overviewRespVo.getAverageAttendanceHours()));
        overviewRespVo.setTotalAttendanceHours(AmountUtil.setDecimalTwoScale(overviewRespVo.getTotalAttendanceHours()));
        return BaseResult.ofSuccess(overviewRespVo);
    }

    /**
     * 查询部门统计分页。
     */
    public BaseResult<Page<HrAttStatDeptPageRespVo>> dept(HrAttStatQueryReqVo reqVo) {
        prepare(reqVo, true);
        reqVo.setExpandAll(true);
        Page<HrAttStatDeptPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page.setTotal(hrAttStatMapper.countDeptRootPage(reqVo));
        reqVo.setOffset(((long) reqVo.getPageNum() - 1) * reqVo.getPageSize());
        List<HrAttStatDeptPageRespVo> rows = hrAttStatMapper.selectDeptTreePage(reqVo);
        Map<Long, HrAttStatDeptPageRespVo> byDeptId = new HashMap<>();
        for (HrAttStatDeptPageRespVo row : rows) {
            row.setNormalRate(AmountUtil.setDecimalTwoScale(row.getNormalRate()));
            row.setAverageAttendanceHours(AmountUtil.setDecimalTwoScale(row.getAverageAttendanceHours()));
            row.setTotalAttendanceHours(AmountUtil.setDecimalTwoScale(row.getTotalAttendanceHours()));
            byDeptId.put(row.getDeptId(), row);
        }
        List<HrAttStatDeptPageRespVo> roots = new ArrayList<>();
        // SQL 已按先序返回完整子树，组装时只在分页顶层保留根节点。
        for (HrAttStatDeptPageRespVo row : rows) {
            HrAttStatDeptPageRespVo parent = byDeptId.get(row.getParentId());
            if (parent == null) {
                roots.add(row);
            } else {
                parent.getChildrenList().add(row);
            }
        }
        page.setRecords(roots);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 查询可见员工当前部门和历史考勤部门，包含仅供层级展示的祖先。
     */
    public BaseResult<List<HrAttStatDeptOptionRespVo>> deptOptions(HrAttStatQueryReqVo reqVo) {
        prepareOptions(reqVo, false);
        return BaseResult.ofSuccess(hrAttStatMapper.selectDeptOptions(reqVo));
    }

    /**
     * 人员候选与员工档案权限及部门筛选联动。
     */
    public BaseResult<List<HrAttStatEmployeeOptionRespVo>> employeeOptions(HrAttStatQueryReqVo reqVo) {
        prepareOptions(reqVo, true);
        return BaseResult.ofSuccess(hrAttStatMapper.selectEmployeeOptions(reqVo));
    }

    /**
     * 查询人员日明细分页。
     */
    public BaseResult<HrAttStatEmployeeResultRespVo> employee(HrAttStatQueryReqVo reqVo) {
        prepare(reqVo, true);
        Page<HrAttStatEmployeePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttStatEmployeePageRespVo> respVoPage = hrAttStatMapper.selectEmployeePage(page, reqVo);
        Map<Long, String> profilePhotoMap = sysAccountService.getAvatarMapByUserIds(respVoPage.getRecords().stream().map(HrAttStatEmployeePageRespVo::getUserId).collect(Collectors.toList()));
        respVoPage.getRecords().forEach(record -> record.setProfilePhoto(profilePhotoMap.get(record.getUserId())));
        // 动态列取完整筛选结果中最长人员日的班次应打卡时间，不依赖当前页。
        int maxSegmentCount = hrAttStatMapper.selectMaxSegmentCount(reqVo);
        HrAttStatEmployeePageRespVo longestSchedule = maxSegmentCount == 0 ? null
                : hrAttStatMapper.selectLongestSegmentSchedule(reqVo, maxSegmentCount);
        attachPunchNodes(respVoPage.getRecords(), reqVo.getOrgId(), maxSegmentCount);
        HrAttStatEmployeeResultRespVo result = hrAttStatMapper.selectEmployeeSummary(reqVo);
        result.setDepartmentVisibleCount(hrAttStatMapper.countDepartmentVisibleEmployees(reqVo));
        result.setPage(respVoPage);
        List<HrAttStatSegmentColumnRespVo> segmentList = new ArrayList<>();
        for (int segmentNo = 1; segmentNo <= maxSegmentCount; segmentNo++) {
            segmentList.add(scheduleSegment(longestSchedule, segmentNo));
        }
        result.setSegmentList(segmentList);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 从人员日的固定段投影中提取班次时段，不混入实际打卡。
     */
    private HrAttStatSegmentColumnRespVo scheduleSegment(HrAttStatEmployeePageRespVo record, int segmentNo) {
        HrAttStatSegmentColumnRespVo segment = new HrAttStatSegmentColumnRespVo();
        segment.setSegmentNo(segmentNo);
        if (record == null) {
            return segment;
        }
        switch (segmentNo) {
            case 1 -> {
                segment.setOnScheduledTime(formatSegmentTime(record.getOn1ScheduledTime()));
                segment.setOffScheduledTime(formatSegmentTime(record.getOff1ScheduledTime()));
            }
            case 2 -> {
                segment.setOnScheduledTime(formatSegmentTime(record.getOn2ScheduledTime()));
                segment.setOffScheduledTime(formatSegmentTime(record.getOff2ScheduledTime()));
            }
            case 3 -> {
                segment.setOnScheduledTime(formatSegmentTime(record.getOn3ScheduledTime()));
                segment.setOffScheduledTime(formatSegmentTime(record.getOff3ScheduledTime()));
            }
            default -> throw new IllegalStateException("Unexpected attendance segment: " + segmentNo);
        }
        return segment;
    }

    /**
     * 按考勤业务时区输出班次时分，避免列定义绑定某个业务日期。
     */
    private String formatSegmentTime(Date scheduledTime) {
        return scheduledTime == null ? null : formatExportDate(scheduledTime, "HH:mm");
    }

    /**
     * 补充人员日明细的每日打卡时间与打卡结果。仅按当前页人员与业务日批量查询，范围有界。
     */
    private void attachPunchNodes(List<HrAttStatEmployeePageRespVo> records, Long orgId, int maxSegmentCount) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<String, HrAttStatEmployeePageRespVo> counts = hrAttStatMapper.selectApplicationCounts(orgId, records).stream()
                .collect(Collectors.toMap(row -> punchNodeKey(row.getUserId(), row.getAttendanceDate()), row -> row));
        for (HrAttStatEmployeePageRespVo row : records) {
            HrAttStatEmployeePageRespVo count = counts.get(punchNodeKey(row.getUserId(), row.getAttendanceDate()));
            row.setLeaveApplyCount(count == null ? 0L : count.getLeaveApplyCount());
            row.setOutApplyCount(count == null ? 0L : count.getOutApplyCount());
            row.setTravelApplyCount(count == null ? 0L : count.getTravelApplyCount());
            row.setOvertimeApplyCount(count == null ? 0L : count.getOvertimeApplyCount());
        }
        Set<Long> userIds = new LinkedHashSet<>();
        Set<Date> attendanceDates = new LinkedHashSet<>();
        for (HrAttStatEmployeePageRespVo record : records) {
            if (record.getUserId() != null && record.getAttendanceDate() != null) {
                userIds.add(record.getUserId());
                attendanceDates.add(record.getAttendanceDate());
            }
        }
        if (userIds.isEmpty() || attendanceDates.isEmpty()) {
            return;
        }
        List<HrAttStatPunchNodeRespVo> punchNodes = hrAttStatMapper.selectPunchNodes(orgId,
                new ArrayList<>(userIds), new ArrayList<>(attendanceDates));
        Map<String, List<HrAttStatPunchNodeRespVo>> groupedNodes = new HashMap<>();
        for (HrAttStatPunchNodeRespVo punchNode : punchNodes) {
            List<HrAttStatPunchNodeRespVo> dayNodes = groupedNodes.computeIfAbsent(
                    punchNodeKey(punchNode.getUserId(), punchNode.getAttendanceDate()), key -> new ArrayList<>());
            punchNode.setSeqNo(dayNodes.size() + 1);
            punchNode.setNodeName(HrAttDayNodeComposer.nodeName(punchNode.getNodeDirection()));
            dayNodes.add(punchNode);
        }
        for (HrAttStatEmployeePageRespVo record : records) {
            List<HrAttStatPunchNodeRespVo> nodes = groupedNodes.getOrDefault(
                    punchNodeKey(record.getUserId(), record.getAttendanceDate()), Collections.emptyList());
            record.setPunchNodes(nodes);
            List<HrAttStatSegmentRespVo> punchSegments = new ArrayList<>();
            List<HrAttStatSegmentColumnRespVo> segments = new ArrayList<>();
            for (int index = 0; index < maxSegmentCount; index++) {
                HrAttStatSegmentRespVo punchSegment = new HrAttStatSegmentRespVo();
                punchSegment.setSegmentNo(index + 1);
                punchSegments.add(punchSegment);
                segments.add(scheduleSegment(record, index + 1));
            }
            // 固定班次段按投影列归位；seq_no 还包含申请边界节点，不能拿来配对班次列。
            if (maxSegmentCount >= 1) {
                punchSegments.get(0).setOnNode(slotNode(record.getOn1ScheduledTime(), record.getOn1ActualTime(),
                        record.getOn1Result(), record.getOn1AdminAdjusted(), 1, 1));
                punchSegments.get(0).setOffNode(slotNode(record.getOff1ScheduledTime(), record.getOff1ActualTime(),
                        record.getOff1Result(), record.getOff1AdminAdjusted(), 2, 1));
            }
            if (maxSegmentCount >= 2) {
                punchSegments.get(1).setOnNode(slotNode(record.getOn2ScheduledTime(), record.getOn2ActualTime(),
                        record.getOn2Result(), record.getOn2AdminAdjusted(), 1, 2));
                punchSegments.get(1).setOffNode(slotNode(record.getOff2ScheduledTime(), record.getOff2ActualTime(),
                        record.getOff2Result(), record.getOff2AdminAdjusted(), 2, 2));
            }
            if (maxSegmentCount >= 3) {
                punchSegments.get(2).setOnNode(slotNode(record.getOn3ScheduledTime(), record.getOn3ActualTime(),
                        record.getOn3Result(), record.getOn3AdminAdjusted(), 1, 3));
                punchSegments.get(2).setOffNode(slotNode(record.getOff3ScheduledTime(), record.getOff3ActualTime(),
                        record.getOff3Result(), record.getOff3AdminAdjusted(), 2, 3));
            }
            record.setSegments(segments);
            record.setPunchSegments(punchSegments);
        }
    }

    /**
     * 固定段没有任何事实时返回空节点，前端可将对应单元格显示为 --。
     */
    private HrAttStatPunchNodeRespVo slotNode(Date scheduled, Date actual, Integer result,
                                              Integer adjusted, int direction, int segmentNo) {
        if (scheduled == null && actual == null && result == null) {
            return null;
        }
        HrAttStatPunchNodeRespVo node = new HrAttStatPunchNodeRespVo();
        node.setSeqNo((segmentNo - 1) * 2 + direction);
        node.setNodeDirection(direction);
        node.setNodeScene(1);
        node.setScheduledTime(scheduled);
        node.setActualTime(actual);
        node.setSlotResult(result);
        node.setAdminAdjusted(adjusted);
        return node;
    }

    private String punchNodeKey(Long userId, Date attendanceDate) {
        if (userId == null || attendanceDate == null) {
            return "";
        }
        return userId + "_" + toLocalDate(attendanceDate);
    }

    /**
     * 查询异常清单分页。
     */
    public BaseResult<Page<HrAttStatAbnormalPageRespVo>> abnormal(HrAttStatQueryReqVo reqVo) {
        prepare(reqVo, true);
        Page<HrAttStatAbnormalPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttStatAbnormalPageRespVo> respVoPage = hrAttStatMapper.selectAbnormalPage(page, reqVo);
        Map<Long, String> profilePhotoMap = sysAccountService.getAvatarMapByUserIds(respVoPage.getRecords().stream().map(HrAttStatAbnormalPageRespVo::getUserId).collect(Collectors.toList()));
        respVoPage.getRecords().forEach(record -> record.setProfilePhoto(profilePhotoMap.get(record.getUserId())));
        return BaseResult.ofSuccess(respVoPage);
    }

    /**
     * 查询平均工时趋势。
     */
    public BaseResult<List<HrAttStatTrendRespVo>> trend(HrAttStatQueryReqVo reqVo) {
        prepare(reqVo, false);
        validateTrend(reqVo);
        if (!applyTrendRange(reqVo)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        return BaseResult.ofSuccess(hrAttStatMapper.selectTrend(reqVo));
    }

    /**
     * 按统一查询条件输出部门统计和人员日明细。每个 Mapper 查询均重新执行数据范围注入，
     * 避免导出时绕过页面查询权限。
     */
    public void export(HrAttStatQueryReqVo reqVo, HttpServletResponse response) throws IOException {
        prepare(reqVo, false);
        reqVo.setExpandAll(true);
        reqVo.setPageSize(EXPORT_BATCH_SIZE);
        long deptTotal = hrAttStatMapper.countDeptPage(reqVo);
        HrAttStatExportPlanDto plan = buildExportPlan(reqVo, deptTotal);
        boolean split = countWorkbookSheets(plan) > MAX_WORKBOOK_SHEETS;
        response.setContentType(split ? "application/zip" : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + URLEncoder.encode(
                split ? "考勤统计.zip" : "考勤统计.xlsx", StandardCharsets.UTF_8).replace("+", "%20"));
        if (!split) {
            writeWorkbook(response.getOutputStream(), reqVo, plan.getDepartments(), plan);
            return;
        }
        // Excel 工作簿存在 Sheet 数量上限，超限时按实际部门明细 Sheet 数分片打包。
        try (ZipOutputStream zip = new ZipOutputStream(response.getOutputStream(), StandardCharsets.UTF_8)) {
            List<HrAttStatDeptPageRespVo> chunk = new ArrayList<>();
            int chunkSheets = 2;
            int fileNo = 1;
            for (HrAttStatDeptPageRespVo department : plan.getDepartments()) {
                if (!Boolean.TRUE.equals(department.getMetricsVisible())) {
                    chunk.add(department);
                    continue;
                }
                int requiredSheets = departmentSheetCount(plan, department);
                if (!chunk.isEmpty() && chunkSheets + requiredSheets > MAX_WORKBOOK_SHEETS) {
                    zip.putNextEntry(new ZipEntry("考勤统计-" + fileNo++ + ".xlsx"));
                    writeWorkbook(zip, reqVo, chunk, plan);
                    zip.closeEntry();
                    chunk.clear();
                    chunkSheets = 2;
                }
                chunk.add(department);
                chunkSheets += requiredSheets;
            }
            if (!chunk.isEmpty()) {
                zip.putNextEntry(new ZipEntry("考勤统计-" + fileNo + ".xlsx"));
                writeWorkbook(zip, reqVo, chunk, plan);
                zip.closeEntry();
            }
        }
    }

    /**
     * 预估当前可见部门的实际明细 Sheet 数，避免超限后才开始写响应。
     */
    private long countWorkbookSheets(HrAttStatExportPlanDto plan) {
        return 2 + plan.getDepartments().stream().filter(row -> Boolean.TRUE.equals(row.getMetricsVisible()))
                .mapToLong(row -> departmentSheetCount(plan, row)).sum();
    }

    /** 每次导出仅建立一次范围与COUNT，后续写入不重新计数或展开。 */
    private HrAttStatExportPlanDto buildExportPlan(HrAttStatQueryReqVo reqVo, long deptTotal) {
        HrAttStatExportPlanDto plan = new HrAttStatExportPlanDto();
        long pages = (deptTotal + EXPORT_BATCH_SIZE - 1) / EXPORT_BATCH_SIZE;
        for (long pageNo = 1; pageNo <= pages; pageNo++) {
            for (HrAttStatDeptPageRespVo department : loadDeptBatch(reqVo, pageNo)) {
                plan.getDepartments().add(department);
                if (!Boolean.TRUE.equals(department.getMetricsVisible())) {
                    continue;
                }
                HrAttStatQueryReqVo detail = copyQuery(reqVo);
                detail.setDeptIds(expandDeptIds(List.of(department.getDeptId()), reqVo.getOrgId()));
                plan.getQueries().put(department.getDeptId(), detail);
                plan.getRowCounts().put(department.getDeptId(), hrAttStatMapper.countEmployeeRows(detail));
                if (departmentSheetCount(plan, department) + 2 > MAX_WORKBOOK_SHEETS) {
                    throw new ServiceException(HrErrorCode.HR_ATT_STAT_EXPORT_OVERFLOW);
                }
            }
        }
        return plan;
    }

    /** 仅从本次计划计算Sheet数，不访问数据库。 */
    private int departmentSheetCount(HrAttStatExportPlanDto plan, HrAttStatDeptPageRespVo department) {
        long total = plan.getRowCounts().get(department.getDeptId());
        return 1 + (int) Math.max(0, (total - 1) / MAX_SHEET_DATA_ROWS);
    }

    /**
     * 部门导出始终由 SQL 按树序分页，避免重复行和重复工作表。
     */
    private List<HrAttStatDeptPageRespVo> loadDeptBatch(HrAttStatQueryReqVo reqVo, long pageNo) {
        reqVo.setOffset((pageNo - 1) * EXPORT_BATCH_SIZE);
        return hrAttStatMapper.selectDeptPage(reqVo);
    }

    /**
     * 输出已分片的部门集合；人员明细仍使用分页查询。
     */
    private void writeWorkbook(OutputStream outputStream, HrAttStatQueryReqVo reqVo,
                               List<HrAttStatDeptPageRespVo> departments, HrAttStatExportPlanDto plan) {
        ExcelWriter writer = newStyledWriter(outputStream);
        try {
            writeWorkbookContent(writer, reqVo, departments, plan);
        } finally {
            writer.finish();
        }
    }

    /**
     * 统一中文表头、边框与自适应列宽。
     */
    private ExcelWriter newStyledWriter(OutputStream outputStream) {
        WriteCellStyle head = new WriteCellStyle();
        head.setFillForegroundColor(IndexedColors.LIGHT_TURQUOISE.getIndex());
        WriteFont headFont = new WriteFont();
        headFont.setBold(true);
        head.setWriteFont(headFont);
        WriteCellStyle content = new WriteCellStyle();
        content.setHorizontalAlignment(HorizontalAlignment.LEFT);
        content.setBorderBottom(BorderStyle.THIN);
        return EasyExcel.write(outputStream)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .registerWriteHandler(new HorizontalCellStyleStrategy(head, content))
                .autoCloseStream(Boolean.FALSE).build();
    }

    /**
     * 输出工作簿固定部门页、逐部门分页明细与统计口径说明。
     */
    private void writeWorkbookContent(ExcelWriter writer, HrAttStatQueryReqVo reqVo,
                                      List<HrAttStatDeptPageRespVo> departments, HrAttStatExportPlanDto plan) {
        WriteSheet deptSheet = EasyExcel.writerSheet(0, "部门统计数据").head(HrAttStatDeptPageRespVo.class)
                .relativeHeadRowIndex(1).registerWriteHandler(new HrAttStatSheetStyleHandler("考勤统计 · 部门统计数据", 15, 4, 8, 10)).build();
        writer.write(departments, deptSheet);
        int sheetNo = 1;
        for (HrAttStatDeptPageRespVo department : departments) {
            if (!Boolean.TRUE.equals(department.getMetricsVisible())) {
                continue;
            }
            HrAttStatQueryReqVo detailReq = plan.getQueries().get(department.getDeptId());
            int maxSegmentCount = hrAttStatMapper.selectMaxSegmentCount(detailReq);
            long total = plan.getRowCounts().get(department.getDeptId());
            long pages = (total + EXPORT_BATCH_SIZE - 1) / EXPORT_BATCH_SIZE;
            long rowsOnSheet = 0;
            int partNo = 1;
            WriteSheet sheet = createEmployeeSheet(sheetNo++, department, partNo++, maxSegmentCount);
            if (pages == 0) {
                writer.write(Collections.emptyList(), sheet);
            }
            for (long pageNo = 1; pageNo <= pages; pageNo++) {
                List<HrAttStatEmployeePageRespVo> rows = hrAttStatMapper.selectEmployeePage(new Page<>(pageNo, EXPORT_BATCH_SIZE, false), detailReq).getRecords();
                attachPunchNodes(rows, reqVo.getOrgId(), maxSegmentCount);
                int offset = 0;
                while (offset < rows.size()) {
                    if (rowsOnSheet == MAX_SHEET_DATA_ROWS) {
                        if (sheetNo >= MAX_WORKBOOK_SHEETS - 1) {
                            throw new ServiceException(HrErrorCode.HR_ATT_STAT_EXPORT_OVERFLOW);
                        }
                        sheet = createEmployeeSheet(sheetNo++, department, partNo++, maxSegmentCount);
                        rowsOnSheet = 0;
                    }
                    int size = (int) Math.min(rows.size() - offset, MAX_SHEET_DATA_ROWS - rowsOnSheet);
                    writer.write(toEmployeeExportRows(rows.subList(offset, offset + size), maxSegmentCount), sheet);
                    rowsOnSheet += size;
                    offset += size;
                }
            }
        }
        if (sheetNo >= MAX_WORKBOOK_SHEETS) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_EXPORT_OVERFLOW);
        }
        WriteSheet notes = EasyExcel.writerSheet(sheetNo, "口径说明")
                .head(List.of(List.of("项目"), List.of("说明"))).relativeHeadRowIndex(1)
                .registerWriteHandler(new HrAttStatSheetStyleHandler("考勤统计 · 口径说明", 2)).build();
        writer.write(List.of(
                        List.of("周期", switch (reqVo.getPeriodType()) {
                            case 1 -> "日";
                            case 2 -> "周";
                            default -> "月";
                        }),
                        List.of("日期", toLocalDate(reqVo.getStartDate()) + " 至 " + toLocalDate(reqVo.getEndDate())),
                        List.of("部门筛选", reqVo.getDeptIds() == null ? "全部可见部门" : "已选择 " + reqVo.getDeptIds().size() + " 个部门（含下级）"),
                        List.of("人员筛选", reqVo.getUserIds() == null ? "全部可见人员" : "已选择 " + reqVo.getUserIds().size() + " 人"),
                        List.of("生成时间", java.time.LocalDateTime.now(ZoneId.of("Asia/Shanghai")).toString()),
                        List.of("正常率", "正常人员日 / 有需打班次节点且日状态为正常或异常的人员日；分母为零时无值"),
                        List.of("平均工时", "计入实际出勤的人天工时之和 / 实际出勤人天"),
                        List.of("申请单数", "当前有效、已通过且未取消；跨周期相交的一张申请计一次"),
                        List.of("数据来源", "hr_att_day_result 当前稳定结果，过滤重算中结果；员工范围按员工档案权限")),
                notes);
    }

    /**
     * 创建部门人员明细 Sheet，并在名称中标出必要的分页序号。
     */
    private WriteSheet createEmployeeSheet(int sheetNo, HrAttStatDeptPageRespVo department,
                                           int partNo, int maxSegmentCount) {
        String baseName = safeSheetName(department.getDeptName(), department.getDeptCode(), department.getDeptId());
        String name = partNo == 1 ? baseName : safeSheetName(baseName, String.valueOf(partNo), (long) partNo);
        return EasyExcel.writerSheet(sheetNo, name).head(employeeExportHead(maxSegmentCount))
                .relativeHeadRowIndex(1).registerWriteHandler(new HrAttStatSheetStyleHandler(
                        "考勤统计 · " + department.getDeptName() + " · 人员日明细", 25 + maxSegmentCount * 4, 8, 17, 18, 19, 20)).build();
    }

    /**
     * 固定业务字段之后，按当前部门整份明细的最大时段数增加成对的打卡列。
     */
    private List<List<String>> employeeExportHead(int maxSegmentCount) {
        List<String> names = List.of("员工工号", "员工姓名", "历史部门名称", "业务日期", "应打卡数",
                "考勤状态", "数据来源", "是否有打卡", "出勤小时", "迟到数", "严重迟到数",
                "旷工迟到数", "早退数", "缺卡数", "上班最终时间", "下班最终时间",
                "数据更新时间", "请假时长（小时）", "外出时长（小时）", "出差时长（天）",
                "加班时长（小时）", "请假申请单数", "外出申请单数", "出差申请单数", "加班申请单数");
        List<List<String>> head = new ArrayList<>();
        for (String name : names) {
            head.add(List.of(name));
        }
        for (int index = 1; index <= maxSegmentCount; index++) {
            head.add(List.of("第" + index + "段上班时间"));
            head.add(List.of("第" + index + "段上班结果"));
            head.add(List.of("第" + index + "段下班时间"));
            head.add(List.of("第" + index + "段下班结果"));
        }
        return head;
    }

    /**
     * 明细 Sheet 不包含内部 ID，空时段保留空单元格。
     */
    private List<List<Object>> toEmployeeExportRows(List<HrAttStatEmployeePageRespVo> records, int maxSegmentCount) {
        List<List<Object>> result = new ArrayList<>();
        for (HrAttStatEmployeePageRespVo record : records) {
            List<Object> row = new ArrayList<>();
            Collections.addAll(row, record.getEmployeeNo(), record.getEmployeeName(), record.getDeptName(),
                    formatExportDate(record.getAttendanceDate(), "yyyy-MM-dd"), record.getNodeCount(),
                    attendanceStatusLabel(record.getAttendanceStatus()), sourceLabel(record.getSource()), punchFlagLabel(record.getPunchFlag()), record.getAttendanceHours(),
                    record.getLateCount(), record.getSevereLateCount(), record.getAbsentLateCount(),
                    record.getEarlyLeaveCount(), record.getMissingCount(),
                    formatExportDate(record.getFirstOnTime(), "yyyy-MM-dd HH:mm"),
                    formatExportDate(record.getLastOffTime(), "yyyy-MM-dd HH:mm"),
                    formatExportDate(record.getUpdateTime(), "yyyy-MM-dd HH:mm"),
                    record.getLeaveHours(), record.getOutHours(), record.getTravelDays(), record.getOvertimeHours(),
                    record.getLeaveApplyCount(), record.getOutApplyCount(), record.getTravelApplyCount(),
                    record.getOvertimeApplyCount());
            for (int index = 0; index < maxSegmentCount; index++) {
                HrAttStatSegmentRespVo segment = record.getPunchSegments().get(index);
                row.add(nodeTime(segment.getOnNode()));
                row.add(nodeResultLabel(segment.getOnNode()));
                row.add(nodeTime(segment.getOffNode()));
                row.add(nodeResultLabel(segment.getOffNode()));
            }
            result.add(row);
        }
        return result;
    }

    private String nodeTime(HrAttStatPunchNodeRespVo node) {
        return node == null ? null : formatExportDate(node.getActualTime(), "yyyy-MM-dd HH:mm");
    }

    /**
     * 导出行手工组装，来源需显式转换，复用确认明细中同一来源枚举的国际化描述。
     */
    private String sourceLabel(Integer source) {
        if (source == null) {
            return null;
        }
        return switch (source) {
            case 1, 2, 3, 4 -> i18nConverter.convertConstant(
                    "hr.att.confirm.day.source." + source, UserLocaleContextHolder.getLocale());
            default -> null;
        };
    }

    /**
     * 是否有打卡按0否、1是展示；空值及未知值不误判为否。
     */
    private String punchFlagLabel(Integer punchFlag) {
        if (punchFlag == null) {
            return null;
        }
        return switch (punchFlag) {
            case 0, 1 -> i18nConverter.convertConstant(
                    "hr.att.stat.export.punch." + punchFlag, UserLocaleContextHolder.getLocale());
            default -> null;
        };
    }

    /**
     * 将统一考勤状态写为导出文件中的中文描述。
     */
    private String attendanceStatusLabel(Integer status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case 1 -> "正常";
            case 2 -> "异常";
            case 3 -> "请假";
            case 4 -> "外出";
            case 5 -> "出差";
            case 6 -> i18nConverter.convertConstant("hr.att.confirm.day.status.6", UserLocaleContextHolder.getLocale());
            default -> null;
        };
    }

    private String nodeResultLabel(HrAttStatPunchNodeRespVo node) {
        if (node == null) {
            return null;
        }
        if (Integer.valueOf(1).equals(node.getExemptFlag())) {
            HrAttSlotResultEnum slot = HrAttSlotResultEnum.ofExemptType(node.getExemptType());
            return slot == HrAttSlotResultEnum.NORMAL ? "无需打卡" : slot.getName();
        }
        if (node.getSlotResult() != null) {
            for (HrAttSlotResultEnum result : HrAttSlotResultEnum.values()) {
                if (result.getCode().equals(node.getSlotResult())) {
                    return result.getName();
                }
            }
        }
        if (node.getNodeResult() == null) {
            return node.getActualTime() == null ? "未打卡" : null;
        }
        for (HrAttNodeResultEnum result : HrAttNodeResultEnum.values()) {
            if (result.getCode().equals(node.getNodeResult())) {
                return result.getName();
            }
        }
        return null;
    }

    private String formatExportDate(Date date, String pattern) {
        if (date == null) {
            return null;
        }
        SimpleDateFormat format = new SimpleDateFormat(pattern);
        format.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        return format.format(date);
    }

    private void prepare(HrAttStatQueryReqVo reqVo, boolean paged) {
        if (reqVo == null || reqVo.getStartDate() == null || reqVo.getEndDate() == null
                || reqVo.getStartDate().after(reqVo.getEndDate()) || reqVo.getPeriodType() == null
                || reqVo.getPeriodType() < 1 || reqVo.getPeriodType() > 3) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_PARAM_INVALID);
        }
        LocalDate start = toLocalDate(reqVo.getStartDate());
        LocalDate end = toLocalDate(reqVo.getEndDate()).plusDays(1);
        if (start.plusYears(3).isBefore(end)) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_PARAM_INVALID);
        }
        if (paged) {
            if (reqVo.getPageNum() == null || reqVo.getPageNum() < 1 || reqVo.getPageSize() == null
                    || reqVo.getPageSize() < 1 || reqVo.getPageSize() > MAX_PAGE_SIZE) {
                throw new ServiceException(HrErrorCode.HR_ATT_STAT_PARAM_INVALID);
            }
        }
        if (reqVo.getAttendanceStatus() != null) {
            if (reqVo.getAttendanceStatus().stream().anyMatch(status -> status == null || status < 0 || status > 6)) {
                throw new ServiceException(HrErrorCode.HR_ATT_STAT_PARAM_INVALID);
            }
            // “全部”与具体状态同时传入时，按全部处理。
            if (reqVo.getAttendanceStatus().contains(0)) {
                reqVo.setAttendanceStatus(null);
            }
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setUserId(simpleUser.getUserId());
        applyEmployeePermission(reqVo);
        if (reqVo.getDeptIds() != null && !reqVo.getDeptIds().isEmpty()) {
            // 部门筛选按当前有效树向下展开，SQL 仍以日结果历史部门快照归属统计。
            reqVo.setDeptIds(expandDeptIds(reqVo.getDeptIds(), simpleUser.getOrgId()));
        }
    }

    /**
     * 候选接口不依赖统计周期，但复用同一员工档案授权范围。
     */
    private void prepareOptions(HrAttStatQueryReqVo reqVo, boolean paged) {
        if (reqVo == null || (paged && (reqVo.getPageNum() == null || reqVo.getPageNum() < 1
                || reqVo.getPageSize() == null || reqVo.getPageSize() < 1 || reqVo.getPageSize() > MAX_PAGE_SIZE))) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_PARAM_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setUserId(simpleUser.getUserId());
        applyEmployeePermission(reqVo);
        if (reqVo.getDeptIds() != null && !reqVo.getDeptIds().isEmpty()) {
            reqVo.setDeptIds(expandDeptIds(reqVo.getDeptIds(), simpleUser.getOrgId()));
        }
    }

    /**
     * 请求中的隐藏权限字段一律覆盖；考勤管理员查询全组织，其余用户沿用员工档案权限。
     */
    private void applyEmployeePermission(HrAttStatQueryReqVo reqVo) {
        reqVo.setHasAllPermission(false);
        reqVo.setPermissionDeptIds(null);
        reqVo.setPermissionEmployeeIds(null);
        if (hrAttAdminService.isCurrentUserAdmin()) {
            reqVo.setHasAllPermission(true);
            return;
        }
        HrEmployeeFilePageReqVo permission = new HrEmployeeFilePageReqVo();
        hrEmployeePermissionService.applyPermission(permission, SecurityUtil.getUser());
        reqVo.setHasAllPermission(permission.getHasAllPermission());
        reqVo.setPermissionDeptIds(permission.getPermissionDeptIds());
        reqVo.setPermissionEmployeeIds(permission.getPermissionEmployeeIds());
    }

    private void validateTrend(HrAttStatQueryReqVo reqVo) {
        if (reqVo.getTrendRange() == null || reqVo.getTrendRange() < 1 || reqVo.getTrendRange() > 6) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_PARAM_INVALID);
        }
        boolean valid = switch (reqVo.getPeriodType()) {
            case 1 -> reqVo.getTrendRange() == 1 || reqVo.getTrendRange() == 2 || reqVo.getTrendRange() == 3;
            case 2 -> reqVo.getTrendRange() == 2 || reqVo.getTrendRange() == 3 || reqVo.getTrendRange() == 4;
            case 3 -> reqVo.getTrendRange() == 1 || reqVo.getTrendRange() == 4 || reqVo.getTrendRange() == 5 || reqVo.getTrendRange() == 6;
            default -> false;
        };
        if (!valid) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_PARAM_INVALID);
        }
    }

    /**
     * 按 PRD 对周期和趋势范围的组合重新确定查询边界。
     */
    private boolean applyTrendRange(HrAttStatQueryReqVo reqVo) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        LocalDate start;
        LocalDate end = today;
        if (reqVo.getPeriodType() == 1) {
            start = switch (reqVo.getTrendRange()) {
                case 1 -> today.withDayOfMonth(1);
                case 2 -> today.minusMonths(2).withDayOfMonth(1);
                default -> today.minusMonths(5).withDayOfMonth(1);
            };
        } else if (reqVo.getPeriodType() == 2) {
            start = switch (reqVo.getTrendRange()) {
                case 2 -> today.minusMonths(3).with(java.time.DayOfWeek.MONDAY);
                case 3 -> today.minusMonths(6).with(java.time.DayOfWeek.MONDAY);
                default -> today.withDayOfYear(1).with(java.time.DayOfWeek.MONDAY);
            };
            end = today.with(java.time.DayOfWeek.SUNDAY);
        } else {
            start = switch (reqVo.getTrendRange()) {
                case 1 -> today.withDayOfMonth(1);
                case 4 -> today.withDayOfYear(1);
                case 5 -> today.minusYears(1).withDayOfYear(1);
                default -> today.minusYears(2).withDayOfYear(1);
            };
            end = today.withDayOfMonth(today.lengthOfMonth());
        }
        reqVo.setStartDate(Date.from(start.atStartOfDay(ZoneId.of("Asia/Shanghai")).toInstant()));
        reqVo.setEndDate(Date.from(end.atTime(23, 59, 59).atZone(ZoneId.of("Asia/Shanghai")).toInstant()));
        return true;
    }

    private HrAttStatQueryReqVo copyQuery(HrAttStatQueryReqVo source) {
        HrAttStatQueryReqVo copy = new HrAttStatQueryReqVo();
        copy.setPeriodType(source.getPeriodType());
        copy.setStartDate(source.getStartDate());
        copy.setEndDate(source.getEndDate());
        copy.setDeptIds(source.getDeptIds());
        copy.setUserIds(source.getUserIds());
        copy.setSources(source.getSources());
        copy.setAttendanceStatus(source.getAttendanceStatus());
        copy.setKeyword(source.getKeyword());
        copy.setTrendRange(source.getTrendRange());
        copy.setSorts(source.getSorts());
        copy.setOrgId(source.getOrgId());
        copy.setUserId(source.getUserId());
        copy.setHasAllPermission(source.getHasAllPermission());
        copy.setPermissionDeptIds(source.getPermissionDeptIds());
        copy.setPermissionEmployeeIds(source.getPermissionEmployeeIds());
        copy.setExpandAll(source.getExpandAll());
        return copy;
    }

    /**
     * 取得当前组织部门及其有效下级，部门树只用于筛选，不替换日结果中的历史归属。
     */
    private List<Long> expandDeptIds(List<Long> deptIds, Long orgId) {
        Set<Long> expandedDeptIds = new LinkedHashSet<>();
        for (Long deptId : deptIds) {
            if (deptId != null) {
                List<Long> children = hrAttStatMapper.selectActiveDescendantDeptIds(deptId, orgId);
                if (CollUtil.isNotEmpty(children)) {
                    expandedDeptIds.addAll(children);
                }
                expandedDeptIds.add(deptId);
            }
        }
        return new ArrayList<>(expandedDeptIds);
    }

    private LocalDate toLocalDate(Date date) {
        return date.toInstant().atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
    }

    private String safeSheetName(String deptName, String deptCode, Long deptId) {
        String name = (deptName == null ? "部门" : deptName).replaceAll("[\\\\/?*\\[\\]:]", "_");
        String code = (deptCode == null || deptCode.isBlank() ? String.valueOf(deptId) : deptCode)
                .replaceAll("[\\\\/?*\\[\\]:]", "_");
        String suffix = "_" + code.substring(0, Math.min(code.length(), 29));
        int maxPrefix = 31 - suffix.length();
        return name.substring(0, Math.min(name.length(), Math.max(1, maxPrefix))) + suffix;
    }
}
