package com.huake.erp.print.doc.hr;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.hr.entity.HrEmployeeRegularApplyBase;
import com.huake.erp.hr.enums.HrJobNatureEnum;
import com.huake.erp.hr.service.HrEmployeeRegularApplyService;
import com.huake.erp.hr.vo.req.HrEmployeeRegularApplyPageReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRegularApplyPageRespVo;
import com.huake.erp.hr.vo.resp.HrEmployeeRegularPrintRespVo;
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
 * 转正管理取数
 *
 * @author kian
 * @since 2026-11-18
 */
@Component
public class EmployeeRegularPrintLoader implements PrintLoader<EmployeeRegularPrint> {

    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private HrEmployeeRegularApplyService service;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PrintAttachmentService attachmentService;

    @Override
    public Class<EmployeeRegularPrint> type() {
        return EmployeeRegularPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.EMPLOYEE_REGULAR_APPLY.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(service.getById(id)).map(HrEmployeeRegularApplyBase::getOrgId).orElse(null);
    }

    @Override
    public LoadedDoc<EmployeeRegularPrint> load(PrintRequest request) {
        Long id = request.id();
        HrEmployeeRegularApplyBase apply = service.getById(id);
        if (apply == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        PrintModel printModel = service.getPrintData(id);
        if (!(printModel instanceof HrEmployeeRegularPrintRespVo resp) || resp.getBase() == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        var b = resp.getBase();
        EmployeeRegularPrint data = new EmployeeRegularPrint(
                b.getRegularCode(),
                format(b.getBillDate()),
                b.getCreateName(),
                b.getCreateDeptName(),
                b.getFlowStatusStr(),
                b.getEmployeeName(),
                employeeTypeDesc(apply.getEmployeeType()),
                b.getEmployeeDeptName(),
                b.getPostName(),
                b.getRegularStatusStr(),
                format(b.getEntryDate()),
                format(b.getPlanRegularDate()),
                b.getProbationPeriod(),
                format(b.getApplyRegularDate()),
                b.getRegularReason());
        List<PrintAttachment> attachments = attachmentService.of(
                fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.EMPLOYEE_REGULAR_APPLY.getObjType()),
                PrintAttachmentService.Group.DOC);
        return new LoadedDoc<>(data, new PrintOwner(apply.getOrgId(), apply.getCreateBy(), id, null, apply.getFlowStatus(), null, null),
                attachments);
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        HrEmployeeRegularApplyPageReqVo req = query.scoped(new HrEmployeeRegularApplyPageReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<HrEmployeeRegularApplyPageRespVo> page = service.pageList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getId()), o.getRegularCode(), o.getEmployeeName(), format(o.getBillDate())))
                .toList());
        return out;
    }

    private static String employeeTypeDesc(Integer type) {
        if (type == null) {
            return null;
        }
        return Arrays.stream(HrJobNatureEnum.values())
                .filter(e -> Objects.equals(e.getVal(), type))
                .map(HrJobNatureEnum::getDesc)
                .findFirst()
                .orElse(null);
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
