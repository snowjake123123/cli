package com.huake.erp.print.doc.finance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.fms.entity.FmsOtherPaymentReceipt;
import com.huake.erp.fms.service.FmsOtherPaymentReceiptService;
import com.huake.erp.fms.vo.req.FmsOtherPaymentReceiptSelVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 其他付款单取数（2026-11-07）：单据详情：收支项目、金额、结算方式、收款与付款账户；明细为收支项目一行
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class OtherPaymentLoader extends FinanceLoader {

    @Resource
    private FmsOtherPaymentReceiptService fmsOtherPaymentReceiptService;

    @Override
    protected String code() {
        return "OTHER_PAYMENT_DOCUMENT";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(fmsOtherPaymentReceiptService.getById(id))
                .filter(e -> Objects.equals(e.getBillType(), billType()))
                .map(FmsOtherPaymentReceipt::getOrgId)
                .orElse(null);
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsOtherPaymentReceipt b = requireSuccess(fmsOtherPaymentReceiptService.detail(id));
        if (!Objects.equals(b.getBillType(), billType())) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        List<FinanceLine> lines = List.of(FinanceLine.simple(1, format(b.getDocumentDate()), b.getIncomeName(), b.getHeadName(), null, null,
                b.getAmount(), b.getBaseCurrencyAmount(), b.getRemark()));
        FinanceBillPrint data = new FinanceBuilder().code(b.getCode()).date(format(b.getDocumentDate())).kind(b.getIncomeName())
                .applicant(b.getHeadName()).dept(b.getDeptName()).currency(b.getCurrencyName()).amount(b.getAmount())
                .amountLocal(b.getBaseCurrencyAmount()).settlement(b.getSettlementMethodName()).payeeName(b.getAccount())
                .payeeAccount(b.getAccountNumber()).payeeBank(b.getBankOfDeposit()).payerName(b.getBasicAccount())
                .payerAccount(b.getBasicAccountNumber()).payDate(format(b.getPaymentDate())).remark(b.getRemark()).build(lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getDocumentStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsOtherPaymentReceiptSelVo req = query.scoped(new FmsOtherPaymentReceiptSelVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        req.setBillType(BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT.getValue());
        Page<FmsOtherPaymentReceipt> page = fmsOtherPaymentReceiptService.page(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getId()), o.getCode(), o.getIncomeName(), format(o.getDocumentDate())))
                .toList());
        return out;
    }
}
