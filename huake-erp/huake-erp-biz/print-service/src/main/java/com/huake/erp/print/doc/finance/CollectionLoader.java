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
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.service.FmsCollectionService;
import com.huake.erp.fms.vo.req.FmsCollectionPageReqVo;
import com.huake.erp.fms.vo.resp.FmsCollectionClaimVo;
import com.huake.erp.fms.vo.resp.FmsCollectionDetailVo;
import com.huake.erp.fms.vo.resp.FmsCollectionPageRespVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 收款单取数（2026-11-07）：收款详情：到账金额 / 日期、收款与付款账户、付款备注；明细为认领的订单（收汇金额、订单金额、客户）
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class CollectionLoader extends FinanceLoader {

    @Resource
    private FmsCollectionService fmsCollectionService;

    @Override
    protected String code() {
        return "COLLECTION_SHEET";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.RECEIPT.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(fmsCollectionService.getById(id))
                .filter(e -> Objects.equals(e.getOrderType(), BizSourceBillTypeEnum.RECEIPT.getValue()))
                .map(FmsCollectionClaim::getOrgId)
                .orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return fmsCollectionService.detail(id).getData();
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsCollectionDetailVo d = requireDetail(fmsCollectionService.detail(id));
        FmsCollectionClaimVo c = requireBase(d.getCollectionClaim());
        FmsCollectionClaim b = requireBase(fmsCollectionService.getById(id));
        if (!Objects.equals(b.getOrderType(), BizSourceBillTypeEnum.RECEIPT.getValue())) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        List<FinanceLine> lines = new ArrayList<>();
        int no = 1;
        for (FmsCollectionClaimRelate r : CollUtil.emptyIfNull(d.getRelatedList())) {
            lines.add(FinanceLine.simple(no++, format(r.getSourceOrderDate()), r.getCustomerName(), r.getSourceOrderCreateName(),
                    r.getSourceOrderTypeName(), r.getSourceOrderCode(), r.getRemittanceAmount(), r.getOrderAmount(), r.getRemarks()));
        }
        FinanceBillPrint data = new FinanceBuilder().code(c.getOrderCode()).date(format(c.getOrderDate())).applicant(c.getCreateName())
                .currency(c.getCurrencyName()).amount(c.getArrivalAmount()).amountLocal(c.getReceivedAmountCNY()).payDate(format(c.getReceiveDate()))
                .payeeName(c.getReceiptName()).payeeAccount(c.getReceiptAccountNo()).payeeBank(c.getBankName())
                .payerName(c.getPaymentName()).payerAccount(c.getPaymentAccount()).payerBank(c.getPaymentBank())
                .remark(c.getPaymentRemarks()).sourceCode(c.getSourceBillCode()).build(lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getOrderStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsCollectionPageReqVo req = query.scoped(new FmsCollectionPageReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<FmsCollectionPageRespVo> page = fmsCollectionService.page(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getOrderId()), o.getOrderCode(), null, format(o.getOrderDate())))
                .toList());
        return out;
    }
}
