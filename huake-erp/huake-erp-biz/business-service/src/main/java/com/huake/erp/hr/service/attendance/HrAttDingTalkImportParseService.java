package com.huake.erp.hr.service.attendance;

import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import lombok.extern.slf4j.Slf4j;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportNodeData;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttDailyImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportParseResultDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOutImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttTravelImportDataDto;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkDailyExcelVo;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkLeaveExcelVo;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkOutExcelVo;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkOvertimeExcelVo;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkTravelExcelVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 钉钉考勤文件解析服务。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Slf4j
@Service
public class HrAttDingTalkImportParseService {

    private static final int DAILY_HEAD_ROWS = 4;
    private static final int DAILY_DATA_ROW_INDEX = 4;
    private static final int APPROVAL_HEAD_ROWS = 1;
    private static final int MULTI_APPROVAL_HEAD_ROWS = 2;

    @Resource
    private HrAttImportParseSupport parseSupport;

    /**
     * 按考勤类型解析钉钉文件。
     *
     * @param file 导入文件
     * @param type 考勤类型
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parse(MultipartFile file, HrAttImportTypeEnum type) {
        log.debug("钉钉文件解析开始，type={}，file={}", type, file.getOriginalFilename());
        return switch (type) {
            case DAILY -> parseDaily(file);
            case LEAVE -> parseLeave(file);
            case OVERTIME -> parseOvertime(file);
            case TRAVEL -> parseTravel(file);
            case OUT -> parseOut(file);
        };
    }

    /**
     * 解析钉钉每日统计文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseDaily(MultipartFile file) {
        List<HrAttDingTalkDailyExcelVo> rows = parseSupport.read(file, HrAttDingTalkDailyExcelVo.class,
                DAILY_HEAD_ROWS, DAILY_DATA_ROW_INDEX);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Map<String, HrAttLeaveType> leaveTypes = parseSupport.leaveTypes(simpleUser.getOrgId());
        for (int index = 0; index < rows.size(); index++) {
            HrAttDingTalkDailyExcelVo source = rows.get(index);
            int rowNo = parseSupport.rowNo(source, DAILY_DATA_ROW_INDEX + index + NumberConstants.ONE);
            HrAttImportParseResultDto result = parseSupport.createResult(rowNo, source.getEmployeeName(),
                    source.getJobNumber(), source);
            try {
                Date businessDate = parseSupport.parseDate(source.getAttendanceDateText());
                result.setBusinessDate(businessDate);
                HrAttDailyImportDataDto data = new HrAttDailyImportDataDto();
                data.setNodes(dailyNodes(source, businessDate));
                // 钉钉每日表工作、迟到和早退的裸数单位是分钟，不能按审批表的小时解释。
                data.setWorkMinutes(parseSupport.duration(source.getWorkDurationText(), 1, "工作时长").getMinutes());
                data.setLateMinutes(parseSupport.duration(source.getLateDurationText(), 1, "迟到时长").getMinutes());
                data.setEarlyMinutes(parseSupport.duration(source.getEarlyDurationText(), 1, "早退时长").getMinutes());
                JSONObject leave = parseSupport.leaveSummary(businessDate, source.getApplicationText(), leaveTypes);
                data.setLeaveMinutes(leave == null ? null : leave.getInteger("minutes"));
                data.setOutMinutes(parseSupport.duration(source.getOutDurationText(), 2, "外出时长").getMinutes());
                data.setTravelMinutes(parseSupport.duration(source.getTravelDurationText(), 3, "出差时长").getMinutes());
                data.setOvertimeMinutes(parseSupport.duration(source.getOvertimeDurationText(), 2, "加班总时长").getMinutes());
                JSONObject statistics = JSON.parseObject(JSON.toJSONString(source));
                statistics.put("leave", leave);
                statistics.put("attendanceDays", parseSupport.duration(source.getAttendanceDaysText(), 3).getValue());
                statistics.put("restDays", parseSupport.duration(source.getRestDaysText(), 3).getValue());
                statistics.put("out", parseSupport.duration(source.getOutDurationText(), 2));
                statistics.put("travel", parseSupport.duration(source.getTravelDurationText(), 3));
                statistics.put("overtime", parseSupport.duration(source.getOvertimeDurationText(), 2));
                data.setSourceStatisticsJson(statistics.toJSONString());
                parseSupport.completeDaily(result, data);
            } catch (RuntimeException exception) {
                log.debug("钉钉来源行校验异常，rowNo={}", result.getRowNo(), exception);
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 解析钉钉请假文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseLeave(MultipartFile file) {
        List<HrAttDingTalkLeaveExcelVo> rows = parseSupport.read(file, HrAttDingTalkLeaveExcelVo.class,
                APPROVAL_HEAD_ROWS);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Map<String, HrAttLeaveType> leaveTypes = parseSupport.leaveTypes(simpleUser.getOrgId());
        for (int index = 0; index < rows.size(); index++) {
            HrAttDingTalkLeaveExcelVo source = rows.get(index);
            HrAttImportParseResultDto result = createApprovalResult(source,
                    APPROVAL_HEAD_ROWS + index + NumberConstants.ONE, source.getEmployeeName(), source.getJobNumber());
            if (!parseSupport.isApproved(source.getApprovalResult(), source.getApprovalStatus())) {
                parseSupport.completeApproval(result, source.getApprovalResult(), source.getApprovalStatus(), null);
                results.add(result);
                continue;
            }
            try {
                fillApprovalTime(result, source.getStartTimeText(), source.getEndTimeText());
                HrAttLeaveImportDataDto data = new HrAttLeaveImportDataDto();
                data.setBusinessCode(parseSupport.businessCode(source.getBusinessCode()));
                data.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
                data.setLeaveTypeName(parseSupport.typeName(source.getLeaveTypeName()));
                data.setReason(source.getReason());
                data.setStartTimeText(source.getStartTimeText());
                data.setEndTimeText(source.getEndTimeText());
                data.setDuration(parseSupport.approvalDuration(source.getDurationText(),
                        source.getStartTimeText(), source.getEndTimeText()));
                HrAttLeaveType leaveType = leaveTypes.get(data.getLeaveTypeName());
                data.setUnitMinutes(parseSupport.freezeLeaveDuration(data.getDuration(), leaveType));
                data.setLeaveTypeId(leaveType == null ? null : leaveType.getId());
                data.setRuleVersionNo(leaveType == null ? null : leaveType.getVersionNo());
                data.setDurationMinutes(data.getDuration().getMinutes());
                parseSupport.completeApproval(result, source.getApprovalResult(), source.getApprovalStatus(), data);
            } catch (RuntimeException exception) {
                log.debug("钉钉来源行校验异常，rowNo={}", result.getRowNo(), exception);
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 解析钉钉加班文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseOvertime(MultipartFile file) {
        List<HrAttDingTalkOvertimeExcelVo> rows = parseSupport.read(file, HrAttDingTalkOvertimeExcelVo.class,
                APPROVAL_HEAD_ROWS);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            HrAttDingTalkOvertimeExcelVo source = rows.get(index);
            HrAttImportParseResultDto result = createApprovalResult(source,
                    APPROVAL_HEAD_ROWS + index + NumberConstants.ONE,
                    source.getEmployeeName(), source.getJobNumber());
            if (!parseSupport.isApproved(source.getApprovalResult(), source.getApprovalStatus())) {
                parseSupport.completeApproval(result, source.getApprovalResult(), source.getApprovalStatus(), null);
                results.add(result);
                continue;
            }
            try {
                fillApprovalTime(result, source.getStartTimeText(), source.getEndTimeText());
                HrAttOvertimeImportDataDto data = new HrAttOvertimeImportDataDto();
                data.setBusinessCode(parseSupport.businessCode(source.getBusinessCode()));
                data.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
                data.setOvertimeTypeName(parseSupport.typeName(source.getOvertimeTypeName()));
                data.setSettleTypeName(source.getSettleTypeName());
                data.setReason(source.getReason());
                data.setStartTimeText(source.getStartTimeText());
                data.setEndTimeText(source.getEndTimeText());
                data.setDuration(parseSupport.approvalDuration(source.getDurationText(),
                        source.getStartTimeText(), source.getEndTimeText()));
                data.setDurationMinutes(data.getDuration().getMinutes());
                parseSupport.completeApproval(result, source.getApprovalResult(), source.getApprovalStatus(), data);
            } catch (RuntimeException exception) {
                log.debug("钉钉来源行校验异常，rowNo={}", result.getRowNo(), exception);
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 解析钉钉出差文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseTravel(MultipartFile file) {
        List<HrAttDingTalkTravelExcelVo> rows = parseSupport.read(file, HrAttDingTalkTravelExcelVo.class,
                MULTI_APPROVAL_HEAD_ROWS);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            HrAttDingTalkTravelExcelVo source = rows.get(index);
            HrAttImportParseResultDto result = createApprovalResult(source,
                    MULTI_APPROVAL_HEAD_ROWS + index + NumberConstants.ONE,
                    source.getEmployeeName(), source.getJobNumber());
            if (!parseSupport.isApproved(source.getApprovalResult(), source.getApprovalStatus())) {
                parseSupport.completeApproval(result, source.getApprovalResult(), source.getApprovalStatus(), null);
                results.add(result);
                continue;
            }
            try {
                fillApprovalTime(result, source.getStartTimeText(), source.getEndTimeText());
                HrAttTravelImportDataDto data = new HrAttTravelImportDataDto();
                data.setBusinessCode(parseSupport.businessCode(source.getBusinessCode()));
                data.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
                data.setReason(source.getReason());
                data.setTotalDaysText(source.getTotalDaysText());
                data.setDepartureCity(source.getDepartureCity());
                data.setDestinationCity(source.getDestinationCity());
                data.setTransportName(source.getTransportName());
                data.setTripModeName(source.getTripModeName());
                data.setSegmentDuration(parseSupport.approvalDuration(source.getDurationText(),
                        source.getStartTimeText(), source.getEndTimeText()));
                data.setStartTimeText(source.getStartTimeText());
                data.setEndTimeText(source.getEndTimeText());
                // 整单出差天数单独保留，不覆盖本行实际时长和单位。
                data.setDuration(data.getSegmentDuration());
                data.setDurationMinutes(data.getDuration().getMinutes());
                parseSupport.completeApproval(result, source.getApprovalResult(), source.getApprovalStatus(), data);
            } catch (RuntimeException exception) {
                log.debug("钉钉来源行校验异常，rowNo={}", result.getRowNo(), exception);
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 解析钉钉外出文件。
     *
     * @param file 导入文件
     * @return 标准化解析结果
     */
    public List<HrAttImportParseResultDto> parseOut(MultipartFile file) {
        List<HrAttDingTalkOutExcelVo> rows = parseSupport.read(file, HrAttDingTalkOutExcelVo.class,
                APPROVAL_HEAD_ROWS);
        List<HrAttImportParseResultDto> results = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            HrAttDingTalkOutExcelVo source = rows.get(index);
            HrAttImportParseResultDto result = createApprovalResult(source,
                    APPROVAL_HEAD_ROWS + index + NumberConstants.ONE, source.getEmployeeName(), source.getJobNumber());
            if (!parseSupport.isApproved(source.getApprovalResult(), source.getApprovalStatus())) {
                parseSupport.completeApproval(result, source.getApprovalResult(), source.getApprovalStatus(), null);
                results.add(result);
                continue;
            }
            try {
                fillApprovalTime(result, source.getStartTimeText(), source.getEndTimeText());
                HrAttOutImportDataDto data = new HrAttOutImportDataDto();
                data.setBusinessCode(parseSupport.businessCode(source.getBusinessCode()));
                data.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
                data.setOutTypeName(parseSupport.typeName(source.getOutTypeName()));
                data.setReason(source.getReason());
                data.setStartTimeText(source.getStartTimeText());
                data.setEndTimeText(source.getEndTimeText());
                data.setDuration(parseSupport.approvalDuration(source.getDurationText(),
                        source.getStartTimeText(), source.getEndTimeText()));
                data.setDurationMinutes(data.getDuration().getMinutes());
                parseSupport.completeApproval(result, source.getApprovalResult(), source.getApprovalStatus(), data);
            } catch (RuntimeException exception) {
                log.debug("钉钉来源行校验异常，rowNo={}", result.getRowNo(), exception);
                parseSupport.completeException(result, exception);
            }
            results.add(result);
        }
        return results;
    }

    /**
     * 解析三段上下班，缺失的来源位置不补造节点。
     *
     * @param source 来源行
     * @param businessDate 业务日期
     * @return 来源节点
     */
    private List<HrAttImportNodeData> dailyNodes(HrAttDingTalkDailyExcelVo source, Date businessDate) {
        String[] actual = {source.getActualOnTimeText(), source.getActualOffTimeText(),
                source.getActualOn2TimeText(), source.getActualOff2TimeText(),
                source.getActualOn3TimeText(), source.getActualOff3TimeText()};
        String[] results = {source.getOnResultText(), source.getOffResultText(), source.getOn2ResultText(),
                source.getOff2ResultText(), source.getOn3ResultText(), source.getOff3ResultText()};
        List<HrAttImportNodeData> nodes = new ArrayList<>();
        List<Date> schedule = parseSupport.parseScheduledTimes(businessDate, source.getShiftText());
        int lastSourceSegment = 0;
        for (int index = 0; index < 6; index++) {
            if (!parseSupport.emptyCell(actual[index]) || !parseSupport.emptyCell(results[index])) {
                lastSourceSegment = index / 2 + 1;
            }
        }
        boolean matchedShape = lastSourceSegment <= schedule.size() / 2;
        boolean hasApplications = source.getApplicationText() != null && !source.getApplicationText().isBlank();
        Date previous = null;
        for (int index = 0; index < 6; index++) {
            Date planned = index < schedule.size() ? schedule.get(index) : null;
            Date basis = planned != null ? planned : previous != null ? previous : businessDate;
            // “次日”相对业务日，不能以已顺延的计划时间或上一节点为基准，否则跨夜班次会多加一天。
            Date time = parseSupport.combineDateTime(parseSupport.nextDayText(actual[index]) ? businessDate : basis,
                    actual[index]);
            if (parseSupport.parseDate(actual[index]) == null && time != null && previous != null && time.before(previous)) {
                time = parseSupport.adjustOvernight(previous, time);
            }
            Integer result = parseSupport.nodeResult(results[index], index % 2 == 0);
            Integer exemptType = parseSupport.nodeExemptType(results[index]);
            if (time == null && result == null && exemptType == null && planned == null) {
                continue;
            }
            HrAttImportNodeData node = new HrAttImportNodeData();
            node.setSegmentNo(index / 2 + 1);
            node.setDirection(index % 2 + 1);
            node.setShiftScheduledTime(matchedShape ? planned : null);
            node.setScheduledTime(matchedShape && !hasApplications ? planned : null);
            node.setActualTime(time);
            node.setResult(result);
            node.setExemptType(exemptType);
            nodes.add(node);
            previous = time == null ? previous : time;
        }
        return nodes;
    }

    /**
     * 创建钉钉审批来源行解析结果。
     *
     * @param source 来源行
     * @param fallbackRowNo 兜底行号
     * @param employeeName 发起人姓名
     * @param jobNumber 发起人工号
     * @return 解析结果
     */
    private HrAttImportParseResultDto createApprovalResult(RowIndex source,
                                                            int fallbackRowNo, String employeeName,
                                                            String jobNumber) {
        return parseSupport.createResult(parseSupport.rowNo(source, fallbackRowNo), employeeName, jobNumber, source);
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
