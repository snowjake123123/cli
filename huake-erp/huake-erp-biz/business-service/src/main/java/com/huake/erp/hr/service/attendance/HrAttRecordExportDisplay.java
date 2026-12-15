package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import com.alibaba.fastjson2.JSONObject;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考勤导出纯展示组装：全部节点分组、人工覆盖及申请快照文本，不访问数据库。
 *
 * @author lwk
 * @since 2026-10-18
 */
@Component
@Slf4j
public class HrAttRecordExportDisplay {
    private static final String EMPTY = "—";
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 生成动态每日列或指定申请Sheet的单层表头。
     * @param content 内容类型1至5
     * @param count 最大展示组数
     * @return 与行数据一一对应的标题
     */
    public List<List<String>> head(int content, int count) {
        List<String> labels = new ArrayList<>();
        if (content == 1) {
            labels.addAll(Arrays.asList(text("headers.1.prefix").split(",")));
            for (int i = 1; i <= count; i++) {
                for (String field : List.of("onTime", "onResult", "offTime", "offResult")) {
                    labels.add(String.format(Locale.ROOT, text("head." + field), i));
                }
            }
            labels.addAll(Arrays.asList(text("headers.1.suffix").split(",")));
        } else {
            labels.addAll(Arrays.asList(text("headers." + content).split(",")));
        }
        return labels.stream().map(List::of).toList();
    }

    /**
     * 实际节点按原段/场景保护单边配对，申请切分后可以超过三组；不据此计算工时。
     * @param nodes 全部有效节点
     * @return 每组上班/下班两个位置，空边保留null
     */
    public List<HrAttDayNode[]> groups(List<HrAttDayNode> nodes) {
        List<HrAttDayNode[]> result = new ArrayList<>();
        List<HrAttDayNode> ordered = ordered(nodes);
        for (HrAttDayNode node : ordered) {
            if (Integer.valueOf(1).equals(node.getNodeDirection())) {
                result.add(new HrAttDayNode[]{node, null});
                continue;
            }
            HrAttDayNode[] open = result.isEmpty() ? null : result.get(result.size() - 1);
            if (open != null && open[0] != null && open[1] == null
                    && Objects.equals(open[0].getSegmentNo(), node.getSegmentNo())
                    && Objects.equals(open[0].getNodeScene(), node.getNodeScene())) {
                open[1] = node;
            } else {
                result.add(new HrAttDayNode[]{null, node});
            }
        }
        return result;
    }

    /**
     * 组装人员日，最终人工展示结果同时用于节点列和日状态语义去重。
     * @param row 已保存日结果
     * @param nodes 全部有效节点
     * @param context 已计算版本配置，外部来源可空
     * @param durations 关联申请整单文本
     * @param count 统一表头组数
     * @param statistics 钉钉每日统计的来源展示数据；原生或来源缺失时为空
     * @return 工作簿行，不改变任何源对象
     */
    public List<Object> day(HrAttDayResult row, List<HrAttDayNode> nodes, HrAttPunchDayContext context,
                            List<Map<String, Object>> durations, int count, JSONObject statistics) {
        // 1. 仅使用同一已计算版本的节点，人工值在内存中覆盖对应基础端点。
        verifyRevision(row, nodes, context);
        Map<Long, Integer> adjusted = adjustments(row, nodes);
        List<HrAttDayNode[]> pairs = groups(nodes);
        List<Object> result = new ArrayList<>(List.of(value(row.getEmployeeNo()), value(row.getEmployeeName()),
                value(row.getDeptName()), HrAttBusinessDate.of(row.getAttendanceDate()).toString(), shift(row, context, statistics)));
        Set<Integer> semantics = new LinkedHashSet<>();
        for (int i = 0; i < count; i++) {
            HrAttDayNode[] pair = i < pairs.size() ? pairs.get(i) : new HrAttDayNode[2];
            for (HrAttDayNode node : pair) {
                if (node == null) {
                    result.add(EMPTY);
                    result.add(EMPTY);
                } else {
                    int code = adjusted.getOrDefault(node.getId(), semantic(node));
                    result.add(punchTime(node));
                    result.add(nodeText(node, code));
                }
            }
        }
        // 2. 日结果按计划顺序去重，不按Excel分组顺序重排；正常与中途异常均保留。
        ordered(nodes).forEach(node ->
                semantics.add(adjusted.getOrDefault(node.getId(), semantic(node))));
        String status = semantics.isEmpty() ? Integer.valueOf(6).equals(row.getDayStatus()) ? label(0) : EMPTY
                : semantics.stream().map(this::label).collect(Collectors.joining("、"));
        result.add(workDuration(row.getAttendanceMinutes()));
        result.add(dayDuration(row, durations, 1, statistics));
        result.add(dayDuration(row, durations, 3, statistics));
        result.add(dayDuration(row, durations, 4, statistics));
        result.add(dayDuration(row, durations, 2, statistics));
        result.add(status);
        result.add(source(row.getSource()));
        return result;
    }

