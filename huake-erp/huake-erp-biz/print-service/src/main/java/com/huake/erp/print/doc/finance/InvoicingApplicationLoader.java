package com.huake.erp.print.doc.finance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.fms.dao.FmsInvoicingApplicationMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.service.FmsInvoicingApplicationService;
import com.huake.erp.fms.vo.req.FmsInvoicingApplicationPageReqVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationInvoiceCardItemPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationInvoiceCardPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationSourceCardPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationBasePrint;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationDetailPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationInvoicePrint;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationPageRespVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 开票申请单取数（2026-11-07）：直接用旧版打印的取数 getPrintData（源单卡片 → 开票卡片 → 开票行），每个开票行一行（品名、单位、数量、单价、税率、税额、价税合计）
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class InvoicingApplicationLoader extends FinanceLoader {

    @Resource
    private FmsInvoicingApplicationService fmsInvoicingApplicationService;
    @Resource
    private FmsInvoicingApplicationMapper fmsInvoicingApplicationMapper;

    @Override
    protected String code() {
        return "INVOICING_APPLICATION";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.INVOICING_APPLICATION.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(fmsInvoicingApplicationMapper.selectById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return fmsInvoicingApplicationService.getPrintData(id);
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsInvoicingApplication b = requireBase(fmsInvoicingApplicationMapper.selectById(id));
        FmsInvoicingApplicationDetailPrintVo d = requireBase((FmsInvoicingApplicationDetailPrintVo) fmsInvoicingApplicationService.getPrintData(id));
        FmsInvoicingApplicationBasePrint h = d.getBase();
        FmsInvoicingApplicationInvoicePrint inv = d.getInvoiceInfo();
        List<FinanceLine> lines = new ArrayList<>();
        int no = 1;
        for (FmsInvoiceApplicationSourceCardPrintVo s : CollUtil.emptyIfNull(d.getSourceCardList())) {
            for (FmsInvoiceApplicationInvoiceCardPrintVo c : CollUtil.emptyIfNull(s.getInvoiceCards())) {
                for (FmsInvoiceApplicationInvoiceCardItemPrintVo i : CollUtil.emptyIfNull(c.getInvoiceItemDetailList())) {
                    lines.add(new FinanceLine(no++, null, null, i.getInvoiceItemName(), null, null, null, null, i.getSourceOrderNo(),
                            i.getInvoiceCount(), i.getInvoiceUnit(), i.getInvoiceUnitPricePointTwo(), i.getTotalPriceTax(), i.getTaxRateCnName(),
                            i.getTaxAmount(), i.getPriceTax(), null, null));
                }
            }
        }
        FinanceBuilder f = new FinanceBuilder();
        if (h != null) {
            f.code(h.getCode()).date(format(h.getDocumentDate())).partner(h.getCustomerName()).dept(h.getDeptName()).applicant(h.getCreateName())
                    .amount(h.getTotalInvoiceAmount()).remark(h.getRemark());
        }
        if (inv != null) {
            f.invoiceTitle(inv.getBillingName()).taxNo(inv.getTaxpayerNo()).invoiceBank(inv.getDepositBankName())
                    .invoiceAccount(inv.getDepositBankAccount()).invoiceAddress(inv.getBillingAddress()).invoicePhone(inv.getContactPhone());
        }
        return new LoadedDoc<>(english(f.build(lines)), new PrintOwner(b.getOrgId(), b.getCreateBy(), id, null, b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsInvoicingApplicationPageReqVo req = query.scoped(new FmsInvoicingApplicationPageReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<FmsInvoicingApplicationPageRespVo> page = fmsInvoicingApplicationService.page(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getApplicationId()), o.getCode(), o.getCustomerName(), format(o.getDocumentDate())))
                .toList());
        return out;
    }
}
