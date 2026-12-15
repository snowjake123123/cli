package com.huake.erp.print.doc.hr;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.hr.entity.HrEmployeeLeaveApply;
import com.huake.erp.hr.enums.HrEmployeeLeaveStatusEnum;
import com.huake.erp.hr.service.HrEmployeeLeaveService;
import com.huake.erp.hr.vo.req.HrEmployeeLeavePageReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeLeavePrintRespVo;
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
 * 离职管理取数
 *
 * @author kian
 * @since 2026-11-18
 */
@Component
public class EmployeeLeavePrintLoader implements PrintLoader<EmployeeLeavePrint> {

    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private HrEmployeeLeaveService service;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PrintAttachmentService attachmentService;

    @Override
    public Class<EmployeeLeavePrint> type() {
        return EmployeeLeavePrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.EMPLOYEE_LEAVE.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(service.getById(id)).map(HrEmployeeLeaveApply::getOrgId).orElse(null);
    }

    @Override
    public LoadedDoc<EmployeeLeavePrint> load(PrintRequest request) {
        Long id = request.id();
        HrEmployeeLeaveApply apply = service.getById(id);
        if (apply == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        PrintModel printModel = service.getPrintData(id);
        if (!(printModel instanceof HrEmployeeLeavePrintRespVo resp) || resp.getBase() == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        var b = resp.getBase();
        EmployeeLeavePrint data = new EmployeeLeavePrint(
                b.getCode(),
                format(b.getBillDate()),
                b.getCreateName(),
                b.getCreateDeptName(),
                b.getFlowStatusStr(),
                b.getEmployeeName(),
                b.getDeptName(),
                b.getPostName(),
                b.getEmployeeStatusStr(),
                leaveStatusDesc(apply.getLeaveStatus()),
                format(b.getLeaveDate()),
                b.getHandoversStr(),
                b.getLeaveReason(),
                b.getReasonDetail(),
                b.getRemark());
        List<PrintAttachment> attachments = attachmentService.of(
                fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.EMPLOYEE_LEAVE_APPLY.getObjType()),
                PrintAttachmentService.Group.DOC);
        return new LoadedDoc<>(data, new PrintOwner(apply.getOrgId(), apply.getCreateBy(), id, null, apply.getFlowStatus(), null, null),
                attachments);
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        HrEmployeeLeavePageReqVo req = query.scoped(new HrEmployeeLeavePageReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<HrEmployeeLeaveApply> page = service.page(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getId()), o.getCode(), o.getEmployeeName(), format(o.getBillDate())))
                .toList());
        return out;
    }

    private static String leaveStatusDesc(Integer status) {
        if (status == null) {
            return null;
        }
        return Arrays.stream(HrEmployeeLeaveStatusEnum.values())
                .filter(e -> Objects.equals(e.getVal(), status))
                .map(HrEmployeeLeaveStatusEnum::getDesc)
                .findFirst()
                .orElse(null);
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
