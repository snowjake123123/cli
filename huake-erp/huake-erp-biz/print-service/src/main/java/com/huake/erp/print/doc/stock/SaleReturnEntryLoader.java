package com.huake.erp.print.doc.stock;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.service.WmsSaleReturnEntryService;
import com.huake.erp.wms.vo.req.WmsSaleReturnEntryReqVo;
import com.huake.erp.wms.vo.resp.entry.WmsSaleReturnEntryInfoVo;
import com.huake.erp.wms.vo.resp.entry.WmsSaleReturnEntryPageVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 退货入库单（销售退货）取数（2026-11-07）：单据详情；批次取原出库的系统批次号
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class SaleReturnEntryLoader extends StockLoader {

    @Resource
    private WmsSaleReturnEntryService wmsSaleReturnEntryService;

    @Override
    protected String code() {
        return "SALE_RETURN_ENTRY_SHEET";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(wmsSaleReturnEntryService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public LoadedDoc<StockBillPrint> load(PrintRequest request) {
        WmsSaleReturnEntryInfoVo info = requireDetail(wmsSaleReturnEntryService.getInfo(request.id()));
        WmsSaleReturnEntry b = requireBase(info.getEntry());
        boolean withImage = request.uses("stock.lines.image");
        List<StockLine> lines = new ArrayList<>();
        int no = 1;
        for (WmsSaleReturnEntryProduct p : CollUtil.emptyIfNull(info.getProducts())) {
            lines.add(new StockLine(no++, image(p.getPdMainPath(), withImage), p.getPdCode(), p.getSkuPdCode(), p.getPdCnName(), p.getPdCnModel(),
                    p.getSpecsCnName(), p.getMeterUnitName(), p.getWarehouseName() != null ? p.getWarehouseName() : b.getWarehouseName(),
                    p.getSourceSystemBatchNo(), null, p.getOrderNum(), p.getWarehouseEntryCount(), p.getEntryUnitPrice(), p.getEntryCost(),
                    null, null, null, null, null, null));
        }
        lines = english(lines);
        StockBillPrint data = new StockBillPrint(b.getBillCode(), format(b.getBillDate()), b.getEntryTypeName(), b.getSourceBillTypeName(),
                b.getSourceBillCode(), b.getSaleOrderCode(), null, b.getWarehouseName(), null, null, b.getCooperationName(), format(b.getEntryDate()),
                null, null, null, null, null, b.getRemarks(), sum(lines, StockLine::qty), sum(lines, StockLine::amount), lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), request.id(), b.getBillStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        WmsSaleReturnEntryReqVo req = query.scoped(new WmsSaleReturnEntryReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<WmsSaleReturnEntryPageVo> page = wmsSaleReturnEntryService.getPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getEntryId()), o.getBillCode(), o.getWarehouseName(), format(o.getBillDate())))
                .toList());
        return out;
    }
}
