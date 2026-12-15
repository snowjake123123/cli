package com.huake.erp.print.doc.stock;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.vo.req.WmsEntryBaseReqVo;
import com.huake.erp.wms.vo.resp.WmsEntryProductRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryBaseVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryInfoVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryPageVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 采购入库单取数（2026-11-07）：入库单详情；件数 = 入库数量 ÷ 每件数量向上取整（与旧版打印一致）
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class EntrySheetLoader extends StockLoader {

    @Resource
    private WmsEntryBaseService wmsEntryBaseService;

    @Override
    protected String code() {
        return "ENTRY_SHEET";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.ENTRY_SHEET.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(wmsEntryBaseService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return wmsEntryBaseService.getInfo(id).getData();
    }

    @Override
    public LoadedDoc<StockBillPrint> load(PrintRequest request) {
        WmsEntryInfoVo info = requireDetail(wmsEntryBaseService.getInfo(request.id()));
        WmsEntryBaseVo b = requireBase(info.getWmsEntryBase());
        WmsEntryBase entity = request.uses("stock.carrier") || request.uses("stock.trackingNo")
                ? wmsEntryBaseService.getById(request.id()) : null;
        boolean withImage = request.uses("stock.lines.image");
        List<StockLine> lines = new ArrayList<>();
        int no = 1;
        for (WmsEntryProductRespVo p : CollUtil.emptyIfNull(info.getProducts())) {
            lines.add(new StockLine(no++, image(p.getPdMainPath(), withImage), p.getPdCode(), p.getSkuPdCode(), p.getPdCnName(),
                    p.getPdCnModel(), p.getSpecsCnName(), p.getMeterUnitName(), b.getWarehouseName(), p.getSystemBatchNo(), p.getSupplierName(),
                    p.getOrderNum(), p.getWarehouseEntryCount(), p.getEntryUnitPrice(), p.getEntryCost(), p.getPackageCount(), p.getPackageUnit(),
                    cartons(p.getWarehouseEntryCount(), p.getPackageCount()), p.getPackageModes(), null, null));
        }
        lines = english(lines);
        StockBillPrint data = new StockBillPrint(b.getBillCode(), format(b.getBillDate()), b.getEntryTypeName(), b.getSourceBillTypeName(),
                b.getSourceBillCode(), b.getSaleOrderCode(), b.getCorporationName(), b.getWarehouseName(), null, b.getFollowerName(), null,
                format(b.getEntryDate()), entity == null ? null : entity.getCarrierName(), entity == null ? null : entity.getLogisticsNum(),
                null, null, null, b.getRemarks(),
                sum(lines, StockLine::qty), sum(lines, StockLine::amount), lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), request.id(), b.getBillStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        WmsEntryBaseReqVo req = query.scoped(new WmsEntryBaseReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<WmsEntryPageVo> page = wmsEntryBaseService.getPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getEntryId()), o.getBillCode(), o.getCorporationName(), format(o.getBillDate())))
                .toList());
        return out;
    }
}
