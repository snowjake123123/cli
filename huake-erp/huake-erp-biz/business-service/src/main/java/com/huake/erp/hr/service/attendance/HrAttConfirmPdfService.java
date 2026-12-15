package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.api.feign.RemoteSysFileService;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshot;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshotDay;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmCertRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmEvidenceRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmRevisionRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.events.PdfDocumentEvent;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Div;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.property.TextAlignment;
import com.itextpdf.layout.property.UnitValue;
import com.itextpdf.layout.property.VerticalAlignment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.MISSING;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.confirmType;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.fact;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.format;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.hours;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.text;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.time;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.travel;
import static com.huake.erp.hr.service.attendance.HrAttConfirmExportFormat.work;

/**
 * 指定发送版本的单个确认凭证PDF，历史内容不随重发变化。
 *
 * @author sunxk
 * @since 2026-10-18
 */
@Service
public class HrAttConfirmPdfService {
    private static final float MM = 72 / 25.4f;
    private static final String FIXED_NOTE = "本凭证由久火 ERP 根据发送快照与确认记录生成，不包含精确位置、设备标识、照片或审批附件。";
    @Resource
    private HrAttConfirmMapper confirmMapper;
    @Resource
    private HrAttConfirmService confirmService;
    @Resource
    private RemoteSysFileService remoteSysFileService;

