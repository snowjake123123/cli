package com.huake.erp.print.doc.stock;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryService;
import com.huake.erp.pm.vo.req.PmOutsourcingEntryReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingEntryDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingEntryPageRespVo;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 委外入库单取数（2026-11-07）：旧版没有打印；单据详情，往来单位为委外单位，订单数量为生产数量
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class OutsourcingEntryLoader extends StockLoader {

    @Resource
    private PmOutsourcingEntryService pmOutsourcingEntryService;

    @Override
    protected String code() {
        return "OUTSOURCING_ENTRY_SHEET";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(pmOutsourcingEntryService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return pmOutsourcingEntryService.getInfo(id).getData();
    }

    @Override
    public LoadedDoc<StockBillPrint> load(PrintRequest request) {
        PmOutsourcingEntryDetailRespVo info = requireDetail(pmOutsourcingEntryService.getInfo(request.id()));
        PmOutsourcingEntry b = requireBase(info.getEntry());
        boolean withImage = request.uses("stock.lines.image");
        List<StockLine> lines = new ArrayList<>();
        int no = 1;
        for (PmOutsourcingEntryProduct p : CollUtil.emptyIfNull(info.getProducts())) {
            lines.add(new StockLine(no++, image(p.getPdMainPath(), withImage), p.getPdCode(), p.getSkuPdCode(), p.getPdCnName(), p.getPdCnModel(),
                    p.getSpecsCnName(), p.getMeterUnitName(), p.getWarehouseName() != null ? p.getWarehouseName() : b.getWarehouseName(),
                    p.getSystemBatchNo(), null, p.getProductionNum(), p.getEntryCount(), p.getEntryUnitPrice(), p.getEntryCost(),
                    null, null, null, null, null, null));
        }
        lines = english(lines);
        StockBillPrint data = new StockBillPrint(b.getBillCode(), format(b.getBillDate()), b.getEntryTypeName(), b.getSourceBillTypeName(),
                b.getSourceBillCode(), b.getSaleOrderCode(), b.getSupplierName(), b.getWarehouseName(), null, null, b.getCooperationName(), format(b.getEntryDate()),
                null, null, null, null, null, b.getRemarks(), sum(lines, StockLine::qty), sum(lines, StockLine::amount), lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), request.id(), b.getBillStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        PmOutsourcingEntryReqVo req = query.scoped(new PmOutsourcingEntryReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<PmOutsourcingEntryPageRespVo> page = pmOutsourcingEntryService.getOutsourcingEntryByList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getEntryId()), o.getBillCode(), o.getSupplierName(), format(o.getBillDate())))
                .toList());
        return out;
    }
}
