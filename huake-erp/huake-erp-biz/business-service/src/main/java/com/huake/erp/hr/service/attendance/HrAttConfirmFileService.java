package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmDaySourceDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmMonthDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmPreviewSessionDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmRevisionItemDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmRevisionSessionDto;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmPreviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmRevisionItemRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmRevisionPreviewRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.context.MessageSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 创建确认单前的底稿下载和整份修订预览。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Slf4j
@Service
public class HrAttConfirmFileService {
    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private static final int TTL_SECONDS = 1800;
    private static final String REVISION_PREFIX = "hr:att:confirm:revision:";
    private static final String[] DAILY_HEADERS = {"工号", "姓名", "日期", "部门", "考勤状态", "来源", "出勤小时", "迟到小时",
            "早退小时", "请假小时", "外出小时", "出差天数（只读）", "加班小时", "修订说明"};
    private static final String[] DAILY_CODES = {"attendance_minutes", "late_minutes", "early_minutes", "leave_minutes",
            "out_minutes", null, "overtime_minutes"};

    @Resource
    private HrAttConfirmFlowService flowService;
    @Resource
    private HrAttConfirmMapper confirmMapper;
    @Resource
    private HrAttConfirmPreviewSessionService previewSessionService;
    @Resource
    private HrAttConfirmService confirmService;
    @Resource
    private MessageSource messageSource;

