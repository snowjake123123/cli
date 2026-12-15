package com.huake.erp.print.doc.finance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.fms.entity.FmsInvoiceNotification;
import com.huake.erp.fms.service.FmsInvoiceNotificationService;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationReqVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationDetailPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationPageVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 开票通知单取数（2026-11-07）：用旧版打印的取数 getPrintData（开票抬头、开票明细），抬头里的单号、业务伙伴、申请人取通知单本身；没有审批，章随时可盖
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class InvoiceNotificationLoader extends FinanceLoader {

    @Resource
    private FmsInvoiceNotificationService fmsInvoiceNotificationService;

    @Override
    protected String code() {
        return "INVOICE_NOTIFICATION";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.INVOICE_NOTIFICATION.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        FmsInvoiceNotification entity = findActiveById(id);
        return entity == null ? null : entity.getOrgId();
    }

    @Override
    public Object detail(Long id) {
        return fmsInvoiceNotificationService.getPrintData(id);
    }

    @Override
    public LoadedDoc<FinanceBillPrint> load(PrintRequest request) {
        Long id = request.id();
        FmsInvoiceNotification b = requireBase(findActiveById(id));
        FmsInvoiceNotificationDetailPrintVo d = requireBase((FmsInvoiceNotificationDetailPrintVo) fmsInvoiceNotificationService.getPrintData(id));
        FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeBaseVo h = d.getBase();
        List<FinanceLine> lines = new ArrayList<>();
        int no = 1;
        for (FmsInvoiceNotificationDetailPrintVo.InvoiceNoticeItemVo i : CollUtil.emptyIfNull(d.getInvoiceItemList())) {
            lines.add(new FinanceLine(no++, null, null, i.getInvoiceItemName(), CollUtil.join(CollUtil.removeBlank(new ArrayList<>(Arrays.asList(
                    i.getPdCnModel(), i.getSpecsCnName()))), " "), null, null, i.getFactoryNum(), i.getOrderCode(), i.getInvoiceNum(), i.getMeterUnitName(),
                    i.getInvoiceUnitPrice(), i.getTotalPriceTax(), i.getTaxRateCnName(), i.getTaxAmount(), i.getPriceTax(), null, null));
        }
        FinanceBuilder f = new FinanceBuilder().code(b.getInvoiceCode()).date(format(b.getOrderDate())).partner(b.getBusinessPartnerName())
                .applicant(b.getApplicantName()).dept(b.getDeptName()).amount(b.getTotalInvoiceAmount()).remark(b.getRemark());
        if (h != null) {
            f.invoiceTitle(h.getCompanyName()).taxNo(h.getTaxNo()).invoiceBank(h.getBankDeposit()).invoiceAccount(h.getBankAccountNo())
                    .invoiceAddress(h.getAddress()).invoicePhone(h.getPhone());
        }
        // 开票通知的作废记在逆向标记上，单据状态只有未完成、已完成
        Integer status = Objects.equals(BizOrderIsCancelEnum.CANCEL.getValue(), b.getIsCancel()) ? BizOrderStatusEnum.CANCELLED.getValue() : b.getOrderStatus();
        return new LoadedDoc<>(english(f.build(lines)), new PrintOwner(b.getOrgId(), b.getCreateBy(), id, status, null, null, b), List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        FmsInvoiceNotificationReqVo req = query.scoped(new FmsInvoiceNotificationReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<FmsInvoiceNotificationPageVo> page = fmsInvoiceNotificationService.findPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getInvoiceId()), o.getInvoiceCode(), o.getBusinessPartnerName(), format(o.getOrderDate())))
                .toList());
        return out;
    }

    private FmsInvoiceNotification findActiveById(Long id) {
        if (id == null) {
            return null;
        }
        return fmsInvoiceNotificationService.getOne(new LambdaQueryWrapper<FmsInvoiceNotification>()
                .eq(FmsInvoiceNotification::getInvoiceId, id)
                .apply("delete_flag = 0"), false);
    }
}