    /**
     * 当前组织和人员权限鉴权后下载，失败时不返回半个PDF。
     */
    public void download(Long certId, HttpServletResponse response) {
        if (!JHLongUtil.isNotNullOrZero(certId)) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmPageReqVo request = new HrAttConfirmPageReqVo();
        confirmService.preparePageReq(request);
        HrAttConfirmCertRespVo cert = confirmMapper.selectAdminCert(certId, request);
        if (cert == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmSnapshot snapshot = confirmMapper.selectSnapshotById(cert.getSnapshotId(), request.getOrgId());
        if (snapshot == null || !Objects.equals(snapshot.getConfirmEmployeeId(), cert.getConfirmEmployeeId())
                || !Objects.equals(snapshot.getSendTimes(), cert.getSendTimes())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmEvidenceRespVo evidence = confirmService.certificateEvidence(cert, snapshot, simpleUser);
        byte[] signature = signature(cert, evidence);
        Date generated = new Date();
        byte[] pdf = render(cert, snapshot, signature, generated, request);
        // 生成较长PDF后再次校验，权限收回不继续返回已生成内容。
        confirmService.preparePageReq(request);
        HrAttConfirmCertRespVo current = confirmMapper.selectAdminCert(certId, request);
        if (current == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        if (!Objects.equals(current.getCertStatus(), cert.getCertStatus())) {
            pdf = render(current, snapshot, signature, generated, request);
        }
        String name = cert.getEmployeeName() + "-" + text(cert.getEmployeeNo()) + "-" + cert.getStatMonth().replace("-", "")
                + "-考勤确认凭证-第" + cert.getSendTimes() + "次.pdf";
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + URLEncoder.encode(name.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_"), StandardCharsets.UTF_8).replace("+", "%20"));
        response.setContentLength(pdf.length);
        try {
            response.getOutputStream().write(pdf);
        } catch (IOException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_EXPORT_FAILED, exception);
        }
    }

    /**
     * 引用已留存但读不到/摘要不符时明确失败，禁止替换最新签名或伪装未签名。
     */
    private byte[] signature(HrAttConfirmCertRespVo cert, HrAttConfirmEvidenceRespVo evidence) {
        if (Objects.equals(cert.getConfirmType(), 2) || !Objects.equals(cert.getSignatureFlag(), 1)) {
            return null;
        }
        try {
            if (evidence.getSignaturePath() == null || evidence.getSignaturePath().isBlank()) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_SIGNATURE_READ_FAILED);
            }
            BaseResult<byte[]> result = remoteSysFileService.getFileInputStream(evidence.getSignaturePath());
            byte[] bytes = result == null || !result.isSuccess() ? null : result.getData();
            if (bytes == null || bytes.length == 0 || evidence.getSignatureFileMd5() != null
                    && !evidence.getSignatureFileMd5().equalsIgnoreCase(DigestUtils.md5DigestAsHex(bytes))) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_SIGNATURE_READ_FAILED);
            }
            ImageDataFactory.create(bytes);
            return bytes;
        } catch (RuntimeException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_SIGNATURE_READ_FAILED, exception);
        }
    }

    /**
     * 模板六部分自然分页，中文字体强制嵌入，不依赖部署机器字体。
     */
    private byte[] render(HrAttConfirmCertRespVo cert, HrAttConfirmSnapshot snapshot,
                          byte[] signature, Date generated, HrAttConfirmPageReqVo request) {
        try (InputStream fontStream = new ClassPathResource("fonts/attendance/JiuFireAttendanceSans-Regular.ttf").getInputStream();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            // 使用静态TrueType轮廓，避免CFF OTF在部分PDF阅读器中无法绘制中文。
            PdfFont font = PdfFontFactory.createFont(fontStream.readAllBytes(), PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.FORCE_EMBEDDED);
            PdfDocument pdf = new PdfDocument(new PdfWriter(output));
            pdf.addEventHandler(PdfDocumentEvent.END_PAGE, new HrAttConfirmPdfPageHandler(font, historical(cert.getCertNo()), time(generated), Objects.equals(cert.getCertStatus(), 2)));
            try (Document document = new Document(pdf, PageSize.A4)) {
                document.setMargins(16 * MM, 20 * MM, 18 * MM, 20 * MM);
                document.setFont(font).setFontSize(9);
                document.add(new Paragraph("考勤确认凭证").setFontSize(16).setTextAlignment(TextAlignment.CENTER));
                boolean invalid = Objects.equals(cert.getCertStatus(), 2);
                if (invalid) {
                    Table notice = table(1, 4).setKeepTogether(true).setBackgroundColor(new DeviceRgb(253, 237, 237));
                    SolidBorder border = new SolidBorder(new DeviceRgb(210, 210, 210), 0.6f);
                    notice.addCell(cell("本凭证已失效").setVerticalAlignment(VerticalAlignment.MIDDLE).setBorder(border));
                    notice.addCell(cell("失效原因：" + historical(HrAttConfirmExportService.invalidReason(cert.getInvalidReason()))
                            + "\n失效触发：" + trigger(cert) + "\n失效时间：" + historyTime(cert.getInvalidTime())).setBorder(border));
                    document.add(notice);
                }
                document.add(title("一、基本信息"));
                Table basic = table(1, 2, 1, 2);
                pairs(basic, "凭证编号", historical(cert.getCertNo()), "凭证状态", invalid ? "已失效" : "有效",
                        "姓名", cert.getEmployeeName(), "工号", cert.getEmployeeNo(), "部门", cert.getDeptName(), "组织", historical(snapshot.getOrgName()),
                        "确认单名称", snapshot.getConfirmName() == null ? cert.getConfirmName() : snapshot.getConfirmName(), "考勤月份", cert.getStatMonth(),
                        "数据截止时间", historyTime(snapshot.getDataDeadline()), "发送次数", "第 " + cert.getSendTimes() + " 次",
                        "发送状态", invalid ? "已撤回" : "已发送", "确认状态", "已确认", "发送时间", historyTime(snapshot.getCreateTime()), "确认方式", confirmType(cert.getConfirmType()),
                        "计划自动确认时间", planned(cert, snapshot, request), "实际确认时间", historyTime(cert.getConfirmTime()));
                document.add(basic);
                List<HrAttConfirmSnapshotDay> snapshotDays = confirmService.certificateDays(snapshot);
                document.add(title("二、确认指标"));
                document.add(metricsTable(snapshot, snapshotDays));
                document.add(title("三、逐日摘要"));
                document.add(daysTable(snapshot, snapshotDays));
                document.add(title("四、修订摘要"));
                List<HrAttConfirmRevisionRespVo> revisions = confirmMapper.selectSnapshotRevisions(snapshot.getId(), request.getOrgId());
                confirmService.formatRevisions(revisions);
                if (revisions.isEmpty()) {
                    document.add(new Paragraph("本次发送无人工修订"));
                } else {
                    Table revision = table(1.2f, 1.3f, 1, 1, 2, 2);
                    headers(revision, "日期", "项目", "系统值", "修订值", "修订说明", "修订人 / 时间");
                    for (HrAttConfirmRevisionRespVo item : revisions) {
                        row(revision, item.getBizDate() == null ? "月度汇总" : format(item.getBizDate(), "yyyy-MM-dd"),
                                historical(item.getItemName()), text(item.getOldValue()) + (item.getUnit() == null ? "" : " 小时"), text(item.getNewValue()) + (item.getUnit() == null ? "" : " 小时"),
                                historical(item.getRevisionReason()), historical(item.getOperatorName()) + " / " + historyTime(item.getCreateTime()));
                    }
                    document.add(revision);
                }
                Div signing = new Div().setKeepTogether(true);
                signing.add(title("五、确认声明与签名"));
                boolean automatic = Objects.equals(cert.getConfirmType(), 2);
                YearMonth month = YearMonth.parse(cert.getStatMonth());
                signing.add(new Paragraph(automatic ? "本凭证依据系统自动确认规则生成，确认方式为系统自动确认。"
                        : "本人已阅读并核对 " + month.getYear() + " 年 " + month.getMonthValue() + " 月考勤确认单的全部内容，确认上述考勤数据无误。"));
                signing.add(new Paragraph("确认人：" + cert.getEmployeeName() + "（" + text(cert.getEmployeeNo()) + "）"));
                if (signature != null) {
                    // 固定签名区域内等比例容纳确认时的签名，不拉伸、不裁剪，也不改取当前签名。
                    signing.add(new Div().setWidth(60 * MM).setHeight(25 * MM).setPadding(0).setMargin(0).setKeepTogether(true)
                            .add(new Image(ImageDataFactory.create(signature)).scaleToFit(60 * MM, 25 * MM).setMargins(0, 0, 0, 0)));
                    signing.add(new Paragraph("签名版本：" + historical(cert.getSignatureVersion()) + "（" + historyTime(cert.getSignatureSavedTime()) + "）"));
                } else {
                    signing.add(new Paragraph(automatic ? "系统自动确认，不调取本人签名" : "未调取本人签名"));
                    signing.add(new Paragraph("签名版本：—"));
                }
                signing.add(new Paragraph("确认时间：" + historyTime(cert.getConfirmTime())));
                document.add(signing);
                document.add(title("六、撤回与失效信息"));
                Table withdrawal = table(1, 5);
                pairs(withdrawal, "撤回类型", invalid ? cert.getWithdrawType() == null ? MISSING : Objects.equals(cert.getWithdrawType(), 2) ? "系统自动撤回" : "管理员撤回" : "—",
                        "撤回时间", invalid ? historyTime(cert.getInvalidTime()) : "—", "撤回原因", invalid ? historical(HrAttConfirmExportService.invalidReason(cert.getInvalidReason())) : "—",
                        "撤回触发", invalid ? trigger(cert) : "—");
                document.add(withdrawal);
                document.add(new Paragraph(FIXED_NOTE).setFontSize(7).setFontColor(ColorConstants.DARK_GRAY));
            }
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_EXPORT_FAILED, exception);
        }
    }

    /**
     * 按该发送快照展示固定指标，请假使用修订后的次数和时长。
     */
    private Table metricsTable(HrAttConfirmSnapshot snapshot, List<HrAttConfirmSnapshotDay> snapshotDays) {
        Table table = table(1.3f, 1.7f, 1.3f, 1.7f);
        headers(table, "指标", "数值", "指标", "数值");
        pairs(table, "应出勤天数", fact(snapshot.getNeedAttendDays()) + " 天", "实际出勤天数", fact(snapshot.getActualAttendDays()) + " 天",
                "平均工时", work(snapshot.getAvgWorkMinutes()), "加班时长", hours(snapshot.getOvertimeMinutes()) + " 小时",
                "迟到", fact(snapshot.getLateCount()) + " 次", "严重迟到", fact(snapshot.getSevereLateCount()) + " 次",
                "旷工迟到", fact(snapshot.getAbsentLateCount()) + " 次", "早退", fact(snapshot.getEarlyLeaveCount()) + " 次",
                "缺卡", fact(snapshot.getMissingCount()) + " 次", "补卡次数", fact(snapshot.getPatchCount()) + " 次");
        String leaveHours = confirmService.snapshotLeaveHours(snapshotDays).stripTrailingZeros().toPlainString();
        pairs(table, "请假", fact(snapshot.getLeaveApplyCount()) + " 次 / " + leaveHours + " 小时",
                "外出", fact(snapshot.getOutApplyCount()) + " 次 / " + hours(snapshot.getOutMinutes()) + " 小时");
        table.addCell(cell("出差"));
        table.addCell(cell(fact(snapshot.getTravelApplyCount()) + " 次 / " + travel(snapshot.getTravelHalfDays()) + " 天", 3));
        return table;
    }

    /**
     * 整月每日一行；不存在的历史日不能推断为休息或正常。
     */
    private Table daysTable(HrAttConfirmSnapshot snapshot, List<HrAttConfirmSnapshotDay> snapshotDays) {
        Map<String, HrAttConfirmSnapshotDay> days = new LinkedHashMap<>();
        for (HrAttConfirmSnapshotDay day : snapshotDays) {
            days.put(format(day.getBizDate(), "yyyy-MM-dd"), day);
        }
        Table table = table(1.2f, 0.5f, 1.7f, 2.3f, 1.1f, 1.7f);
        headers(table, "日期", "星期", "班次", "打卡结果", "考勤状态", "请假/外出/出差/加班");
        YearMonth month = YearMonth.parse(snapshot.getStatMonth());
        for (int index = 1; index <= month.lengthOfMonth(); index++) {
            LocalDate date = month.atDay(index);
            HrAttConfirmSnapshotDay day = days.get(date.toString());
            String week = "一二三四五六日".substring(date.getDayOfWeek().getValue() - 1, date.getDayOfWeek().getValue());
            if (day == null) {
                row(table, date.toString(), week, "--", "--", "—", "");
                continue;
            }
            String shift = day.getShiftName() == null || day.getShiftName().isBlank()
                    ? Objects.equals(day.getDateType(), 2) ? "休息" : Objects.equals(day.getDateType(), 3) ? "节假日" : "--"
                    : day.getShiftName();
            // 只追加已留存的原生计划时间，空班次统一显示--，不重复追加缺失占位。
            if (!Objects.equals(day.getSource(), 2) && day.getShiftScheduledText() != null
                    && !day.getShiftScheduledText().isBlank()) {
                shift += "\n" + day.getShiftScheduledText();
            }
            row(table, date.toString(), week, shift, punches(day), status(day), business(day));
        }
        return table;
    }

    /**
     * 仅展示当天快照留存的业务，不为没有申请的类型填充0时长。
     */
    private String business(HrAttConfirmSnapshotDay day) {
        List<String> values = new ArrayList<>();
        if (Objects.equals(day.getDayStatus(), 1) || day.getLeaveMinutes() != null && day.getLeaveMinutes() > 0) {
            values.add("请假 " + hours(day.getLeaveMinutes()) + " 小时");
        }
        if (Objects.equals(day.getDayStatus(), 2) || day.getOutMinutes() != null && day.getOutMinutes() > 0) {
            values.add("外出 " + hours(day.getOutMinutes()) + " 小时");
        }
        if (Objects.equals(day.getDayStatus(), 3) || day.getTravelHalfDays() != null && day.getTravelHalfDays() > 0
                || day.getTravelMinutes() != null && day.getTravelMinutes() > 0) {
            values.add("出差 " + travel(day.getTravelHalfDays()) + " 天");
        }
        if (day.getOvertimeMinutes() != null && day.getOvertimeMinutes() > 0) {
            values.add("加班 " + hours(day.getOvertimeMinutes()) + " 小时");
        }
        return String.join("\n", values);
    }

    /**
     * 按应打顺序展示实际打卡，格式与凭证模板一致；无须打卡且无记录时不显示空节点。
     */
    private String punches(HrAttConfirmSnapshotDay day) {
        if (day.getPunchNodesJson() == null || day.getPunchNodesJson().isBlank()) {
            List<String> old = new ArrayList<>();
            List<Date> times = Arrays.asList(day.getOn1ActualTime(), day.getOff1ActualTime(), day.getOn2ActualTime(), day.getOff2ActualTime(), day.getOn3ActualTime(), day.getOff3ActualTime());
            for (int i = 0; i < times.size(); i += 2) {
                if (times.get(i) != null || times.get(i + 1) != null) {
                    old.add("上班 " + (times.get(i) == null ? "--" : format(times.get(i), "HH:mm"))
                            + " / 下班 " + (times.get(i + 1) == null ? "--" : format(times.get(i + 1), "HH:mm")));
                }
            }
            return old.isEmpty() ? "--" : String.join(" / ", old);
        }
        List<JSONObject> nodes = JSON.parseArray(day.getPunchNodesJson(), JSONObject.class);
        nodes.sort(Comparator.comparing(node -> text(node.getString("scheduled")) + text(node.getInteger("direction"))));
        List<String> values = new ArrayList<>();
        for (JSONObject node : nodes) {
            String actual = node.getString("actual");
            if ((actual == null || actual.isBlank())
                    && (Objects.equals(node.getInteger("exempt"), 1) || Objects.equals(node.getInteger("result"), 7))) {
                continue;
            }
            values.add((Objects.equals(node.getInteger("direction"), 1) ? "上班 " : "下班 ") + punchTime(actual));
        }
        return values.isEmpty() ? "--" : String.join(" / ", values);
    }

    /**
     * 节点冻结的是本地日期时间文本，仅显示时分，不重新解释时区。
     */
    private String punchTime(String value) {
        return value == null || value.isBlank() ? "--" : value.replaceFirst("^\\d{4}-\\d{2}-\\d{2}[ T]", "")
                .replaceFirst("^(\\d{2}:\\d{2}).*", "$1");
    }

    /**
     * PDF用凭证编号标识触发记录，原始触发来源保留用于审计，不展示内部人员或事件ID。
     */
    private String trigger(HrAttConfirmCertRespVo cert) {
        String source = historical(cert.getInvalidSource()).replaceFirst("[（(]\\d+[）)]\\s*$", "")
                .replaceFirst("[；;]\\s*事件号[：:]\\s*\\d+", "");
        return source + "（凭证编号：" + historical(cert.getCertNo()) + "）";
    }

    /**
     * 日期属性与业务状态并列，节假日名称只用冻结值；缺失提示不混入考勤状态。
     */
    private String status(HrAttConfirmSnapshotDay day) {
        String state = switch (day.getDayStatus() == null ? 0 : day.getDayStatus()) {
            case 1 -> "请假";
            case 2 -> "外出";
            case 3 -> "出差";
            case 4 -> "正常";
            case 5 -> "异常";
            default -> "";
        };
        List<String> states = new ArrayList<>();
        if (Objects.equals(day.getDateType(), 3)) {
            String holidayName = day.getHolidayName();
            states.add(holidayName == null || holidayName.isBlank() ? "节假日" : "节假日（" + holidayName + "）");
        } else if (Objects.equals(day.getDateType(), 2)) {
            states.add("休息日");
        }
        if (!state.isEmpty()) {
            states.add(state);
        }
        if (day.getLateCount() != null && day.getLateCount() > 0) {
            states.add("迟到");
        }
        if (day.getSevereLateCount() != null && day.getSevereLateCount() > 0) {
            states.add("严重迟到");
        }
        if (day.getAbsentLateCount() != null && day.getAbsentLateCount() > 0) {
            states.add("旷工迟到");
        }
        if (day.getEarlyLeaveCount() != null && day.getEarlyLeaveCount() > 0) {
            states.add("早退");
        }
        if (day.getMissingCount() != null && day.getMissingCount() > 0) {
            states.add("缺卡");
        }
        return states.isEmpty() ? "—" : String.join("\n", states);
    }

    /**
     * 优先取本发送版本留存的计划时间，人员行补充须对应同一快照，防止套用重发时间。
     */
    private String planned(HrAttConfirmCertRespVo cert, HrAttConfirmSnapshot snapshot, HrAttConfirmPageReqVo request) {
        Date planned = snapshot.getPlanAutoConfirmTime() == null ? cert.getPlanAutoConfirmTime() : snapshot.getPlanAutoConfirmTime();
        if (planned != null) {
            return time(planned);
        }
        HrAttConfirmEmployee employee = confirmMapper.selectEmployee(cert.getConfirmEmployeeId(), request.getOrgId(), request);
        if (employee != null && Objects.equals(employee.getCurrentSnapshotId(), snapshot.getId())
                && Objects.equals(employee.getSendTimes(), snapshot.getSendTimes())) {
            if (employee.getPlanAutoConfirmTime() != null) {
                return time(employee.getPlanAutoConfirmTime());
            }
            if (Objects.equals(employee.getAutoConfirmFlag(), 0)) {
                return "未开启自动确认";
            }
            return MISSING;
        }
        return snapshot.getExportEvidenceVersion() == null ? MISSING : "未开启自动确认";
    }

    /**
     * 小标题与随后内容保持同页。
     */
    private Paragraph title(String text) {
        return new Paragraph(text).setFontSize(11).setMarginTop(9).setMarginBottom(4).setKeepWithNext(true);
    }

    /**
     * iText官方Table.addHeaderCell用于跨页重复表头。
     */
    private Table table(float... widths) {
        return new Table(UnitValue.createPercentArray(widths)).useAllAvailableWidth().setFontSize(9);
    }

    /**
     * 单元格整块保留，防止日期及逐日行拆到两页。
     */
    private Cell cell(String value) {
        return cell(value, 1);
    }

    private Cell cell(String value, int colspan) {
        return new Cell(1, colspan).add(new Paragraph(text(value)).setMargin(0)).setPadding(4).setKeepTogether(true);
    }

    /**
     * 重复表头使用模板浅灰底色。
     */
    private void headers(Table table, String... labels) {
        for (String label : labels) {
            table.addHeaderCell(cell(label).setBackgroundColor(new DeviceRgb(242, 242, 242)));
        }
    }

    /**
     * 添加一条模板记录。
     */
    private void row(Table table, String... values) {
        for (String value : values) {
            table.addCell(cell(value));
        }
    }

    /**
     * 基本信息及指标都按标签、值顺序填入。
     */
    private void pairs(Table table, String... values) {
        row(table, values);
    }

    /**
     * 空历史文本明确标识缺失。
     */
    private String historical(String value) {
        return value == null || value.isBlank() ? MISSING : value;
    }

    /**
     * 历史时间统一精确到秒。
     */
    private String historyTime(Date value) {
        return value == null ? MISSING : time(value);
    }
}