    /**
     * 组装四类申请整单，所有时长仅取差异副表保存的durationText。
     * @param row 整单及差异快照投影
     * @param details 本单原始明细
     * @return 固定列顺序的Excel行
     * @throws IllegalStateException 申请类型无效或数据列数与表头不符
     */
    public List<Object> application(Map<String, Object> row, List<Map<String, Object>> details) {
        // 1. 申请主体/时间/时长全部读取保存快照，不重算单据。
        int type = number(row.get("applyType"));
        if (type < 1 || type > 4) {
            throw new IllegalStateException("考勤导出申请类型无效，applyId=" + row.get("applyId"));
        }
        List<Object> result = new ArrayList<>(List.of(value(row.get("billCode")), value(row.get("employeeNo")),
                value(row.get("employeeName")), value(row.get("deptName"))));
        if (type == 1) {
            result.add(value(row.get("leaveTypeName")));
        } else if (type == 2) {
            result.add(value(row.get("outTypeName")));
        }
        result.add(applicationTime(row, details, true));
        result.add(applicationTime(row, details, false));
        if (type == 4) {
            result.add(number(row.get("source")) == 2 && present(row.get("overtimeTypeName"))
                    ? value(row.get("overtimeTypeName")) : option("dateType", row.get("overtimeDateType")));
            result.add(option("calcType", row.get("calcType")));
        }
        result.add(value(row.get("durationText")));
        if (type == 1) {
            result.add(names(details, "name", false));
            result.add(value(row.get("reason")));
            result.add(leaveExtra(row));
        } else if (type == 2) {
            result.add(value(row.get("reason")));
            result.add(details.stream().filter(item -> present(item.get("name")) || present(item.get("address"))).count());
            result.add(details.stream().filter(item -> present(item.get("objectId")) || present(item.get("objectName"))).count());
        } else if (type == 3) {
            result.add(details.stream().filter(item -> "segment".equals(item.get("kind"))).count());
            result.add(names(details, "segment", true));
            result.add(value(row.get("reason")));
            result.add(names(details, "object", false));
            result.add(names(details, "companion", false));
        } else {
            result.add(option("settleType", row.get("settleType")));
            result.add(value(row.get("reason")));
        }
        // 2. 统一状态、审批时刻与来源，明细仅参与展示，不放大单据行。
        result.add(text("approved"));
        result.add(formatDate(row.get("approvedTime"), "yyyy-MM-dd HH:mm:ss"));
        result.add(source(row.get("source")));
        // 不交付列错位的文件；异常在临时文件生成阶段抛出，下载响应尚未开始。
        int expectedColumns = type == 3 ? 15 : 14;
        if (result.size() != expectedColumns) {
            throw new IllegalStateException("考勤导出申请列数异常，applyId=" + row.get("applyId"));
        }
        return result;
    }

    /**
     * 按完整业务身份关联日结果和实际节点，不混用同人不同来源或不同业务日。
     * @param row 人员日
     * @return 内存关联键
     */
    public String dayKey(HrAttDayResult row) {
        return row.getUserId() + ":" + row.getEmployeeId() + ":" + row.getSource() + ":" + HrAttBusinessDate.of(row.getAttendanceDate());
    }

    /**
     * 构造与人员日相同的节点内存键。
     * @param node 实际节点
     * @return 内存关联键
     */
    public String dayKey(HrAttDayNode node) {
        return node.getUserId() + ":" + node.getEmployeeId() + ":" + node.getSource() + ":" + HrAttBusinessDate.of(node.getAttendanceDate());
    }

