package com.huake.erp.hr.service.attendance;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshot;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmLeaveFactDto;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCertExportReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmCertRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmPageRespVo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.METRIC_HEAD;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.METRIC_TAIL;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.MISSING;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.confirmType;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.fact;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.format;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.metrics;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.signature;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.text;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.time;

/**
 * 确认结果三Sheet及独立凭证清单导出，按数据库游标读取全部授权数据。
 *
 * @author sunxk
 * @since 2026-10-18
 */
@Service
public class HrAttConfirmExportService {
    private static final int BATCH_SIZE = 300;
    private static final int MAX_ROWS = 1_048_575;
    private static final String[] DETAIL_HEAD = {"确认单名称", "考勤月份", "姓名", "工号", "部门", "发送次数", "发送状态",
            "确认状态", "确认方式", "发送时间", "计划自动确认时间", "实际确认时间", "是否调取本人签名", "凭证状态", "撤回类型", "撤回原因", "撤回时间"};
    private static final String[] CERT_HEAD = {"凭证编号", "姓名", "工号", "部门", "考勤月份", "确认单名称", "发送次数", "确认方式",
            "本人签名", "确认时间", "凭证状态", "失效原因", "失效时间"};
    @Resource
    private HrAttConfirmMapper confirmMapper;
    @Resource
    private HrAttConfirmService confirmService;

    /**
     * 当前筛选的全部可见确认单合并为一个结果工作簿。
     */
    public void exportList(HrAttConfirmPageReqVo request, HttpServletResponse response) {
        writeExport(request, response);
    }

    /**
     * 单张与多张采用相同三Sheet结构。
     */
    public void exportOne(Long confirmId, HttpServletResponse response) {
        HrAttConfirmPageReqVo request = new HrAttConfirmPageReqVo();
        request.setConfirmId(confirmId);
        writeExport(request, response);
    }

