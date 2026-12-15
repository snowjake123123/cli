package com.huake.erp.print.doc.hr;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.hr.entity.HrEmployeeOnboardBase;
import com.huake.erp.hr.enums.HrEmployeeOnboardStatusEnum;
import com.huake.erp.hr.service.HrEmployeeOnboardService;
import com.huake.erp.hr.vo.req.HrEmployeeOnboardPageReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeOnboardPageRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeOnboardPrintRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.print.common.PrintAttachmentService;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintAttachment;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 入职管理取数
 *
 * @author kian
 * @since 2026-11-18
 */
@Component
public class EmployeeOnboardPrintLoader implements PrintLoader<EmployeeOnboardPrint> {

    private static final String DATE = "yyyy-MM-dd";
    private static final int CANCEL_REASON_COMPANY_LEGACY = 0;
    private static final int CANCEL_REASON_COMPANY = 1;
    private static final int CANCEL_REASON_PERSONAL = 2;

    @Resource
    private HrEmployeeOnboardService service;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PrintAttachmentService attachmentService;

    @Override
    public Class<EmployeeOnboardPrint> type() {
        return EmployeeOnboardPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.EMPLOYEE_ONBOARD.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(service.getById(id)).map(HrEmployeeOnboardBase::getOrgId).orElse(null);
    }

    @Override
    public LoadedDoc<EmployeeOnboardPrint> load(PrintRequest request) {
        Long id = request.id();
        HrEmployeeOnboardBase apply = service.getById(id);
        if (apply == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        PrintModel printModel = service.getPrintData(id);
        if (!(printModel instanceof HrEmployeeOnboardPrintRespVo resp) || resp.getBase() == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        var b = resp.getBase();
        EmployeeOnboardPrint data = new EmployeeOnboardPrint(
                b.getOnboardCode(),
                format(b.getBillDate()),
                b.getCreateName(),
                b.getCreateDeptName(),
                b.getFlowStatusStr(),
                b.getEmployeeName(),
                b.getPhone(),
                b.getPersonalEmail(),
                b.getIdTypeStr(),
                b.getIdNo(),
                b.getEmployeeDeptName(),
                b.getPostName(),
                format(b.getOnboardTime()),
                onboardStatusDesc(apply.getOnboardStatus()),
                cancelReasonDesc(apply.getCancelReasonType(), b.getCancelReasonTypeStr()),
                b.getCancelDetail(),
                b.getRemark());
        Integer billStatus = Objects.equals(apply.getOnboardStatus(), HrEmployeeOnboardStatusEnum.BACHELOR.getVal())
                ? BizOrderStatusEnum.CANCELLED.getValue() : null;
        List<PrintAttachment> attachments = attachmentService.of(
                fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.EMPLOYEE_ONBOARD_APPLY.getObjType()),
                PrintAttachmentService.Group.DOC);
        return new LoadedDoc<>(data, new PrintOwner(apply.getOrgId(), apply.getCreateBy(), id, billStatus, apply.getFlowStatus(), null, null),
                attachments);
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        HrEmployeeOnboardPageReqVo req = query.scoped(new HrEmployeeOnboardPageReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<HrEmployeeOnboardPageRespVo> page = service.pageList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getId()), o.getOnboardCode(), o.getEmployeeName(), format(o.getBillDate())))
                .toList());
        return out;
    }

    private static String onboardStatusDesc(Integer status) {
        if (status == null) {
            return null;
        }
        return Arrays.stream(HrEmployeeOnboardStatusEnum.values())
                .filter(e -> Objects.equals(e.getVal(), status))
                .map(HrEmployeeOnboardStatusEnum::getDesc)
                .findFirst()
                .orElse(null);
    }

    private static String cancelReasonDesc(Integer reasonType, String fallback) {
        if (reasonType == null) {
            return null;
        }
        return switch (reasonType) {
            case CANCEL_REASON_COMPANY_LEGACY, CANCEL_REASON_COMPANY -> "企业取消";
            case CANCEL_REASON_PERSONAL -> "个人取消";
            default -> fallback;
        };
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
