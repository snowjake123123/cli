package com.huake.erp.hr.service.attendance;

import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttDailyImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportParseResultDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOutImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttTravelImportDataDto;
import com.huake.erp.hr.vo.excel.attendance.template.HrAttTemplateDailyExcelVo;
import com.huake.erp.hr.vo.excel.attendance.template.HrAttTemplateLeaveExcelVo;
import com.huake.erp.hr.vo.excel.attendance.template.HrAttTemplateOutExcelVo;
import com.huake.erp.hr.vo.excel.attendance.template.HrAttTemplateOvertimeExcelVo;
import com.huake.erp.hr.vo.excel.attendance.template.HrAttTemplateTravelExcelVo;
import com.huake.erp.model.base.constants.NumberConstants;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 久火模板考勤文件解析服务。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Service
public class HrAttTemplateImportParseService {

    private static final int HEAD_ROWS = 1;

    @Resource
    private HrAttImportParseSupport parseSupport;

    /**
     * 按考勤类型解析久火模板文件。
     *
     * @param file 导入文件
     * @param type 考勤类型
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parse(MultipartFile file, HrAttImportTypeEnum type) {
        return switch (type) {
            case DAILY -> parseDaily(file);
            case LEAVE -> parseLeave(file);
            case OVERTIME -> parseOvertime(file);
            case TRAVEL -> parseTravel(file);
            case OUT -> parseOut(file);
        };
    }

    /**
     * 解析久火模板每日统计文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseDaily(MultipartFile file) {
        List<HrAttTemplateDailyExcelVo> rows = parseSupport.read(file, HrAttTemplateDailyExcelVo.class, HEAD_ROWS);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            HrAttTemplateDailyExcelVo source = rows.get(index);
            HrAttImportParseResultDto result = createResult(source, index, source.getEmployeeName(),
                    source.getJobNumber());
            try {
                Date businessDate = parseSupport.parseDate(source.getAttendanceDateText());
                result.setBusinessDate(businessDate);
                HrAttDailyImportDataDto data = new HrAttDailyImportDataDto();
                Date[] schedule = parseSupport.parseSchedule(businessDate, source.getShiftText());
                data.setScheduledOnTime(schedule[0]);
                data.setScheduledOffTime(schedule[1]);
                Date actualOnTime = parseSupport.combineDateTime(businessDate, source.getActualOnTimeText());
                data.setActualOnTime(actualOnTime);
                data.setActualOffTime(parseSupport.adjustOvernight(actualOnTime,
                        parseSupport.combineDateTime(businessDate, source.getActualOffTimeText())));
                data.setOnNodeResult(parseSupport.nodeResult(source.getOnResultText(), true));
                data.setOffNodeResult(parseSupport.nodeResult(source.getOffResultText(), false));
                data.setAttendanceMinutes(parseSupport.durationMinutes(source.getAttendanceHoursText()));
                data.setWorkMinutes(parseSupport.durationMinutes(source.getWorkHoursText()));
                data.setLateMinutes(parseSupport.durationMinutes(source.getLateHoursText()));
                data.setEarlyMinutes(parseSupport.durationMinutes(source.getEarlyHoursText()));
                data.setLeaveMinutes(parseSupport.durationMinutes(source.getLeaveHoursText()));
                data.setOutMinutes(parseSupport.durationMinutes(source.getOutHoursText()));
                data.setTravelMinutes(parseSupport.durationMinutes(source.getTravelHoursText()));
                data.setOvertimeMinutes(parseSupport.durationMinutes(source.getOvertimeHoursText()));
                parseSupport.completeDaily(result, data);
            } catch (RuntimeException exception) {
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 解析久火模板请假文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseLeave(MultipartFile file) {
        List<HrAttTemplateLeaveExcelVo> rows = parseSupport.read(file, HrAttTemplateLeaveExcelVo.class, HEAD_ROWS);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            HrAttTemplateLeaveExcelVo source = rows.get(index);
            HrAttImportParseResultDto result = createResult(source, index, source.getEmployeeName(),
                    source.getJobNumber());
            if (!parseSupport.isApproved(source.getApprovalResult())) {
                parseSupport.completeApproval(result, source.getApprovalResult(), null);
                results.add(result);
                continue;
            }
            try {
                fillApprovalTime(result, source.getStartTimeText(), source.getEndTimeText());
                HrAttLeaveImportDataDto data = new HrAttLeaveImportDataDto();
                data.setBusinessCode(source.getBusinessCode());
                data.setLeaveTypeName(source.getLeaveTypeName());
                data.setReason(source.getReason());
                data.setDurationMinutes(parseSupport.durationMinutes(source.getDurationText()));
                parseSupport.completeApproval(result, source.getApprovalResult(), data);
            } catch (RuntimeException exception) {
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 解析久火模板加班文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseOvertime(MultipartFile file) {
        List<HrAttTemplateOvertimeExcelVo> rows = parseSupport.read(file, HrAttTemplateOvertimeExcelVo.class,
                HEAD_ROWS);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            HrAttTemplateOvertimeExcelVo source = rows.get(index);
            HrAttImportParseResultDto result = createResult(source, index, source.getEmployeeName(),
                    source.getJobNumber());
            if (!parseSupport.isApproved(source.getApprovalResult())) {
                parseSupport.completeApproval(result, source.getApprovalResult(), null);
                results.add(result);
                continue;
            }
            try {
                fillApprovalTime(result, source.getStartTimeText(), source.getEndTimeText());
                HrAttOvertimeImportDataDto data = new HrAttOvertimeImportDataDto();
                data.setBusinessCode(source.getBusinessCode());
                data.setOvertimeTypeName(source.getOvertimeTypeName());
                data.setReason(source.getReason());
                data.setDurationMinutes(parseSupport.durationMinutes(source.getDurationText()));
                parseSupport.completeApproval(result, source.getApprovalResult(), data);
            } catch (RuntimeException exception) {
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 解析久火模板出差文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseTravel(MultipartFile file) {
        List<HrAttTemplateTravelExcelVo> rows = parseSupport.read(file, HrAttTemplateTravelExcelVo.class, HEAD_ROWS);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            HrAttTemplateTravelExcelVo source = rows.get(index);
            HrAttImportParseResultDto result = createResult(source, index, source.getEmployeeName(),
                    source.getJobNumber());
            if (!parseSupport.isApproved(source.getApprovalResult())) {
                parseSupport.completeApproval(result, source.getApprovalResult(), null);
                results.add(result);
                continue;
            }
            try {
                fillApprovalTime(result, source.getStartTimeText(), source.getEndTimeText());
                HrAttTravelImportDataDto data = new HrAttTravelImportDataDto();
                data.setBusinessCode(source.getBusinessCode());
                data.setReason(source.getReason());
                data.setDepartureCity(source.getDepartureCity());
                data.setDestinationCity(source.getDestinationCity());
                data.setDurationMinutes(parseSupport.durationMinutes(source.getDurationText()));
                parseSupport.completeApproval(result, source.getApprovalResult(), data);
            } catch (RuntimeException exception) {
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 解析久火模板外出文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseOut(MultipartFile file) {
        List<HrAttTemplateOutExcelVo> rows = parseSupport.read(file, HrAttTemplateOutExcelVo.class, HEAD_ROWS);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            HrAttTemplateOutExcelVo source = rows.get(index);
            HrAttImportParseResultDto result = createResult(source, index, source.getEmployeeName(),
                    source.getJobNumber());
            if (!parseSupport.isApproved(source.getApprovalResult())) {
                parseSupport.completeApproval(result, source.getApprovalResult(), null);
                results.add(result);
                continue;
            }
            try {
                fillApprovalTime(result, source.getStartTimeText(), source.getEndTimeText());
                HrAttOutImportDataDto data = new HrAttOutImportDataDto();
                data.setBusinessCode(source.getBusinessCode());
                data.setOutTypeName(source.getOutTypeName());
                data.setLocationName(source.getLocationName());
                data.setReason(source.getReason());
                data.setDurationMinutes(parseSupport.durationMinutes(source.getDurationText()));
                parseSupport.completeApproval(result, source.getApprovalResult(), data);
            } catch (RuntimeException exception) {
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 创建久火模板来源行解析结果。
     *
     * @param source 来源行
     * @param index 数据列表下标
     * @param employeeName 员工姓名
     * @param jobNumber 员工工号
     * @return 解析结果
     */
    private HrAttImportParseResultDto createResult(RowIndex source, int index, String employeeName,
                                                    String jobNumber) {
        int rowNo = parseSupport.rowNo(source, HEAD_ROWS + index + NumberConstants.ONE);
        return parseSupport.createResult(rowNo, employeeName, jobNumber, source);
    }

    /**
     * 解析审批开始、结束时间及业务日期。
     *
     * @param result 解析结果
     * @param startTimeText 开始时间文本
     * @param endTimeText 结束时间文本
     */
    private void fillApprovalTime(HrAttImportParseResultDto result, String startTimeText, String endTimeText) {
        result.setStartTime(parseSupport.parseDateTime(startTimeText, true));
        result.setEndTime(parseSupport.parseDateTime(endTimeText, false));
        result.setBusinessDate(parseSupport.parseDate(startTimeText));
    }
}
