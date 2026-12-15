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
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.service.FmsExpenseApplyService;
import com.huake.erp.fms.vo.req.FmsExpenseApplySearchVo;
import com.huake.erp.fms.vo.resp.FmsExpenseApplyDetailVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 费用报销单取数（2026-11-07）：报销单详情：报销合计、应付、冲销借款、收款账户；明细为报销费用（费用名称、用途、源单）
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class ExpenseApplyLoader extends FinanceLoader {

    @Resource
    private FmsExpenseApplyService fmsExpenseApplyService;

    @Override
    protected String code() {
        return "EXPENSE_APPLY_ORDER";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(fmsExpenseApplyService.getById(id))
                .filter(e -> Objects.equals(e.getBillType(), billType()))
                .map(FmsExpenseApply::getOrgId)
                .orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return fmsExpenseApplyService.queryDetailById(id).getData();
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsExpenseApplyDetailVo d = requireDetail(fmsExpenseApplyService.queryDetailById(id));
        FmsExpenseApply b = requireBase(d.getBase());
        if (!Objects.equals(b.getBillType(), billType())) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        List<FmsExpenseApplyItem> items = CollUtil.emptyIfNull(d.getExpenseApplyItems());
        List<FinanceLine> lines = new ArrayList<>();
        int no = 1;
        for (FmsExpenseApplyItem i : items) {
            lines.add(FinanceLine.simple(no++, null, i.getCostName(), i.getCostUseTo(), null, i.getSourceBillCode(), i.getCostAmount(),
                    i.getBaseCurrencyAmount(), i.getRemarks()));
        }
        BigDecimal totalReimbursement = b.getTotalReimbursement();
        if (totalReimbursement == null) {
            totalReimbursement = items.stream()
                    .map(FmsExpenseApplyItem::getCostAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        FinanceBillPrint data = new FinanceBuilder().code(b.getApplyCode()).date(format(b.getCreateTime())).applicant(b.getCreateName())
                .dept(b.getDeptName()).currency(b.getCurrencyName()).amount(totalReimbursement).amountLocal(b.getTotalBaseCurrencyAmount())
                .payable(b.getApplyAmount()).writeOff(b.getTotalLoanWriteOffAmount()).payeeName(b.getBankAccountName())
                .payeeAccount(b.getBankAccountNo()).payeeBank(b.getBankOfDeposit()).reason(b.getApplyReason())
                .sourceCode(b.getSourceBillCode()).kind(b.getExpenseDeptName()).build(lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getApplyStatus(), b.getApprovalStatus(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsExpenseApplySearchVo req = query.scoped(new FmsExpenseApplySearchVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        req.setBillType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        Page<FmsExpenseApply> page = fmsExpenseApplyService.getPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getApplyId()), o.getApplyCode(), o.getDeptName(), format(o.getCreateTime())))
                .toList());
        return out;
    }
}
