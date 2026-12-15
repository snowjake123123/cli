package com.huake.erp.print.doc.finance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.fms.entity.FmsRepaymentBillBase;
import com.huake.erp.fms.service.FmsRepaymentBillService;
import com.huake.erp.fms.vo.req.FmsRepaymentBillBaseReqVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentBillBaseDetailVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentBillBasePageVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentInfoRespVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 还款单取数（2026-11-07）：还款单详情：还款总额、结算方式；明细为还的借款（借款单号、借款金额、余额、本次还款）
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class RepaymentLoader extends FinanceLoader {

    @Resource
    private FmsRepaymentBillService fmsRepaymentBillService;

    @Override
    protected String code() {
        return "REPAYMENT_BILL";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.REPAYMENT_BILL.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(fmsRepaymentBillService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return fmsRepaymentBillService.getRepaymentBill(id).getData();
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsRepaymentBillBaseDetailVo d = requireSuccess(fmsRepaymentBillService.getRepaymentBill(id));
        FmsRepaymentBillBase b = requireBase(fmsRepaymentBillService.getById(id));
        List<FinanceLine> lines = new ArrayList<>();
        int no = 1;
        for (FmsRepaymentInfoRespVo r : CollUtil.emptyIfNull(d.getRepaymentRecords())) {
            lines.add(new FinanceLine(no++, format(r.getBillDate()), null, "借款", null, null, null, "借款单", r.getBillCode(), null, null, null,
                    r.getDeductionAmount(), null, null, r.getBorrowAmount(), r.getBorrowBalance(), null));
        }
        FinanceBillPrint data = new FinanceBuilder().code(d.getBillCode()).date(format(d.getBillDate())).applicant(d.getCreateName())
                .dept(d.getDeptName()).amount(d.getTotalRepayment()).settlement(d.getSettlementMode()).remark(d.getRemark()).build(lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getBillStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsRepaymentBillBaseReqVo req = query.scoped(new FmsRepaymentBillBaseReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<FmsRepaymentBillBasePageVo> page = fmsRepaymentBillService.listRepaymentBill(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getBillId()), o.getBillCode(), o.getDeptName(), format(o.getBillDate())))
                .toList());
        return out;
    }
}
