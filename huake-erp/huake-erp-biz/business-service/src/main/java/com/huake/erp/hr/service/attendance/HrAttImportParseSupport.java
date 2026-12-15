package com.huake.erp.hr.service.attendance;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.hr.dao.attendance.HrAttLeaveTypeMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.enums.CellExtraTypeEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.HrAttImportHeaderListener;
import com.huake.erp.hr.service.attendance.internal.HrAttImportFieldException;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportDuration;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.enums.attendance.HrAttExemptTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportRowParseResultEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportData;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportParseResultDto;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import org.springframework.stereotype.Service;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import javax.annotation.Resource;
import java.math.RoundingMode;
import java.util.ArrayList;
import lombok.extern.slf4j.Slf4j;
import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 考勤导入来源服务共用的 Excel 读取和值解析能力。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Slf4j
@Service
public class HrAttImportParseSupport {

    @Resource
    private MessageSource messageSource;
    @Resource
    private HrAttLeaveTypeMapper leaveTypeMapper;

    private static final Pattern DATE_PATTERN = Pattern.compile("(\\d{4})[-/年](\\d{1,2})[-/月](\\d{1,2})");
    private static final Pattern SHORT_DATE_PATTERN = Pattern.compile("(\\d{2})[-/](\\d{1,2})[-/](\\d{1,2})");
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2}):(\\d{2})(?::(\\d{2}))?");
    private static final Pattern NEXT_DAY_PATTERN = Pattern.compile("^\\s*(次日|第二天|隔天)\\s*");
    private static final Pattern BRACKET_WITHOUT_TIME_PATTERN =
            Pattern.compile("[（(](?![^）)]*\\d{1,2}:\\d{2})[^）)]*[）)]");
    private static final Pattern APPLY_SUMMARY_PATTERN = Pattern.compile(
            "([^\\d\\r\\n;；,，]+?)((?:\\d{4}-)?\\d{2}-\\d{2}\\s+\\d{1,2}:\\d{2})到"
                    + "((?:\\d{4}-)?\\d{2}-\\d{2}\\s+\\d{1,2}:\\d{2})\\s*(\\d+(?:\\.\\d+)?(?:天|小时|分钟))");
    private static final long MILLISECOND_TIMESTAMP_THRESHOLD = 100000000000L;
    private static final LocalTime MORNING_TIME = LocalTime.MIN;
    private static final LocalTime AFTERNOON_TIME = LocalTime.NOON;

    /**
     * 区分Excel空白占位符与真实零值，未打卡结果不属于空白。
     *
     * @param value 来源单元格
     * @return 是否未提供数据
     */
    public boolean emptyCell(String value) {
        return StrUtil.isBlank(value) || Set.of("-", "--", "—").contains(value.trim());
    }

    /**
     * 使用系统 Excel 导入能力读取指定来源模型。
     *
     * @param file Excel 文件
     * @param clazz 来源行模型
     * @param headRowCount 表头行数
     * @param <T> 来源行类型
     * @return 来源行列表
     */
    public <T extends RowIndex> List<T> read(MultipartFile file, Class<T> clazz, int headRowCount) {
        return read(file, clazz, headRowCount, headRowCount);
    }

    /**
     * 使用系统 Excel 导入能力读取指定来源模型，并支持跳过分组子表头。
     *
     * @param file Excel 文件
     * @param clazz 来源行模型
     * @param headRowCount EasyExcel 表头行数
     * @param dataRowIndex 实际数据起始行下标
     * @param <T> 来源行类型
     * @return 来源行列表
     */
    public <T extends RowIndex> List<T> read(MultipartFile file, Class<T> clazz, int headRowCount, int dataRowIndex) {
        ExcelImportVo importVo = new ExcelImportVo();
        String fileName = file.getOriginalFilename();
        importVo.setFileName(fileName);
        int suffixIndex = fileName == null ? -1 : fileName.lastIndexOf('.');
        importVo.setFileType(suffixIndex < NumberConstants.ZERO ? null : fileName.substring(suffixIndex));
        importVo.setClazz(clazz);
        importVo.setHeadRowIndex(headRowCount);
        importVo.setDataRowIndex(dataRowIndex);
        importVo.setSheetNo(NumberConstants.ZERO);
        if (clazz.getPackageName().endsWith(".dingtalk")) {
            try (var input = file.getInputStream()) {
                HrAttImportHeaderListener<T> listener = new HrAttImportHeaderListener<>(clazz, fileName, headRowCount);
                EasyExcel.read(input, listener).headRowNumber(headRowCount).ignoreEmptyRow(false)
                        .extraRead(CellExtraTypeEnum.MERGE).sheet(0).doRead();
                return listener.results();
            } catch (IOException exception) {
                throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_PARSE_FAILED, exception);
            } catch (RuntimeException exception) {
                // EasyExcel可能包装监听器异常，保留缺列业务错误及参数供前端国际化展示。
                for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                    if (cause instanceof ServiceException business) {
                        throw business;
                    }
                }
                throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_PARSE_FAILED, exception);
            }
        }
        return ExcelImportUtil.read(file, importVo);
    }

    /**
     * 校验来源审批编号，保留前导零，不为外部历史自动补号。
     *
     * @param value 来源编号
     * @return 首尾去空白的原编号
     */
    public String businessCode(String value) {
        String code = StrUtil.trim(value);
        if (StrUtil.isBlank(code) || code.codePointCount(0, code.length()) > 64) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BILL_CODE_INVALID);
        }
        return code;
    }

    /**
     * 保留动态类型名称，不套当前类型字典或截断来源文本。
     *
     * @param value 来源类型名称
     * @return 首尾去空白的名称，可空
     */
    public String typeName(String value) {
        String name = StrUtil.trim(value);
        if (name != null && name.codePointCount(0, name.length()) > 128) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_TYPE_NAME_INVALID);
        }
        return name;
    }

    /**
     * 解析久火模板的完成状态；钉钉准入使用审批结果与状态的双字段校验。
     *
     * @param value 来源审批状态
     * @return 久火审核通过状态1
     */
    public Integer approvalStatus(String value) {
        if (!"完成".equals(StrUtil.trim(value))) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FLOW_STATUS_INVALID);
        }
        return PcsFlowStateEnum.AGREED.getCode();
    }

    /**
     * 创建来源行解析结果，并保留来源字段审计数据。
     *
     * @param rowNo Excel 行号
     * @param employeeName 外部员工姓名
     * @param jobNumber 外部工号
     * @param source 来源行对象
     * @return 未完成校验的解析结果
     */
    public HrAttImportParseResultDto createResult(int rowNo, String employeeName, String jobNumber, Object source) {
        HrAttImportParseResultDto result = new HrAttImportParseResultDto();
        result.setRowNo(rowNo);
        result.setExternalEmployeeName(StrUtil.trim(employeeName));
        result.setExternalJobNumber(StrUtil.trim(jobNumber));
        result.setSourceDataJson(JSON.toJSONString(source));
        return result;
    }

    /**
     * 取得真实 Excel 行号，监听器未回填时使用列表位置兜底。
     *
     * @param source 来源行
     * @param fallbackRowNo 兜底行号
     * @return Excel 行号
     */
    public int rowNo(RowIndex source, int fallbackRowNo) {
        return source.getRowIndex() == null ? fallbackRowNo : source.getRowIndex();
    }

    /**
     * 完成每日统计行校验，姓名必填，工号可空并由后续按姓名匹配人员。
     *
     * @param result 解析结果
     * @param data 每日统计标准化数据
     */
    public void completeDaily(HrAttImportParseResultDto result, HrAttImportData data) {
        if (StrUtil.isBlank(result.getExternalEmployeeName())) {
            completeFieldFailure(result, "F01", "姓名", null);
        } else if (result.getBusinessDate() == null) {
            String value = JSON.parseObject(result.getSourceDataJson()).getString("attendanceDateText");
            completeFieldFailure(result, emptyCell(value) ? "F01" : "F02", "考勤日期", value);
        } else {
            complete(result, HrAttImportRowParseResultEnum.VALID, null, data);
        }
    }

    /**
     * 完成久火模板审批行过滤与校验，姓名必填，工号可空并由后续按姓名匹配人员。
     *
     * @param result 解析结果
     * @param approvalResult 外部审批结果
     * @param data 审批标准化数据
     */
    public void completeApproval(HrAttImportParseResultDto result, String approvalResult, HrAttImportData data) {
        if (!"同意".equals(StrUtil.trim(approvalResult))) {
            complete(result, HrAttImportRowParseResultEnum.IGNORED, "审批结果非同意", null);
        } else {
            completeApprovedSource(result, data);
        }
    }

    /**
     * 钉钉申请仅在命中考勤套件或OA自定义表单的完成且同意组合时校验业务字段，其他组合计入忽略分类。
     *
     * @param result 来源行解析结果
     * @param approvalResult 原始审批结果
     * @param approvalStatus 原始审批状态
     * @param data 标准化数据
     */
    public void completeApproval(HrAttImportParseResultDto result, String approvalResult,
                                 String approvalStatus, HrAttImportData data) {
        if (!isApproved(approvalResult, approvalStatus)) {
            result.setResultCode("APPROVAL_IGNORE");
            complete(result, HrAttImportRowParseResultEnum.IGNORED,
                    messageSource.getMessage("hr.att.import.approvalIgnored", null, LocaleContextHolder.getLocale()), null);
        } else {
            completeApprovedSource(result, data);
        }
    }

    /**
     * 两种来源复用原有人员和时间校验，不改人员映射与统计分类。
     *
     * @param result 已满足来源审批条件的解析结果
     * @param data 标准化数据
     */
    private void completeApprovedSource(HrAttImportParseResultDto result, HrAttImportData data) {
        if (StrUtil.isBlank(result.getExternalEmployeeName())) {
            completeFieldFailure(result, "F01", "姓名", null);
        } else if (result.getStartTime() == null || result.getEndTime() == null) {
            JSONObject source = JSON.parseObject(result.getSourceDataJson());
            String field = result.getStartTime() == null ? "开始时间" : "结束时间";
            String value = source.getString(result.getStartTime() == null ? "startTimeText" : "endTimeText");
            completeFieldFailure(result, emptyCell(value) ? "F01" : "F02", field, value);
        } else if (result.getEndTime().getTime() <= result.getStartTime().getTime()) {
            completeFieldFailure(result, "F03", "结束时间",
                    JSON.parseObject(result.getSourceDataJson()).getString("endTimeText"));
        } else {
            complete(result, HrAttImportRowParseResultEnum.VALID, null, data);
        }
    }

    /**
     * 判断久火模板来源审批是否为同意，钉钉使用双字段重载。
     *
     * @param approvalResult 外部审批结果
     * @return 是否同意
     */
    public boolean isApproved(String approvalResult) {
        return "同意".equals(StrUtil.trim(approvalResult));
    }

    /**
     * 判断钉钉申请是否已完成且同意，兼容考勤套件与OA自定义表单的两种完整组合。
     *
     * @param approvalResult 来源审批结果
     * @param approvalStatus 来源审批状态
     * @return 是否允许进入历史导入校验
     */
    public boolean isApproved(String approvalResult, String approvalStatus) {
        String result = StrUtil.trim(approvalResult);
        String status = StrUtil.trim(approvalStatus);
        // 考勤套件为“完成＋同意”，OA自定义表单为“已结束＋审批通过”，不能交叉拼接。
        return ("完成".equals(status) && "同意".equals(result))
                || ("已结束".equals(status) && "审批通过".equals(result));
    }

    /**
     * 将单行转换异常记录为可报告的异常行。
     *
     * @param result 解析结果
     * @param exception 转换异常
     */
    public void completeException(HrAttImportParseResultDto result, RuntimeException exception) {
        if (exception instanceof HrAttImportFieldException fieldException) {
            completeFieldFailure(result, fieldException.getResultCode(), fieldException.getField(), fieldException.getRawValue());
            return;
        }
        String code = exception instanceof DateTimeException ? "F02" : "F08";
        String reason = messageSource.getMessage("hr.att.import.failure." + code,
                new Object[]{"日期或时间", exception.getMessage()}, LocaleContextHolder.getLocale());
        if (exception instanceof ServiceException business) {
            code = "F05";
            reason = messageSource.getMessage(String.valueOf(business.getResultCode().getCode()), business.getArgs(),
                    LocaleContextHolder.getLocale());
        }
        result.setResultCode(code);
        complete(result, HrAttImportRowParseResultEnum.EXCEPTION, reason, null);
    }

    /**
     * 保存稳定失败编码和可定位的原始值，维持解析异常的原分类及计数。
     *
     * @param result 来源行解析结果
     * @param code PRD失败编码
     * @param field 来源字段名
     * @param value 原始单元格值
     */
    private void completeFieldFailure(HrAttImportParseResultDto result, String code, String field, String value) {
        result.setResultCode(code);
        String reason = messageSource.getMessage("hr.att.import.failure." + code,
                new Object[]{field, StrUtil.blankToDefault(value, "—")}, LocaleContextHolder.getLocale());
        complete(result, HrAttImportRowParseResultEnum.EXCEPTION, reason, null);
    }

    /**
     * 解析日期文本。
     *
     * @param value 日期文本
     * @return 日期
     */
    public Date parseDate(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        Matcher matcher = DATE_PATTERN.matcher(value);
        if (matcher.find()) {
            return toDate(LocalDate.of(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
                    Integer.parseInt(matcher.group(3))).atStartOfDay());
        }
        matcher = SHORT_DATE_PATTERN.matcher(value);
        if (matcher.find()) {
            return toDate(LocalDate.of(NumberConstants.TWO_THOUSAND + Integer.parseInt(matcher.group(1)),
                    Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3))).atStartOfDay());
        }
        try {
            BigDecimal numeric = new BigDecimal(value);
            long timestamp = numeric.longValue();
            if (timestamp >= 20000 && timestamp <= 100000) {
                return toDate(LocalDate.of(1899, 12, 30).plusDays(timestamp).atStartOfDay());
            }
            if (timestamp > MILLISECOND_TIMESTAMP_THRESHOLD) {
                LocalDate date = Instant.ofEpochMilli(timestamp).atZone(HrAttBusinessDate.ZONE).toLocalDate();
                return toDate(date.atStartOfDay());
            }
        } catch (NumberFormatException ignored) {
            // 未匹配的内容由调用方按格式异常处理。
        }
        return null;
    }

    /**
     * 解析完整日期时间文本，日期及半天的结束时间取对应时段最后一秒。
     *
     * @param value 日期时间文本
     * @param start 是否为开始时间
     * @return 日期时间
     */
    public Date parseDateTime(String value, boolean start) {
        Date parsedDate = parseDate(value);
        if (parsedDate == null) {
            return null;
        }
        LocalDate date = toLocalDate(parsedDate);
        if (value.matches("\\d{5}(?:\\.\\d+)?")) {
            BigDecimal numeric = new BigDecimal(value);
            long seconds = numeric.remainder(BigDecimal.ONE).multiply(BigDecimal.valueOf(86400))
                    .setScale(0, RoundingMode.HALF_UP).longValueExact();
            if (seconds > 0) {
                return toDate(date.atStartOfDay().plusSeconds(seconds));
            }
        }
        Matcher matcher = TIME_PATTERN.matcher(value);
        if (matcher.find()) {
            int second = matcher.group(3) == null ? NumberConstants.ZERO : Integer.parseInt(matcher.group(3));
            return toDate(LocalDateTime.of(date, LocalTime.of(Integer.parseInt(matcher.group(1)),
                    Integer.parseInt(matcher.group(2)), second)));
        }
        if (value.contains("上午")) {
            return toDate(LocalDateTime.of(date, start ? MORNING_TIME : AFTERNOON_TIME.minusSeconds(1)));
        }
        if (value.contains("下午")) {
            return toDate(start ? date.atTime(AFTERNOON_TIME) : date.atTime(23, 59, 59));
        }
        return toDate(start ? date.atStartOfDay() : date.atTime(23, 59, 59));
    }

    /**
     * 按来源时间精度识别裸数字时长，带单位时优先保留原单位，不按起止差值重算。
     *
     * @param text 来源时长
     * @param startText 原始开始时间
     * @param endText 原始结束时间
     * @return 保留数量及单位的来源时长
     */
    public HrAttImportDuration approvalDuration(String text, String startText, String endText) {
        int startPrecision = timePrecision(startText);
        int endPrecision = timePrecision(endText);
        if (startPrecision != 0 && endPrecision != 0 && startPrecision != endPrecision) {
            throw new HrAttImportFieldException("F02", "开始/结束时间格式不一致", startText + "～" + endText);
        }
        return duration(text, startPrecision == 3 || endPrecision == 3 ? 2 : 3);
    }

    /**
     * 识别来源精度，缺失字段仍由原有必填校验处理。
     *
     * @param text 来源时间
     * @return 0缺失、1纯日期、2上午下午、3时分秒
     */
    private int timePrecision(String text) {
        if (emptyCell(text)) {
            return 0;
        }
        if (TIME_PATTERN.matcher(text).find()) {
            return 3;
        }
        return text.contains("上午") || text.contains("下午") ? 2 : 1;
    }

    /**
     * 来源时间是否带“次日”前缀；此时基准必须是业务日，不能是已顺延的计划时间。
     *
     * @param value 时间文本
     * @return 是否次日
     */
    public boolean nextDayText(String value) {
        return value != null && NEXT_DAY_PATTERN.matcher(value).find();
    }

    /**
     * 将仅时间文本与考勤日期组合；带“次日”前缀时按业务日加一天。
     *
     * @param businessDate 考勤日期
     * @param value 时间文本
     * @return 日期时间
     */
    public Date combineDateTime(Date businessDate, String value) {
        if (businessDate == null || emptyCell(value) || "未打卡".equals(value.trim()) || "缺卡".equals(value.trim())) {
            return null;
        }
        LocalDate date = toLocalDate(businessDate);
        if (nextDayText(value)) {
            date = date.plusDays(1);
            value = NEXT_DAY_PATTERN.matcher(value).replaceFirst("");
        }
        if (parseDate(value) != null) {
            return parseDateTime(value, true);
        }
        Matcher matcher = TIME_PATTERN.matcher(value);
        if (!matcher.find()) {
            throw new HrAttImportFieldException("F02", "实际打卡时间", value);
        }
        int second = matcher.group(3) == null ? NumberConstants.ZERO : Integer.parseInt(matcher.group(3));
        return toDate(LocalDateTime.of(date, LocalTime.of(Integer.parseInt(matcher.group(1)),
                Integer.parseInt(matcher.group(2)), second)));
    }

    /**
     * 跨午夜班次的结束时间小于开始时间时顺延一天。
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 调整后的结束时间
     */
    public Date adjustOvernight(Date startTime, Date endTime) {
        if (startTime == null || endTime == null || !endTime.before(startTime)) {
            return endTime;
        }
        return Date.from(endTime.toInstant().plusSeconds(24L * NumberConstants.SIXTY * NumberConstants.SIXTY));
    }

    /**
     * 从班次文本解析应上、下班时间。
     *
     * @param businessDate 考勤日期
     * @param shiftText 班次文本
     * @return 应上班时间和应下班时间
     */
    public Date[] parseSchedule(Date businessDate, String shiftText) {
        List<Date> times = parseScheduledTimes(businessDate, shiftText);
        return times.size() < 2 ? new Date[2] : new Date[]{times.get(0), times.get(1)};
    }

    /**
     * 解析来源班次内最多三段的计划端点，不访问当前班次。
     *
     * @param businessDate 来源业务日期
     * @param shiftText 来源班次文本
     * @return 按段排序的计划时间；不能可靠解析时为空
     */
    public List<Date> parseScheduledTimes(Date businessDate, String shiftText) {
        List<Date> times = new ArrayList<>();
        if (businessDate == null || StrUtil.isBlank(shiftText)) {
            return times;
        }
        // 仅剥离说明性括号（如“(次日)”），保留“白班(09:00-18:00)”中的计划时间。
        Matcher matcher = TIME_PATTERN.matcher(BRACKET_WITHOUT_TIME_PATTERN.matcher(shiftText).replaceAll(""));
        LocalDate date = toLocalDate(businessDate);
        LocalDateTime previous = null;
        while (matcher.find()) {
            LocalDateTime time = LocalDateTime.of(date, LocalTime.of(Integer.parseInt(matcher.group(1)),
                    Integer.parseInt(matcher.group(2))));
            if (previous != null && time.isBefore(previous)) {
                date = date.plusDays(1);
                time = LocalDateTime.of(date, time.toLocalTime());
            }
            times.add(toDate(time));
            previous = time;
        }
        return times.size() > 6 || times.size() % 2 != 0 ? List.of() : times;
    }

    /**
     * 解析带单位时长，默认裸数字按小时处理。
     *
     * @param value 来源文本
     * @return 分钟数，天单位或缺失为空
     */
    public Integer durationMinutes(String value) {
        return duration(value, 2).getMinutes();
    }

    /**
     * 保留时长数量和单位，禁止天转分钟或按时间差补造时长。
     *
     * @param text 来源文本
     * @param defaultUnit 裸数字单位：1分钟、2小时、3天
     * @return 标准化时长
     */
    public HrAttImportDuration duration(String text, int defaultUnit) {
        return duration(text, defaultUnit, "时长");
    }

    /**
     * 保留原始数量与单位，仅整数分钟字段四舍五入；天数不转换分钟。
     *
     * @param text 原始时长文本
     * @param defaultUnit 裸数字单位：1分钟、2小时、3天
     * @param field 来源列名，用于字段错误定位
     * @return 标准化时长
     */
    public HrAttImportDuration duration(String text, int defaultUnit, String field) {
        HrAttImportDuration result = new HrAttImportDuration();
        if (emptyCell(text)) {
            return result;
        }
        String value = text.trim().replaceAll("\\s", "");
        Matcher matcher = Pattern.compile("^(\\d+(?:\\.\\d+)?)(分钟|小时|天)?$").matcher(value);
        if (!matcher.matches()) {
            throw new HrAttImportFieldException("F04", field, text);
        }
        BigDecimal quantity = new BigDecimal(matcher.group(1));
        int unit = matcher.group(2) == null ? defaultUnit
                : "天".equals(matcher.group(2)) ? 3 : "小时".equals(matcher.group(2)) ? 2 : 1;
        result.setValue(quantity);
        result.setUnit(unit);
        result.setText(quantity.stripTrailingZeros().toPlainString() + (unit == 3 ? "天" : unit == 2 ? "小时" : "分钟"));
        if (unit != 3) {
            try {
                // 钉钉允许2.17小时等小数，不能要求换算后恰好为整数分钟。
                result.setMinutes(quantity.multiply(BigDecimal.valueOf(unit == 2 ? 60 : 1))
                        .setScale(0, RoundingMode.HALF_UP).intValueExact());
            } catch (ArithmeticException exception) {
                throw new HrAttImportFieldException("F04", field, text);
            }
        }
        return result;
    }

    /**
     * 旧模板调用仍可编译，但出勤天数不再伪造分钟。
     *
     * @param value 出勤天数
     * @return 始终为空，天数由来源统计保留
     */
    public Integer attendanceDaysMinutes(String value) {
        duration(value, 3);
        return null;
    }

    /**
     * 一次读取导入组织的假期换算规则，文件内各行共用同一份快照。
     */
    public Map<String, HrAttLeaveType> leaveTypes(Long orgId) {
        Map<String, HrAttLeaveType> types = new LinkedHashMap<>();
        leaveTypeMapper.selectList(new LambdaQueryWrapper<HrAttLeaveType>()
                .select(HrAttLeaveType::getId, HrAttLeaveType::getLeaveName, HrAttLeaveType::getUnitHours,
                        HrAttLeaveType::getVersionNo)
                .eq(HrAttLeaveType::getOrgId, orgId)).forEach(type -> types.put(type.getLeaveName(), type));
        return types;
    }

    /**
     * 只对匹配假期的天数使用本次规则换算，小时/分钟保留来源数量，不按起止时差推算。
     *
     * @return 本次冻结的日换算分钟；未匹配规则时为空
     */
    public Integer freezeLeaveDuration(HrAttImportDuration duration, HrAttLeaveType type) {
        if (type == null || type.getUnitHours() == null || type.getUnitHours().signum() <= 0) {
            return null;
        }
        int unitMinutes = type.getUnitHours().multiply(BigDecimal.valueOf(60)).intValueExact();
        if (duration != null && Integer.valueOf(3).equals(duration.getUnit()) && duration.getValue() != null) {
            duration.setMinutes(duration.getValue().multiply(BigDecimal.valueOf(unitMinutes))
                    .setScale(0, RoundingMode.HALF_UP).intValueExact());
        }
        return unitMinutes;
    }

    /**
     * 保留每日请假分类及换算快照；只有完整识别且起止都在本日的记录才写日分钟。
     *
     * @param day 来源业务日
     * @param text 来源关联审批原文
     * @param leaveTypes 当前文件冻结的假期规则
     * @return 请假摘要，未提供可识别请假信息时为空
     */
    public JSONObject leaveSummary(Date day, String text, Map<String, HrAttLeaveType> leaveTypes) {
        if (day == null || StrUtil.isBlank(text)) {
            return null;
        }
        Matcher matcher = APPLY_SUMMARY_PATTERN.matcher(text);
        List<String> display = new ArrayList<>();
        List<JSONObject> entries = new ArrayList<>();
        boolean sameDay = true;
        Integer minutes = 0;
        String monthDay = String.format("%02d-%02d", toLocalDate(day).getMonthValue(), toLocalDate(day).getDayOfMonth());
        while (matcher.find()) {
            String type = matcher.group(1).trim();
            if (type.contains("出差") || type.contains("外出") || type.contains("加班")) {
                continue;
            }
            if (!type.contains("假") && !type.contains("调休")) {
                continue;
            }
            HrAttImportDuration quantity = duration(matcher.group(4), 2);
            HrAttLeaveType leaveType = leaveTypes.get(type);
            Integer unitMinutes = freezeLeaveDuration(quantity, leaveType);
            display.add(quantity.getText());
            JSONObject entry = new JSONObject();
            entry.put("name", type);
            entry.put("start", matcher.group(2));
            entry.put("end", matcher.group(3));
            entry.put("duration", quantity);
            entry.put("leaveTypeId", leaveType == null ? null : leaveType.getId());
            entry.put("unitMinutes", unitMinutes);
            entry.put("ruleVersionNo", leaveType == null ? null : leaveType.getVersionNo());
            entries.add(entry);
            String start = matcher.group(2).split("\\s+")[0];
            String end = matcher.group(3).split("\\s+")[0];
            sameDay &= start.equals(monthDay) && end.equals(monthDay)
                    || start.equals(toLocalDate(day).toString()) && end.equals(toLocalDate(day).toString());
            minutes = minutes == null || quantity.getMinutes() == null ? null : Math.addExact(minutes, quantity.getMinutes());
        }
        if (entries.isEmpty()) {
            return null;
        }
        boolean fullyParsed = APPLY_SUMMARY_PATTERN.matcher(text).replaceAll("").replaceAll("[\\s;；,，|]", "").isEmpty();
        JSONObject result = new JSONObject();
        result.put("_v", 1);
        result.put("text", String.join("、", display));
        result.put("entries", entries);
        result.put("minutes", fullyParsed && sameDay ? minutes : null);
        return result;
    }

    /**
     * 将外部打卡结果转换为系统节点结果。
     *
     * @param value 外部结果文本
     * @param onDuty 是否上班事件
     * @return 系统节点结果编码
     */
    public Integer nodeResult(String value, boolean onDuty) {
        if (emptyCell(value) || nodeExemptType(value) != null) {
            return null;
        }
        if (value.contains("缺卡") || value.contains("未打卡")) {
            return HrAttNodeResultEnum.MISSING.getCode();
        }
        if (value.contains("正常")) {
            return HrAttNodeResultEnum.NORMAL.getCode();
        }
        if (onDuty && value.contains("旷工迟到")) {
            return HrAttNodeResultEnum.ABSENT_LATE.getCode();
        }
        if (onDuty && value.contains("严重迟到")) {
            return HrAttNodeResultEnum.SEVERE_LATE.getCode();
        }
        if (onDuty && value.contains("迟到")) {
            return HrAttNodeResultEnum.LATE.getCode();
        }
        if (!onDuty && value.contains("早退")) {
            return HrAttNodeResultEnum.EARLY.getCode();
        }
        throw new HrAttImportFieldException("F05", onDuty ? "上班打卡结果" : "下班打卡结果", value);
    }

    /**
     * 从导入结果文本解析豁免原因。
     *
     * @param value 导入节点的结果文本
     * @return 豁免类型，普通节点为空
     */
    Integer nodeExemptType(String value) {
        if (value == null) {
            return null;
        }
        if (value.contains("请假")) {
            return HrAttExemptTypeEnum.LEAVE_COVER.getCode();
        }
        if (value.contains("外出")) {
            return HrAttExemptTypeEnum.OUT_COVER.getCode();
        }
        if (value.contains("出差")) {
            return HrAttExemptTypeEnum.TRAVEL_COVER.getCode();
        }
        return value.contains("无需打卡") || value.contains("休息")
                ? HrAttExemptTypeEnum.NO_PUNCH_DAY.getCode() : null;
    }

    /**
     * 设置来源行最终解析结果。
     *
     * @param result 解析结果
     * @param parseResult 解析状态
     * @param reason 处理原因
     * @param data 标准化数据
     */
    private void complete(HrAttImportParseResultDto result, HrAttImportRowParseResultEnum parseResult,
                          String reason, HrAttImportData data) {
        result.setParseResult(parseResult);
        result.setResultReason(reason);
        result.setData(data);
    }

    /**
     * 将本地日期时间转换为系统时区 Date。
     *
     * @param value 本地日期时间
     * @return Date
     */
    private Date toDate(LocalDateTime value) {
        return HrAttBusinessDate.toDate(value);
    }

    /**
     * 将 Date 转换为系统时区日期。
     *
     * @param value Date
     * @return 本地日期
     */
    private LocalDate toLocalDate(Date value) {
        return HrAttBusinessDate.of(value);
    }
}
