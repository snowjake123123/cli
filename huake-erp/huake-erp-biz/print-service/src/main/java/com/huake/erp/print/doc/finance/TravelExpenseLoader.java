package com.huake.erp.print.doc.finance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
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
import com.huake.erp.fms.entity.FmsExpenseApplyTravel;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelCompanion;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelItem;
import com.huake.erp.fms.service.FmsExpenseApplyService;
import com.huake.erp.fms.service.FmsTravelExpenseApplyService;
import com.huake.erp.fms.vo.req.FmsExpenseApplySearchVo;
import com.huake.erp.fms.vo.resp.FmsTravelExpenseApplyDetailVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 差旅报销单取数（2026-11-07）：差旅报销详情；明细为行程（起止日期、出发 / 到达城市、事由、天数、费用）
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class TravelExpenseLoader extends FinanceLoader {

    @Resource
    private FmsTravelExpenseApplyService fmsTravelExpenseApplyService;
    @Resource
    private FmsExpenseApplyService fmsExpenseApplyService;

    @Override
    protected String code() {
        return "TRAVEL_EXPENSE_APPLY_ORDER";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue();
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
        return fmsTravelExpenseApplyService.queryDetailById(id).getData();
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsTravelExpenseApplyDetailVo d = requireDetail(fmsTravelExpenseApplyService.queryDetailById(id));
        FmsExpenseApply b = requireBase(d.getBase());
        if (!Objects.equals(b.getBillType(), billType())) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        // 与详情的「报销明细」一致：每条费用一行，带上它所在行程的事由、起止地点、日期、天数、同行人员
        List<FinanceLine> lines = new ArrayList<>();
        int no = 1;
        for (FmsExpenseApplyTravel t : CollUtil.emptyIfNull(d.getTravelList())) {
            String route = joinNonBlank("—", t.getFromCity(), t.getToCity());
            String period = joinNonBlank("至", format(t.getTravelStartTime()), format(t.getTravelEndTime()));
            String companions = CollUtil.emptyIfNull(t.getCompanionList()).stream().map(FmsExpenseApplyTravelCompanion::getPersonName)
                    .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining("、"));
            BigDecimal days = t.getTravelCycle();
            for (FmsExpenseApplyTravelItem i : CollUtil.emptyIfNull(t.getTravelItemList())) {
                lines.add(new FinanceLine(no++, format(i.getItemTime()), null, i.getItemTypeName(), t.getTravelPurpose(), route, null,
                        companions, period, days, null, null, i.getItemAmount(), null, null, null, null, i.getRemarks()));
            }
        }
        BigDecimal totalReimbursement = b.getTotalReimbursement();
        if (totalReimbursement == null) {
            totalReimbursement = lines.stream()
                    .map(FinanceLine::amount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        FinanceBillPrint data = new FinanceBuilder().code(b.getApplyCode()).date(format(b.getCreateTime())).applicant(b.getCreateName())
                .dept(b.getDeptName()).currency(b.getCurrencyName()).amount(totalReimbursement).amountLocal(b.getTotalBaseCurrencyAmount())
                .payable(b.getApplyAmount()).writeOff(b.getTotalLoanWriteOffAmount()).payeeName(b.getBankAccountName())
                .payeeAccount(b.getBankAccountNo()).payeeBank(b.getBankOfDeposit()).reason(b.getApplyReason())
                .sourceCode(b.getSourceBillCode()).kind(billTypeDesc(b.getSourceBillType())).build(lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getApplyStatus(), b.getApprovalStatus(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsExpenseApplySearchVo req = query.scoped(new FmsExpenseApplySearchVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        req.setBillType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
        Page<FmsExpenseApply> page = fmsExpenseApplyService.getPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getApplyId()), o.getApplyCode(), o.getDeptName(), format(o.getCreateTime())))
                .toList());
        return out;
    }

    private static String joinNonBlank(String separator, String first, String second) {
        if (CharSequenceUtil.isNotBlank(first) && CharSequenceUtil.isNotBlank(second)) {
            return first + separator + second;
        }
        if (CharSequenceUtil.isNotBlank(first)) {
            return first;
        }
        return CharSequenceUtil.isNotBlank(second) ? second : null;
    }
}