    /**
     * 下载绑定当前预览身份的工作底稿。
     */
    public void download(String previewId, HttpServletResponse response) {
        HrAttConfirmCreateReqVo request = flowService.requireCurrentPreview(previewId);
        HrAttConfirmPreviewSessionDto session = flowService.loadSession(previewId, SecurityUtil.getSimpleUser());
        SXSSFWorkbook workbook = new SXSSFWorkbook(100);
        try (workbook) {
            buildWorkbook(workbook, previewId, session.getDataVersion(), request);
            String name = URLEncoder.encode(request.getConfirmName() + "-考勤确认底稿.xlsx", StandardCharsets.UTF_8);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + name);
            workbook.write(response.getOutputStream());
        } catch (IOException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID, exception);
        } finally {
            workbook.dispose();
        }
    }

    /**
     * 校验整个文件后暂存差异；此处不写确认业务表。
     */
    public BaseResult<HrAttConfirmRevisionPreviewRespVo> importPreview(String previewId, MultipartFile file) {
        if (previewId == null || previewId.isBlank() || file == null || file.isEmpty() || file.getSize() > MAX_FILE_SIZE
                || file.getOriginalFilename() == null || !file.getOriginalFilename().toLowerCase().endsWith(".xlsx")) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
        }
        Long lockValue = previewSessionService.lock(previewId);
        try {
            return importLocked(previewId, file);
        } finally {
            previewSessionService.unlock(previewId, lockValue);
        }
    }

    /**
     * 导入在会话锁内校验并装配完整摘要，全部成功后才切换当前修订。
     */
    private BaseResult<HrAttConfirmRevisionPreviewRespVo> importLocked(String previewId, MultipartFile file) {
        HrAttConfirmCreateReqVo request = flowService.requireCurrentPreview(previewId);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttConfirmPreviewSessionDto preview = flowService.loadSession(previewId, user);
        Path staged = null;
        try {
            rejectExecutableParts(file);
            staged = Files.createTempFile("hr-att-confirm-", ".xlsx");
            file.transferTo(staged);
            // 只读文件包不复制整个ZIP到内存；期望值逐批生成，不创建第二份工作簿。
            // shortcut: 20MB以内的上传仍使用一份XSSF对象模型，更大底稿需要SAX逐行校验。
            List<HrAttConfirmRevisionItemDto> changes;
            try (OPCPackage zip = OPCPackage.open(staged.toFile(), PackageAccess.READ);
                 XSSFWorkbook uploaded = new XSSFWorkbook(zip)) {
                changes = compare(uploaded, previewId, preview.getDataVersion(), request);
            }
            // 校验结束立即关闭工作簿，再装配整单修订预览，避免两阶段内存峰值叠加。
            String token = IdWorker.getIdStr();
            HrAttConfirmRevisionSessionDto session = new HrAttConfirmRevisionSessionDto();
            session.setPreviewId(previewId);
            session.setDataVersion(preview.getDataVersion());
            session.setTenantId(user.getTenantId());
            session.setOrgId(user.getOrgId());
            session.setOperatorId(user.getUserId());
            session.setFileName(file.getOriginalFilename());
            session.setFileSize(Math.toIntExact(file.getSize()));
            session.setItems(changes);
            HrAttConfirmPreviewRespVo revised = flowService.previewRevision(previewId, session);
            revised.setRevisionToken(token);
            HrAttConfirmRevisionPreviewRespVo result = new HrAttConfirmRevisionPreviewRespVo();
            result.setRevisionToken(token);
            result.setChanges(toResponses(changes, request));
            result.setPreview(revised);
            RedisUtil.strSet(REVISION_PREFIX + token, JSON.toJSONString(session), TTL_SECONDS);
            previewSessionService.setRevision(previewId, token);
            return BaseResult.ofSuccess(result);
        } catch (IOException | InvalidFormatException | IllegalArgumentException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID, exception);
        } finally {
            if (staged != null) {
                try {
                    Files.deleteIfExists(staged);
                } catch (IOException exception) {
                    log.warn("考勤确认底稿临时文件清理失败", exception);
                }
            }
        }
    }

    /** 使用滑动行窗口写底稿，整月日事实只在当前人员批次驻留。 */
    private void buildWorkbook(SXSSFWorkbook workbook, String previewId, String version, HrAttConfirmCreateReqVo request) {
        workbook.setCompressTempFiles(true);
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.createDataFormat().getFormat("0.00"));
        Sheet summary = workbook.createSheet("确认汇总");
        Sheet daily = workbook.createSheet("每日考勤明细");
        Sheet instructions = workbook.createSheet("填写说明");
        Sheet identity = workbook.createSheet("文件身份");
        writeRow(summary.createRow(0), style, "考勤确认底稿", request.getConfirmName(), request.getStatMonth());
        writeRow(summary.createRow(1), style, "工号", "姓名", "部门", "日期行数", "出勤小时");
        writeRow(daily.createRow(0), style, (Object[]) DAILY_HEADERS);
        String[] notes = instructions();
        for (int row = 0; row < notes.length; row++) {
            writeRow(instructions.createRow(row), style, notes[row]);
        }
        writeRow(identity.createRow(0), style, previewId, version, request.getStatMonth(), String.valueOf(request.getOrgId()));
        workbook.setSheetHidden(3, true);
        List<HrAttConfirmEmployee> employees = confirmMapper.selectCandidateEmployees(request);
        int dailyRow = 1;
        int summaryRow = 2;
        for (int offset = 0; offset < employees.size(); offset += 200) {
            List<HrAttConfirmEmployee> batch = employees.subList(offset, Math.min(employees.size(), offset + 200));
            HrAttConfirmMonthDataDto data = loadBatch(request, batch);
            for (HrAttConfirmEmployee employee : batch) {
                List<HrAttConfirmDaySourceDto> days = data.getDays().getOrDefault(employee.getUserId(), List.of());
                for (HrAttConfirmDaySourceDto day : days) {
                    writeRow(daily.createRow(dailyRow++), style, dailyValues(employee, day));
                }
                writeRow(summary.createRow(summaryRow++), style, summaryValues(employee, days));
            }
        }
        daily.createFreezePane(0, 1);
        summary.createFreezePane(0, 2);
    }

    /** 同下载顺序逐行比对，不构建第二份工作簿，也不保留全员日明细映射。 */
    private List<HrAttConfirmRevisionItemDto> compare(XSSFWorkbook actual, String previewId, String version,
                                                     HrAttConfirmCreateReqVo request) {
        String[] names = {"确认汇总", "每日考勤明细", "填写说明", "文件身份"};
        if (actual.getNumberOfSheets() != names.length || !actual.isSheetHidden(3)) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
        }
        for (int i = 0; i < names.length; i++) {
            if (!Objects.equals(names[i], actual.getSheetName(i))) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
            }
        }
        DataFormatter formatter = new DataFormatter();
        String[] identity = {previewId, version, request.getStatMonth(), String.valueOf(request.getOrgId())};
        Row identityRow = actual.getSheetAt(3).getRow(0);
        for (int col = 0; col < identity.length; col++) {
            if (identityRow == null || !Objects.equals(identity[col], formatter.formatCellValue(identityRow.getCell(col)))) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_PREVIEW_MISMATCH);
            }
        }
        List<HrAttConfirmRevisionItemDto> changes = new ArrayList<>();
        compareRow(actual.getSheetAt(0), 0, new Object[]{"考勤确认底稿", request.getConfirmName(), request.getStatMonth()}, null, changes);
        compareRow(actual.getSheetAt(0), 1, new Object[]{"工号", "姓名", "部门", "日期行数", "出勤小时"}, null, changes);
        compareRow(actual.getSheetAt(1), 0, DAILY_HEADERS, null, changes);
        String[] notes = instructions();
        for (int row = 0; row < notes.length; row++) {
            compareRow(actual.getSheetAt(2), row, new Object[]{notes[row]}, null, changes);
        }
        compareRow(actual.getSheetAt(3), 0, identity, null, changes);
        List<HrAttConfirmEmployee> employees = confirmMapper.selectCandidateEmployees(request);
        int dailyRow = 1;
        int summaryRow = 2;
        for (int offset = 0; offset < employees.size(); offset += 200) {
            List<HrAttConfirmEmployee> batch = employees.subList(offset, Math.min(employees.size(), offset + 200));
            HrAttConfirmMonthDataDto data = loadBatch(request, batch);
            for (HrAttConfirmEmployee employee : batch) {
                List<HrAttConfirmDaySourceDto> days = data.getDays().getOrDefault(employee.getUserId(), List.of());
                for (HrAttConfirmDaySourceDto day : days) {
                    day.setEmployeeId(employee.getEmployeeId());
                    compareRow(actual.getSheetAt(1), dailyRow++, dailyValues(employee, day), day, changes);
                }
                compareRow(actual.getSheetAt(0), summaryRow++, summaryValues(employee, days), null, changes);
            }
        }
        int[] rowCounts = {summaryRow, dailyRow, notes.length, 1};
        int[] columnCounts = {3, DAILY_HEADERS.length, 1, identity.length};
        for (int i = 0; i < names.length; i++) {
            Sheet sheet = actual.getSheetAt(i);
            if (sheet.getLastRowNum() != rowCounts[i] - 1 || sheet.getPhysicalNumberOfRows() != rowCounts[i]) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
            }
            for (int col = 0; col < columnCounts[i]; col++) {
                if (sheet.isColumnHidden(col)) {
                    throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
                }
            }
        }
        return changes;
    }

    /** 单行保持原有公式、列数、只读项和修订说明校验。 */
    private void compareRow(Sheet sheet, int rowNo, Object[] expected, HrAttConfirmDaySourceDto source,
                            List<HrAttConfirmRevisionItemDto> changes) {
        Row row = sheet.getRow(rowNo);
        if (row == null || row.getZeroHeight() || row.getLastCellNum() != expected.length
                || row.getPhysicalNumberOfCells() != expected.length) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
        }
        DataFormatter formatter = new DataFormatter();
        String reason = source == null ? "" : formatter.formatCellValue(row.getCell(13)).trim();
        boolean changed = false;
        for (int col = 0; col < expected.length; col++) {
            Cell cell = row.getCell(col);
            if (cell == null || cell.getCellType() == CellType.FORMULA) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
            }
            if (source != null && col >= 6 && col <= 12 && DAILY_CODES[col - 6] != null) {
                int oldValue = numericValues(source)[col - 6];
                int newValue = hoursToMinutes(cell);
                if (newValue != oldValue) {
                    if (col <= 8 && Boolean.TRUE.equals(source.getApplicationFactOnly())) {
                        throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_READONLY_FIELD_CHANGED, rowNo + 1, DAILY_HEADERS[col]);
                    }
                    HrAttConfirmRevisionItemDto item = new HrAttConfirmRevisionItemDto();
                    item.setEmployeeId(source.getEmployeeId());
                    item.setBizDate(source.getBizDate());
                    item.setItemCode(DAILY_CODES[col - 6]);
                    item.setOldValue(oldValue);
                    item.setNewValue(newValue);
                    item.setReason(reason);
                    changes.add(item);
                    changed = true;
                }
            } else if (!(source != null && col == 13) && !sameReadOnlyValue(cell, expected[col], formatter)) {
                if (source != null) {
                    throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_READONLY_FIELD_CHANGED, rowNo + 1, DAILY_HEADERS[col]);
                }
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
            }
        }
        if (reason.length() > 500 || (changed && reason.isEmpty())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_REASON_INVALID, rowNo + 1);
        }
    }

    /** 固定两位数值比较兼容Excel/WPS显示格式，文字仍严格匹配。 */
    private boolean sameReadOnlyValue(Cell actual, Object expected, DataFormatter formatter) {
        if (expected instanceof Number number) {
            BigDecimal value = BigDecimal.valueOf(number.doubleValue()).setScale(2, RoundingMode.HALF_UP);
            if (actual.getCellType() == CellType.NUMERIC) {
                return Double.isFinite(actual.getNumericCellValue()) && value.compareTo(
                        BigDecimal.valueOf(actual.getNumericCellValue()).setScale(2, RoundingMode.HALF_UP)) == 0;
            }
            return Objects.equals(formatter.formatCellValue(actual), value.toPlainString());
        }
        return Objects.equals(formatter.formatCellValue(actual), string(expected));
    }

    /** 仅加载当前授权人员批次，下载和只读校验复用同一事实入口。 */
    private HrAttConfirmMonthDataDto loadBatch(HrAttConfirmCreateReqVo request, List<HrAttConfirmEmployee> employees) {
        return confirmService.loadMonthData(request.getOrgId(),
                employees.stream().map(HrAttConfirmEmployee::getUserId).distinct().toList(), request.getStatMonth());
    }

    /** 汇总只依赖当前员工日事实，不保留全员明细。 */
    private Object[] summaryValues(HrAttConfirmEmployee employee, List<HrAttConfirmDaySourceDto> days) {
        long minutes = days.stream().mapToLong(day -> value(day.getAttendanceMinutes())).sum();
        return new Object[]{employee.getEmployeeNo(), employee.getEmployeeName(), employee.getDeptName(),
                string(days.size()), hours(minutes)};
    }

    /** 六项可修订小时数及出差只读天数使用统一生成口径。 */
    private Object[] dailyValues(HrAttConfirmEmployee employee, HrAttConfirmDaySourceDto source) {
        return new Object[]{employee.getEmployeeNo(), employee.getEmployeeName(), date(source.getBizDate()),
                Boolean.TRUE.equals(source.getApplicationFactOnly()) ? employee.getDeptName() : source.getDeptName(),
                enumLabel("hr.att.confirm.day.status.", source.getDayStatus()),
                enumLabel("hr.att.confirm.day.source.", source.getSource()),
                hours(value(source.getAttendanceMinutes())), hours(value(source.getLateMinutes())),
                hours(value(source.getEarlyMinutes())), hours(value(source.getLeaveMinutes())),
                hours(value(source.getOutMinutes())), value(source.getTravelHalfDays()) / 2.0,
                hours(value(source.getOvertimeMinutes())), ""};
    }

    /** 保持底稿时长两位小数。 */
    private double hours(long minutes) {
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP).doubleValue();
    }

    /** 固定说明同时用于下载和导入只读验证。 */
    private String[] instructions() {
        return new String[]{"考勤确认底稿填写说明",
                "仅可修改出勤、迟到、早退、请假、外出、加班六项小时数，并在该行填写修订说明；其他内容不可修改。",
                "修订仅影响本确认单底稿，不回写正式考勤。",
                "出差按有效申请半日集合去重后显示天数，最小0.5天；只读，不按小时换算。"};
    }

    private void rejectExecutableParts(MultipartFile file) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName().toLowerCase();
                if (name.contains("vbaproject") || name.contains("externallink") || name.contains("connections.xml")) {
                    throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
                }
            }
        }
    }

    private int hoursToMinutes(Cell cell) {
        if (cell.getCellType() != CellType.NUMERIC || !Double.isFinite(cell.getNumericCellValue())
                || cell.getNumericCellValue() < 0 || cell.getNumericCellValue() > 1000) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_FILE_INVALID);
        }
        return (int) Math.round(cell.getNumericCellValue() * 60);
    }

    private int[] numericValues(HrAttConfirmDaySourceDto day) {
        return new int[]{value(day.getAttendanceMinutes()), value(day.getLateMinutes()), value(day.getEarlyMinutes()),
                value(day.getLeaveMinutes()), value(day.getOutMinutes()), value(day.getTravelMinutes()),
                value(day.getOvertimeMinutes())};
    }

    private List<HrAttConfirmRevisionItemRespVo> toResponses(List<HrAttConfirmRevisionItemDto> changes,
                                                             HrAttConfirmCreateReqVo request) {
        Map<Long, HrAttConfirmEmployee> employees = new HashMap<>();
        for (HrAttConfirmEmployee employee : confirmMapper.selectCandidateEmployees(request)) {
            employees.put(employee.getEmployeeId(), employee);
        }
        List<HrAttConfirmRevisionItemRespVo> result = new ArrayList<>();
        for (HrAttConfirmRevisionItemDto change : changes) {
            HrAttConfirmRevisionItemRespVo item = new HrAttConfirmRevisionItemRespVo();
            item.setEmployeeId(change.getEmployeeId());
            HrAttConfirmEmployee employee = employees.get(change.getEmployeeId());
            item.setEmployeeNo(employee.getEmployeeNo());
            item.setEmployeeName(employee.getEmployeeName());
            item.setBizDate(change.getBizDate());
            item.setItemCode(change.getItemCode());
            item.setOldHours(BigDecimal.valueOf(change.getOldValue()).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP).toPlainString());
            item.setNewHours(BigDecimal.valueOf(change.getNewValue()).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP).toPlainString());
            item.setReason(change.getReason());
            result.add(item);
        }
        return result;
    }

    private void writeRow(Row row, CellStyle style, Object... values) {
        for (int i = 0; i < values.length; i++) {
            Cell cell = row.createCell(i);
            if (values[i] instanceof Number number) {
                cell.setCellValue(number.doubleValue());
                cell.setCellStyle(style);
            } else {
                cell.setCellValue(string(values[i]));
            }
        }
    }

    private int value(Integer number) {
        return number == null ? 0 : number;
    }

    /**
     * 中文底稿固定使用中文枚举，避免下载和上传的语言环境不同导致只读列校验失败。
     */
    private String enumLabel(String keyPrefix, Integer code) {
        return code == null ? "" : messageSource.getMessage(keyPrefix + code, null, "", Locale.SIMPLIFIED_CHINESE);
    }

    private String string(Object value) {
        return value == null ? "" : value.toString();
    }

    private String date(Date value) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        format.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        return format.format(value);
    }
}