    /**
     * 所选与筛选、权限取交集；只导出清单，不访问签名或生成PDF。
     */
    public void exportCerts(HrAttConfirmCertExportReqVo request, HttpServletResponse response) {
        if (request.getIds() != null && request.getIds().stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id) || id < 0)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        confirmService.preparePageReq(request);
        download(response, "考勤确认凭证清单-" + format(new Date(), "yyyyMMddHHmmss") + ".xlsx");
        try (ExcelWriter writer = excel(response)) {
            WriteSheet sheet = sheet(0, "凭证清单", Arrays.asList(CERT_HEAD), 25, 15, 10, 12, 10, 25, 10, 13, 12, 20, 10, 30, 20);
            writer.write(Collections.emptyList(), sheet);
            Date beforeTime = null;
            Long beforeId = null;
            int count = 0;
            while (true) {
                confirmService.preparePageReq(request);
                List<HrAttConfirmCertRespVo> batch = confirmMapper.selectAdminCertExport(request, beforeTime, beforeId, BATCH_SIZE);
                if (batch.isEmpty()) {
                    break;
                }
                List<List<Object>> rows = new ArrayList<>();
                for (HrAttConfirmCertRespVo cert : batch) {
                    boolean invalid = Objects.equals(cert.getCertStatus(), 2);
                    rows.add(List.of(fact(cert.getCertNo()), text(cert.getEmployeeName()), text(cert.getEmployeeNo()), text(cert.getDeptName()),
                            text(cert.getStatMonth()), text(cert.getConfirmName()), fact(cert.getSendTimes()), confirmType(cert.getConfirmType()),
                            signature(cert.getConfirmType(), cert.getSignatureFlag()), time(cert.getConfirmTime()), invalid ? "已失效" : "有效",
                            invalid ? invalidReason(cert.getInvalidReason()) : "", invalid ? time(cert.getInvalidTime()) : ""));
                }
                count += rows.size();
                checkRows(count);
                writer.write(rows, sheet);
                HrAttConfirmCertRespVo last = batch.get(batch.size() - 1);
                beforeTime = last.getConfirmTime();
                beforeId = last.getId();
            }
        } catch (IOException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_EXPORT_FAILED, exception);
        }
    }

    /**
     * 首批先鉴权，动态表头只来自启用类型和授权发送快照。
     */
    private void writeExport(HrAttConfirmPageReqVo request, HttpServletResponse response) {
        confirmService.preparePageReq(request);
        List<HrAttConfirmPageRespVo> batch = confirmMapper.selectExportPage(request, null, null, BATCH_SIZE);
        if (request.getConfirmId() != null && batch.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        Date generated = new Date();
        String name = batch.size() == 1 ? batch.get(0).getConfirmName() + "-确认结果" : "考勤确认结果";
        download(response, name + "-" + format(generated, "yyyyMMddHHmmss") + ".xlsx");
        List<HrAttConfirmLeaveFactDto> types = confirmMapper.selectExportLeaveTypes(request);
        List<String> metricHead = new ArrayList<>(List.of("确认单名称", "考勤月份", "姓名", "工号", "部门", "发送次数"));
        metricHead.addAll(METRIC_HEAD);
        for (HrAttConfirmLeaveFactDto type : types) {
            String label = text(fact(type.getLeaveTypeName()));
            if (types.stream().filter(item -> Objects.equals(item.getLeaveTypeName(), type.getLeaveTypeName())).count() > 1) {
                label += "（" + type.getLeaveTypeId() + "）";
            }
            metricHead.add(label + "次数");
            metricHead.add(label + "时长");
        }
        metricHead.addAll(METRIC_TAIL);
        try (ExcelWriter writer = excel(response)) {
            WriteSheet details = sheet(0, "确认明细", Arrays.asList(DETAIL_HEAD), 22, 15, 15, 10, 12, 15, 10, 10, 13, 20, 20, 20, 18, 10, 13, 22, 20);
            WriteSheet metricsSheet = sheet(1, "确认指标", metricHead, metricWidths(types.size()));
            WriteSheet notes = sheet(2, "口径说明", List.of("项目", "说明"), 22, 110);
            writer.write(Collections.emptyList(), details);
            writer.write(Collections.emptyList(), metricsSheet);
            SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
            writer.write(List.of(List.of("导出时间", time(generated)), List.of("导出人", text(simpleUser.getRealName())),
                    List.of("权限范围", "当前组织、筛选条件及员工档案数据权限的交集；每批重新校验"),
                    List.of("数据来源", "仅当前发送次数的发送快照；未发送业务指标空白；不使用底稿或最新正式考勤，不重新计算"),
                    List.of("状态含义", "撤回不清除确认事实；已确认凭证撤回后已失效；未确认无凭证；重发只输出当前发送次数"),
                    List.of("假期与单位", "启用假期按考勤设置默认顺序，追加历史类型；同名按类型ID区分。请假日标准取发送快照；平均工时为冻结分钟；加班/外出单位小时，出差单位天，零值为0"),
                    List.of("历史缺失", "历史未留存的字段标注历史未留存，不视为零；从未发送业务指标为空")), notes);
            int count = 0;
            while (!batch.isEmpty()) {
                for (HrAttConfirmPageRespVo confirm : batch) {
                    Long afterId = null;
                    int people = 0;
                    while (true) {
                        confirmService.preparePageReq(request);
                        List<HrAttConfirmEmployee> employees = confirmMapper.selectExportEmployees(request, confirm.getId(), afterId, BATCH_SIZE);
                        if (employees.isEmpty()) {
                            break;
                        }
                        List<List<Object>> detailRows = new ArrayList<>();
                        List<List<Object>> metricRows = new ArrayList<>();
                        for (HrAttConfirmEmployee employee : employees) {
                            // 未发送人员不读取底稿；撤回继续使用本次发送快照。
                            boolean sent = employee.getSendTimes() != null && employee.getSendTimes() > 0;
                            HrAttConfirmSnapshot snapshot = sent && JHLongUtil.isNotNullOrZero(employee.getCurrentSnapshotId())
                                    ? confirmMapper.selectSnapshotById(employee.getCurrentSnapshotId(), request.getOrgId()) : null;
                            if (sent && (snapshot == null || !Objects.equals(snapshot.getConfirmEmployeeId(), employee.getId())
                                    || !Objects.equals(snapshot.getConfirmId(), confirm.getId())
                                    || !Objects.equals(snapshot.getSendTimes(), employee.getSendTimes()))) {
                                throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
                            }
                            HrAttConfirmCertRespVo cert = snapshot == null ? null : confirmMapper.selectExportCurrentCert(snapshot.getId(), request);
                            detailRows.add(detailRow(confirm, employee, snapshot, cert));
                            List<Object> row = new ArrayList<>(List.of(confirm.getConfirmName(), confirm.getStatMonth(), text(employee.getEmployeeName()),
                                    text(employee.getEmployeeNo()), text(employee.getDeptName()), fact(employee.getSendTimes())));
                            row.addAll(metrics(snapshot, types, snapshot == null ? List.of() : confirmMapper.selectSnapshotLeaves(snapshot.getId(), request.getOrgId())));
                            metricRows.add(row);
                        }
                        count += employees.size();
                        people += employees.size();
                        checkRows(count);
                        writer.write(detailRows, details);
                        writer.write(metricRows, metricsSheet);
                        afterId = employees.get(employees.size() - 1).getId();
                    }
                    writer.write(List.of(List.of("确认单及月份", confirm.getConfirmName() + " / " + confirm.getStatMonth() + " / " + people + "人次")), notes);
                }
                HrAttConfirmPageRespVo last = batch.get(batch.size() - 1);
                confirmService.preparePageReq(request);
                batch = confirmMapper.selectExportPage(request, last.getCreateTime(), last.getId(), BATCH_SIZE);
            }
            writer.write(List.of(List.of("导出人数", count + "人次，按确认单＋人员计数，同人跨确认单分别计数")), notes);
        } catch (IOException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_EXPORT_FAILED, exception);
        }
    }

    /**
     * 状态与时间独立展示，不以撤回覆盖确认事实。
     */
    private List<Object> detailRow(HrAttConfirmPageRespVo confirm, HrAttConfirmEmployee employee,
                                   HrAttConfirmSnapshot snapshot, HrAttConfirmCertRespVo cert) {
        boolean confirmed = Objects.equals(employee.getConfirmStatus(), 2);
        boolean withdrawn = Objects.equals(employee.getSendStatus(), 3);
        String signed = !confirmed ? "—" : Objects.equals(employee.getConfirmType(), 2) ? "系统自动确认"
                : Objects.equals(cert == null ? employee.getSignatureFlag() : cert.getSignatureFlag(), 1) ? "是" : "否";
        Date planned = snapshot == null ? null : snapshot.getPlanAutoConfirmTime();
        if (planned == null) {
            planned = cert == null ? employee.getPlanAutoConfirmTime() : cert.getPlanAutoConfirmTime();
        }
        return List.of(text(confirm.getConfirmName()), text(confirm.getStatMonth()), text(employee.getEmployeeName()), text(employee.getEmployeeNo()),
                text(employee.getDeptName()), fact(employee.getSendTimes()), withdrawn ? "已撤回" : Objects.equals(employee.getSendStatus(), 2) ? "已发送" : "未发送",
                confirmed ? "已确认" : "未确认", confirmed ? confirmType(employee.getConfirmType()) : "", time(employee.getSendTime()),
                planned == null ? snapshot != null && snapshot.getExportEvidenceVersion() == null
                        && Objects.equals(employee.getAutoConfirmFlag(), 1) ? MISSING : "—" : time(planned), confirmed ? time(employee.getConfirmTime()) : "", signed,
                cert == null ? "无" : Objects.equals(cert.getCertStatus(), 2) ? "已失效" : "有效",
                withdrawn ? Objects.equals(employee.getWithdrawType(), 2) ? "系统自动撤回" : "管理员撤回" : "",
                withdrawn ? invalidReason(employee.getWithdrawReason()) : "", withdrawn ? time(employee.getWithdrawTime()) : "");
    }

    /**
     * 将旧版系统撤回错误码转成业务原因。
     */
    static String invalidReason(String reason) {
        return Objects.equals(reason, String.valueOf(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED.getCode())) ? "正式考勤数据发生变化" : text(reason);
    }

    /**
     * 文件名统一编码并过滤文件系统保留字符。
     */
    static void download(HttpServletResponse response, String name) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" +
                URLEncoder.encode(name.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_"), StandardCharsets.UTF_8).replace("+", "%20"));
    }

    /**
     * 参考模板灰底黑字表头，输出流由Servlet管理。
     */
    private ExcelWriter excel(HttpServletResponse response) throws IOException {
        WriteCellStyle head = new WriteCellStyle();
        head.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        head.setFillPatternType(FillPatternType.SOLID_FOREGROUND);
        WriteFont font = new WriteFont();
        font.setFontName("微软雅黑");
        font.setBold(true);
        font.setFontHeightInPoints((short) 10);
        head.setWriteFont(font);
        WriteCellStyle content = new WriteCellStyle();
        content.setWrapped(true);
        return EasyExcel.write(response.getOutputStream()).autoCloseStream(false)
                .registerWriteHandler(new HorizontalCellStyleStrategy(head, content)).build();
    }

    /**
     * 固定单行表头、列宽与冻结行。
     */
    private WriteSheet sheet(int index, String name, List<String> names, int... widths) {
        List<List<String>> head = new ArrayList<>();
        names.forEach(item -> head.add(List.of(item)));
        return EasyExcel.writerSheet(index, name).head(head).registerWriteHandler(new HrAttConfirmSheetStyle(widths)).build();
    }

    /**
     * 指标模板列宽及新加的确认单、月份列。
     */
    private int[] metricWidths(int leaveCount) {
        List<Integer> result = new ArrayList<>(List.of(22, 10, 15, 10, 12, 9, 12, 15, 16, 10, 15, 15, 9, 9));
        for (int i = 0; i < leaveCount; i++) {
            result.add(10);
            result.add(14);
        }
        result.addAll(List.of(12, 10, 10, 12, 10, 12));
        return result.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * 明确报错，禁止超过Excel行上限后静默截断。
     */
    private void checkRows(int count) {
        if (count > MAX_ROWS) {
            throw new ServiceException(HrErrorCode.HR_ATT_STAT_EXPORT_OVERFLOW);
        }
    }
}
