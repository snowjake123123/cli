package com.huake.erp.print.doc.finance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.fms.vo.req.FmsPaymentApplyBillReqVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillDetailVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillPageVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 付款申请单取数（2026-11-07）：付款申请详情：申请总额、期望 / 实际付款日期、收款账户、付款事由；明细为关联订单（申请金额、订单金额）
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class PaymentApplyLoader extends FinanceLoader {

    @Resource
    private FmsPaymentApplyBillService fmsPaymentApplyBillService;

    @Override
    protected String code() {
        return "PAYMENT_APPLY_BILL";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(fmsPaymentApplyBillService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return fmsPaymentApplyBillService.getPaymentApplyBill(id).getData();
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsPaymentApplyBillDetailVo d = requireDetail(fmsPaymentApplyBillService.getPaymentApplyBill(id));
        FmsPaymentApplyBillBase b = requireBase(fmsPaymentApplyBillService.getById(id));
        List<FinanceLine> lines = new ArrayList<>();
        int no = 1;
        for (FmsApplyBillRelationOrder r : CollUtil.emptyIfNull(d.getRelationBillList())) {
            lines.add(FinanceLine.simple(no++, null, r.getSaleOrderCode(), r.getRelationBy(), r.getRelationBillTypeName(), r.getRelationCode(),
                    r.getApplyAmount(), r.getRelationAmount(), r.getRefundExplain()));
        }
        FinanceBillPrint data = new FinanceBuilder().code(d.getBillCode()).date(format(d.getBillDate())).applicant(d.getCreateName())
                .dept(d.getDeptName()).currency(d.getCurrencyName()).amount(d.getTotalAmount()).amountLocal(d.getBaseCurrencyAmount())
                .expectDate(format(d.getExpectDate())).payDate(format(d.getPaymentTime())).payeeName(d.getAccountName())
                .payeeAccount(d.getBankAccount()).payeeBank(d.getBankOfDeposit()).reason(d.getRemark()).build(lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getBillStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsPaymentApplyBillReqVo req = query.scoped(new FmsPaymentApplyBillReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<FmsPaymentApplyBillPageVo> page = fmsPaymentApplyBillService.listPaymentApplyBill(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getBillId()), o.getBillCode(), o.getDeptName(), format(o.getBillDate())))
                .toList());
        return out;
    }
}
