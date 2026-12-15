package com.huake.erp.print.doc.hr;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.hr.entity.HrEmployeeTransferApply;
import com.huake.erp.hr.enums.HrEmployeeEffectStatusEnum;
import com.huake.erp.hr.enums.HrJobNatureEnum;
import com.huake.erp.hr.service.HrEmployeeTransferService;
import com.huake.erp.hr.vo.req.HrEmployeeTransferPageReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeTransferPrintRespVo;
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
 * 调动管理取数
 *
 * @author kian
 * @since 2026-11-18
 */
@Component
public class EmployeeTransferPrintLoader implements PrintLoader<EmployeeTransferPrint> {

    private static final String DATE = "yyyy-MM-dd";
    private static final int TRANSFER_TYPE_ADJUST_POST = 1;
    private static final int TRANSFER_TYPE_PROMOTION = 2;
    private static final int TRANSFER_TYPE_DEMOTION = 3;

    @Resource
    private HrEmployeeTransferService service;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PrintAttachmentService attachmentService;

    @Override
    public Class<EmployeeTransferPrint> type() {
        return EmployeeTransferPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.EMPLOYEE_TRANSFER.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(service.getById(id)).map(HrEmployeeTransferApply::getOrgId).orElse(null);
    }

    @Override
    public LoadedDoc<EmployeeTransferPrint> load(PrintRequest request) {
        Long id = request.id();
        HrEmployeeTransferApply apply = service.getById(id);
        if (apply == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        PrintModel printModel = service.getPrintData(id);
        if (!(printModel instanceof HrEmployeeTransferPrintRespVo resp) || resp.getBase() == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        var b = resp.getBase();
        EmployeeTransferPrint data = new EmployeeTransferPrint(
                b.getCode(),
                format(b.getBillDate()),
                b.getCreateName(),
                b.getCreateDeptName(),
                b.getFlowStatusStr(),
                b.getEmployeeName(),
                employeeTypeDesc(apply.getEmployeeType()),
                transferTypeDesc(apply.getTransferType()),
                effectStatusDesc(apply.getEffectStatus()),
                format(b.getEffectDate()),
                b.getDeptName(),
                b.getPostName(),
                b.getAfterDeptName(),
                b.getAfterPostName(),
                b.getReason());
        List<PrintAttachment> attachments = attachmentService.of(
                fileRelatedSearchService.getFullFileByObjIdAndObjType(id, FileObjTypeEnum.EMPLOYEE_TRANSFER_APPLY.getObjType()),
                PrintAttachmentService.Group.DOC);
        return new LoadedDoc<>(data, new PrintOwner(apply.getOrgId(), apply.getCreateBy(), id, null, apply.getFlowStatus(), null, null),
                attachments);
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        HrEmployeeTransferPageReqVo req = query.scoped(new HrEmployeeTransferPageReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<HrEmployeeTransferApply> page = service.page(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getId()), o.getCode(), o.getEmployeeName(), format(o.getBillDate())))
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

    private static String transferTypeDesc(Integer type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case TRANSFER_TYPE_ADJUST_POST -> "调岗";
            case TRANSFER_TYPE_PROMOTION -> "晋升";
            case TRANSFER_TYPE_DEMOTION -> "降级";
            default -> null;
        };
    }

    private static String effectStatusDesc(Integer status) {
        if (status == null) {
            return null;
        }
        return Arrays.stream(HrEmployeeEffectStatusEnum.values())
                .filter(e -> Objects.equals(e.getVal(), status))
                .map(HrEmployeeEffectStatusEnum::getDesc)
                .findFirst()
                .orElse(null);
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