    /**
     * 冻结规则必须与已保存节点修订相符，申请单独导出也不能混用新配置旧结果。
     * @param row 已计算人员日
     * @param nodes 已保存有效节点
     * @param context 已计算版本解析结果
     */
    public void verifyRevision(HrAttDayResult row, List<HrAttDayNode> nodes, HrAttPunchDayContext context) {
        if (!Integer.valueOf(1).equals(row.getSource()) || context == null) {
            return;
        }
        if (nodes.stream().anyMatch(node -> !Objects.equals(node.getGroupVersionId(), context.getGroupVersionId()))
                || row.getGroupVersionId() != null && context.getDayRule() != null
                    && !Objects.equals(row.getDateType(), context.getDayRule().getDateType())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
    }

    private Map<Long, Integer> adjustments(HrAttDayResult row, List<HrAttDayNode> nodes) {
        Map<Long, Integer> result = new HashMap<>();
        for (String prefix : HrAttDaySlotProjector.SLOT_PREFIXES) {
            Integer adjusted = BeanUtil.getProperty(row, prefix + "AdminAdjusted");
            Integer code = BeanUtil.getProperty(row, prefix + "Result");
            Date original = BeanUtil.getProperty(row, prefix + "ScheduledTime");
            if (!Integer.valueOf(1).equals(adjusted) || code == null || original == null) {
                continue;
            }
            int segment = Integer.parseInt(prefix.substring(prefix.length() - 1));
            int direction = prefix.startsWith("on") ? 1 : 2;
            List<HrAttDayNode> matches = nodes.stream().filter(node -> Objects.equals(node.getSegmentNo(), segment)
                    && Objects.equals(node.getNodeDirection(), direction) && node.getShiftScheduledTime() != null
                    && original.getTime() == node.getShiftScheduledTime().getTime()).limit(2).toList();
            if (matches.size() == 1) {
                result.put(matches.get(0).getId(), code);
            }
        }
        return result;
    }

    private List<HrAttDayNode> ordered(List<HrAttDayNode> nodes) {
        if (!nodes.isEmpty() && nodes.stream().allMatch(node -> Integer.valueOf(2).equals(node.getSource()))) {
            return nodes.stream().sorted(Comparator.comparing(HrAttDayNode::getSegmentNo,
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(HrAttDayNode::getNodeDirection)).toList();
        }
        return nodes.stream().sorted(Comparator.comparing(HrAttDayNode::getScheduledTime,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(HrAttDayNode::getNodeDirection, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(HrAttDayNode::getId)).toList();
    }

    private int semantic(HrAttDayNode node) {
        if (Integer.valueOf(1).equals(node.getExemptFlag())) {
            Integer type = node.getExemptType();
            return type != null && type >= 1 && type <= 3 ? type : 0;
        }
        return semantic(node.getNodeResult());
    }

    private String dayDuration(HrAttDayResult row, List<Map<String, Object>> durations, int type, JSONObject statistics) {
        if (!Integer.valueOf(2).equals(row.getSource())) {
            return duration(durations, type);
        }
        String field = switch (type) {
            case 1 -> "leave";
            case 2 -> "out";
            case 3 -> "travel";
            case 4 -> "overtime";
            default -> throw new IllegalArgumentException("无效申请类型");
        };
        JSONObject quantity = statistics == null ? null : statistics.getJSONObject(field);
        return quantity == null ? EMPTY : value(quantity.getString("text"));
    }

    private String shift(HrAttDayResult row, HrAttPunchDayContext context, JSONObject statistics) {
        if (Integer.valueOf(2).equals(row.getSource()) && statistics != null) {
            return value(statistics.getString("shiftText"));
        }
        if (Integer.valueOf(2).equals(row.getDateType()) || Integer.valueOf(3).equals(row.getDateType())) {
            return option("dateType", row.getDateType());
        }
        if (context == null || context.getShiftSnapshot() == null) {
            return EMPTY;
        }
        return context.getShiftSnapshot().getSegments().stream().sorted(Comparator.comparing(segment -> segment.getSegmentNo()))
                .map(segment -> formatDate(segment.getOnTime(), "HH:mm") + "-"
                        + (Integer.valueOf(1).equals(segment.getOffNextDayFlag()) ? text("nextDay") : "")
                        + formatDate(segment.getOffTime(), "HH:mm")).collect(Collectors.joining("；"));
    }

    private String duration(List<Map<String, Object>> rows, int type) {
        Set<Long> ids = new HashSet<>();
        List<String> values = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (number(row.get("applyType")) == type && ids.add(((Number) row.get("applyId")).longValue())) {
                values.add(value(row.get("durationText")));
            }
        }
        return values.isEmpty() ? EMPTY : String.join("、", values);
    }

    private String applicationTime(Map<String, Object> row, List<Map<String, Object>> details, boolean start) {
        int type = number(row.get("applyType"));
        String prefix = start ? "start" : "end";
        if (number(row.get("source")) == 2) {
            // 钉钉时间已按源精度规范化，不能被原生行程的日期/半日字段降级展示。
            return formatDate(row.get(prefix + "Time"), "yyyy-MM-dd HH:mm:ss");
        }
        if (type == 3) {
            List<Map<String, Object>> segments = details.stream().filter(item -> "segment".equals(item.get("kind"))).toList();
            if (!segments.isEmpty()) {
                Map<String, Object> edge = segments.get(start ? 0 : segments.size() - 1);
                return value(edge.get(prefix + "Date")) + " " + option("half", edge.get(prefix + "Half"));
            }
        }
        String pattern = type == 1 && number(row.get("durationUnit")) != 3 ? "yyyy-MM-dd" : "yyyy-MM-dd HH:mm";
        String date = formatDate(row.get(prefix + "Time"), pattern);
        return type == 1 && number(row.get("durationUnit")) == 2 && !EMPTY.equals(date)
                ? date + " " + option("half", row.get(prefix + "Half")) : date;
    }

    private String leaveExtra(Map<String, Object> row) {
        int template = number(row.get("templateType"));
        if (template == 4) {
            return text("extra.pregnancyMonth") + ": " + value(row.get("pregnancyMonth"));
        }
        if (template != 3) {
            return EMPTY;
        }
        List<String> result = new ArrayList<>();
        for (String field : List.of("fertilityStatus", "expectedDeliveryDate", "actualDeliveryDate", "dystociaFlag", "babyCount", "miscarriageFlag")) {
            Object raw = row.get(field);
            String formatted = field.endsWith("Flag") ? raw == null ? EMPTY : option("boolean", raw)
                    : "fertilityStatus".equals(field) ? option("fertility", raw) : value(raw);
            result.add(text("extra." + field) + ": " + formatted);
        }
        return String.join("｜", result);
    }

    private String names(List<Map<String, Object>> rows, String kind, boolean distinct) {
        List<String> values = rows.stream().filter(row -> kind.equals(row.get("kind"))).map(row -> value(row.get("name")))
                .filter(name -> !EMPTY.equals(name)).toList();
        return values.isEmpty() ? EMPTY : String.join("、", distinct ? new LinkedHashSet<>(values) : values);
    }

    private int semantic(Integer nodeResult) {
        if (nodeResult == null) {
            return -1;
        }
        return switch (nodeResult) {
            case 1 -> 9;
            case 2 -> 7;
            case 3 -> 5;
            case 4 -> 4;
            case 5 -> 8;
            case 6 -> 6;
            default -> -1;
        };
    }

    private String nodeText(HrAttDayNode node, int code) {
        Integer minutes = code == 8 ? node.getEarlyMinutes() : code == 4 || code == 5 || code == 7 ? node.getLateMinutes() : null;
        return minutes != null && minutes > 0 && node.getActualTime() != null
                ? String.format(Locale.ROOT, constant("hr.att.record.slot.result.minutes"), label(code), minutes) : label(code);
    }

    private String punchTime(HrAttDayNode node) {
        String time = formatDate(node.getActualTime(), "HH:mm");
        return !EMPTY.equals(time) && Integer.valueOf(2).equals(node.getEvidenceType()) ? time + text("patch") : time;
    }

    private String workDuration(Integer minutes) {
        if (minutes == null || minutes < 0) {
            return EMPTY;
        }
        return minutes % 60 == 0 ? String.format(Locale.ROOT, constant("hr.att.record.duration.hour"), minutes / 60)
                : String.format(Locale.ROOT, constant("hr.att.record.attendance.duration"), minutes / 60, minutes % 60);
    }

    private String label(int code) {
        return code == 0 ? text("noPunch") : code == -1 ? text("unpunched") : constant("hr.att.record.slot.result." + code);
    }

    private String source(Object code) {
        int value = number(code);
        if (value == 2) {
            return text("source.import");
        }
        if (value == 1 || value == 3) {
            return text("source.native");
        }
        if (code != null) {
            log.warn("考勤导出来源无效，source={}", code);
        }
        return EMPTY;
    }

    /**
     * 只为已知枚举值读取资源；未知值留空并告警，避免构造不存在的国际化键。
     *
     * @param field 导出枚举资源分类
     * @param code 已保存的枚举数值，可空
     * @return 国际化名称，缺失或未知时为占位符
     */
    private String option(String field, Object code) {
        if (code == null) {
            return EMPTY;
        }
        int value = number(code);
        boolean valid = switch (field) {
            case "dateType", "calcType" -> value >= 1 && value <= 3;
            case "settleType" -> value >= 1 && value <= 4;
            case "half", "fertility" -> value == 1 || value == 2;
            case "boolean" -> value == 0 || value == 1;
            default -> false;
        };
        if (!valid) {
            log.warn("考勤导出枚举无效，field={}, value={}", field, code);
            return EMPTY;
        }
        return text(field + "." + value);
    }

    private String formatDate(Object raw, String pattern) {
        return raw instanceof Date date ? HrAttBusinessDate.localDateTime(date).format(DateTimeFormatter.ofPattern(pattern)) : EMPTY;
    }

    private boolean present(Object raw) {
        return raw != null && !raw.toString().isBlank() && !"0".equals(raw.toString());
    }

    private String value(Object raw) {
        return raw == null || raw.toString().isBlank() ? EMPTY : raw.toString();
    }

    private int number(Object raw) {
        return raw instanceof Number value ? value.intValue() : -1;
    }

    private String text(String key) {
        return constant("hr.att.record.export." + key);
    }

    private String constant(String key) {
        return i18nConverter.convertConstant(key, UserLocaleContextHolder.getLocale());
    }
}
