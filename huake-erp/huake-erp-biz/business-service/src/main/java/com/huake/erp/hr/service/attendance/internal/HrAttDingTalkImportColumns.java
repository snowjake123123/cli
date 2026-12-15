package com.huake.erp.hr.service.attendance.internal;

import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkDailyExcelVo;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkLeaveExcelVo;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkOvertimeExcelVo;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkTravelExcelVo;
import com.huake.erp.hr.vo.excel.attendance.dingtalk.HrAttDingTalkOutExcelVo;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 钉钉五类导入的唯一必需列定义，不依赖模板或固定列号。
 *
 * @author lwk
 * @since 2026-11-04
 */
@Component
@Slf4j
public final class HrAttDingTalkImportColumns {
    private static final Map<Class<? extends RowIndex>, HrAttImportTypeEnum> TYPES = Map.of(
            HrAttDingTalkDailyExcelVo.class, HrAttImportTypeEnum.DAILY,
            HrAttDingTalkLeaveExcelVo.class, HrAttImportTypeEnum.LEAVE,
            HrAttDingTalkOvertimeExcelVo.class, HrAttImportTypeEnum.OVERTIME,
            HrAttDingTalkTravelExcelVo.class, HrAttImportTypeEnum.TRAVEL,
            HrAttDingTalkOutExcelVo.class, HrAttImportTypeEnum.OUT);
    private static final Map<Class<? extends RowIndex>, Map<String, String>> COLUMNS = Map.ofEntries(
            Map.entry(HrAttDingTalkDailyExcelVo.class, columns(
                    "姓名", "employeeName",
                    "工号", "jobNumber",
                    "日期", "attendanceDateText",
                    "班次", "shiftText",
                    "上班1打卡时间", "actualOnTimeText",
                    "上班1打卡结果", "onResultText",
                    "下班1打卡时间", "actualOffTimeText",
                    "下班1打卡结果", "offResultText",
                    "上班2打卡时间", "actualOn2TimeText",
                    "上班2打卡结果", "on2ResultText",
                    "下班2打卡时间", "actualOff2TimeText",
                    "下班2打卡结果", "off2ResultText",
                    "上班3打卡时间", "actualOn3TimeText",
                    "上班3打卡结果", "on3ResultText",
                    "下班3打卡时间", "actualOff3TimeText",
                    "下班3打卡结果", "off3ResultText",
                    "关联的审批单", "applicationText",
                    "休息天数", "restDaysText",
                    "出勤天数", "attendanceDaysText",
                    "工作时长", "workDurationText",
                    "迟到时长", "lateDurationText",
                    "早退时长", "earlyDurationText",
                    "出差时长", "travelDurationText",
                    "外出时长", "outDurationText",
                    "加班总时长", "overtimeDurationText")),
            Map.entry(HrAttDingTalkLeaveExcelVo.class, columns(
                    "审批编号", "businessCode",
                    "发起时间", "submittedTimeText",
                    "完成时间", "completedTimeText",
                    "审批结果", "approvalResult",
                    "审批状态", "approvalStatus",
                    "发起人工号", "jobNumber",
                    "发起人姓名", "employeeName",
                    "请假类型", "leaveTypeName",
                    "开始时间", "startTimeText",
                    "结束时间", "endTimeText",
                    "时长", "durationText",
                    "请假事由", "reason")),
            Map.entry(HrAttDingTalkOvertimeExcelVo.class, columns(
                    "审批编号", "businessCode",
                    "发起时间", "submittedTimeText",
                    "完成时间", "completedTimeText",
                    "审批结果", "approvalResult",
                    "审批状态", "approvalStatus",
                    "发起人工号", "jobNumber",
                    "发起人姓名", "employeeName",
                    "加班类型", "overtimeTypeName",
                    "开始时间", "startTimeText",
                    "结束时间", "endTimeText",
                    "时长", "durationText",
                    "加班补偿", "settleTypeName",
                    "加班原因", "reason")),
            Map.entry(HrAttDingTalkTravelExcelVo.class, columns(
                    "审批编号", "businessCode",
                    "发起时间", "submittedTimeText",
                    "完成时间", "completedTimeText",
                    "审批结果", "approvalResult",
                    "审批状态", "approvalStatus",
                    "发起人工号", "jobNumber",
                    "发起人姓名", "employeeName",
                    "出差事由", "reason",
                    "出发城市", "departureCity",
                    "目的城市", "destinationCity",
                    "开始时间", "startTimeText",
                    "结束时间", "endTimeText",
                    "时长", "durationText",
                    "出差天数", "totalDaysText",
                    "交通工具", "transportName",
                    "单程往返", "tripModeName")),
            Map.entry(HrAttDingTalkOutExcelVo.class, columns(
                    "审批编号", "businessCode",
                    "发起时间", "submittedTimeText",
                    "完成时间", "completedTimeText",
                    "审批结果", "approvalResult",
                    "审批状态", "approvalStatus",
                    "发起人工号", "jobNumber",
                    "发起人姓名", "employeeName",
                    "外出类型", "outTypeName",
                    "开始时间", "startTimeText",
                    "结束时间", "endTimeText",
                    "时长", "durationText",
                    "外出事由", "reason")));
    private static final Map<Class<? extends RowIndex>, Map<String, Field>> FIELDS = COLUMNS.entrySet().stream()
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> bind(entry.getKey(), entry.getValue())));

    /**
     * 由Spring在启动时初始化列定义和字段缓存，配置不一致时立即失败。
     */
    public HrAttDingTalkImportColumns() {
        log.debug("钉钉导入必需列元数据初始化完成，types={}", FIELDS.size());
    }

    /**
     * 取得缺列提示使用的现有考勤类型名称。
     *
     * @param rowType 来源行类型
     * @return 类型名称
     */
    public static String typeName(Class<? extends RowIndex> rowType) {
        return TYPES.get(rowType).getName();
    }

    /**
     * 取得已校验并缓存的列名与字段元数据。
     *
     * @param rowType 来源行类型
     * @return 必需列与可写字段
     */
    public static Map<String, Field> fields(Class<? extends RowIndex> rowType) {
        Map<String, Field> fields = FIELDS.get(rowType);
        if (fields == null) {
            throw new IllegalArgumentException("未定义的钉钉导入类型：" + rowType.getSimpleName());
        }
        return fields;
    }

    /**
     * 复用必需列定义，将报告中的原始字段名显示为来源中文列名。
     *
     * @param type 导入数据类型
     * @return 按来源顺序排列的列名与属性名
     */
    public static Map<String, String> columns(HrAttImportTypeEnum type) {
        return TYPES.entrySet().stream().filter(entry -> entry.getValue() == type)
                .findFirst().map(entry -> COLUMNS.get(entry.getKey())).orElse(Map.of());
    }

    /**
     * 仅忽略表头排版空白及字母大小写，保持业务列名完整匹配。
     *
     * @param text 来源表头
     * @return 归一化表头
     */
    public static String normalize(String text) {
        return text.replaceAll("[\\s\\u00a0\\u3000]", "").toLowerCase(Locale.ROOT);
    }

    private static Map<String, String> columns(String... pairs) {
        Map<String, String> columns = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            columns.put(pairs[index], pairs[index + 1]);
        }
        return Collections.unmodifiableMap(columns);
    }

    private static Map<String, Field> bind(Class<? extends RowIndex> rowType, Map<String, String> columns) {
        Map<String, Field> fields = new LinkedHashMap<>();
        columns.forEach((label, name) -> {
            try {
                Field field = rowType.getDeclaredField(name);
                if (field.getType() != String.class) {
                    throw new IllegalStateException("钉钉来源字段必须为文本：" + name);
                }
                field.setAccessible(true);
                fields.put(label, field);
            } catch (NoSuchFieldException exception) {
                throw new IllegalStateException("钉钉列定义与来源模型不一致：" + name, exception);
            }
        });
        return Collections.unmodifiableMap(fields);
    }
}
