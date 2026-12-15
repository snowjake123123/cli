package com.huake.erp.print.doc.finance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.fms.entity.FmsBorrowMoneyBillBase;
import com.huake.erp.fms.service.FmsBorrowMoneyBillService;
import com.huake.erp.fms.vo.req.FmsBorrowMoneyBillBaseReqVo;
import com.huake.erp.fms.vo.resp.FmsBorrowMoneyBillBaseDetailVo;
import com.huake.erp.fms.vo.resp.FmsBorrowMoneyBillBasePageVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentRecordRespVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 借款单取数（2026-11-07）：借款单详情：借款金额、余额、结算方式、收款账户、用途；明细为还款记录
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class BorrowMoneyLoader extends FinanceLoader {

    @Resource
    private FmsBorrowMoneyBillService fmsBorrowMoneyBillService;

    @Override
    protected String code() {
        return "BORROW_MONEY_BILL";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.BORROW_MONEY_BILL.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(fmsBorrowMoneyBillService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return fmsBorrowMoneyBillService.getBorrowMoneyBill(id).getData();
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsBorrowMoneyBillBaseDetailVo d = requireSuccess(fmsBorrowMoneyBillService.getBorrowMoneyBill(id));
        FmsBorrowMoneyBillBase b = requireBase(fmsBorrowMoneyBillService.getById(id));
        List<FinanceLine> lines = new ArrayList<>();
        int no = 1;
        for (FmsRepaymentRecordRespVo r : CollUtil.emptyIfNull(d.getRepaymentRecords())) {
            lines.add(FinanceLine.simple(no++, format(r.getBillDate()), null, r.getCreateName(), BizSourceBillTypeEnum.getDescByValue(r.getBillType()), r.getBillCode(), r.getAmount(),
                    null, r.getRemark()));
        }
        FinanceBillPrint data = new FinanceBuilder().code(d.getBillCode()).date(format(d.getBillDate())).applicant(d.getCreateName())
                .dept(d.getDeptName()).currency(d.getCurrencyName()).amount(d.getBorrowAmount()).balance(d.getBorrowBalance())
                .settlement(d.getSettlementMode()).payeeName(d.getAccountName()).payeeAccount(d.getBankAccount()).reason(d.getPurpose())
                .remark(d.getRemark()).build(lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getBillStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsBorrowMoneyBillBaseReqVo req = query.scoped(new FmsBorrowMoneyBillBaseReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<FmsBorrowMoneyBillBasePageVo> page = fmsBorrowMoneyBillService.listBorrowMoneyBill(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getBillId()), o.getBillCode(), o.getDeptName(), format(o.getBillDate())))
                .toList());
        return out;
    }
}
