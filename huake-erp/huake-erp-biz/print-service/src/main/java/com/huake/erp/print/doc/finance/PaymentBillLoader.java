package com.huake.erp.print.doc.finance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.service.FmsPaymentBillBaseService;
import com.huake.erp.fms.vo.req.FmsPaymentBillReqVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillDetailVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillListVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 付款单取数（2026-11-07）：付款单详情：付款总额、实付、结算方式、收款 / 付款账户、付款事由；明细为关联订单
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class PaymentBillLoader extends FinanceLoader {

    @Resource
    private FmsPaymentBillBaseService fmsPaymentBillBaseService;

    @Override
    protected String code() {
        return "PAYMENT_BILL";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.PAYMENT_BILL.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(fmsPaymentBillBaseService.getById(id))
                .filter(e -> !Boolean.TRUE.equals(e.getIsSubBill()))
                .map(FmsPaymentBillBase::getOrgId)
                .orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return fmsPaymentBillBaseService.getPaymentBill(id).getData();
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsPaymentBillDetailVo d = requireDetail(fmsPaymentBillBaseService.getPaymentBill(id));
        FmsPaymentBillBase b = requireBase(fmsPaymentBillBaseService.getById(id));
        if (Boolean.TRUE.equals(b.getIsSubBill())) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        String sourceBillTypeName = billTypeDesc(d.getSourceBillType());
        List<FinanceLine> lines = new ArrayList<>();
        int no = 1;
        for (FmsPaymentRelationBill r : CollUtil.emptyIfNull(d.getRelationBillList())) {
            lines.add(FinanceLine.simple(no++, null, null, r.getRelationByName(), sourceBillTypeName, r.getRelationCode(), r.getRelationAmount(),
                    r.getRelationBaseCurrencyAmount(), null));
        }
        FinanceBillPrint data = new FinanceBuilder().code(d.getBillCode()).date(format(d.getBillDate())).applicant(d.getApplicant())
                .dept(d.getDeptName()).currency(d.getCurrencyName()).amount(d.getPayableAmount()).amountLocal(d.getActuallyAmount())
                .settlement(d.getSettlementMode()).payDate(format(d.getPaymentTime())).payeeName(d.getAccountName())
                .payeeAccount(d.getBankAccount()).payeeBank(d.getBankOfDeposit()).payerName(d.getPaymentAccountName())
                .payerAccount(d.getPaymentAccountNumber()).payerBank(d.getPaymentBank()).reason(d.getRemark()).build(lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getBillStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsPaymentBillReqVo req = query.scoped(new FmsPaymentBillReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<FmsPaymentBillListVo> page = fmsPaymentBillBaseService.listPaymentBill(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getBillId()), o.getBillCode(), o.getDeptName(), format(o.getBillDate())))
                .toList());
        return out;
    }
}
