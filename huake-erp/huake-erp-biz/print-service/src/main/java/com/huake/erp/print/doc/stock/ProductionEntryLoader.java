package com.huake.erp.print.doc.stock;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.PmProductionEntryService;
import com.huake.erp.pm.vo.req.PmProductionEntryReqVo;
import com.huake.erp.pm.vo.resp.PmProductionEntryDetailRespVo;
import com.huake.erp.pm.vo.resp.PmProductionEntryPageRespVo;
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
 * 生产入库单取数（2026-11-07）：旧版没有打印；单据详情，往来单位为生产部门，订单数量为生产数量
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class ProductionEntryLoader extends StockLoader {

    @Resource
    private PmProductionEntryService pmProductionEntryService;

    @Override
    protected String code() {
        return "PRODUCTION_ENTRY_SHEET";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(pmProductionEntryService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return pmProductionEntryService.getInfo(id).getData();
    }

    @Override
    public LoadedDoc<StockBillPrint> load(PrintRequest request) {
        PmProductionEntryDetailRespVo info = requireDetail(pmProductionEntryService.getInfo(request.id()));
        PmProductionEntry b = requireBase(info.getEntry());
        boolean withImage = request.uses("stock.lines.image");
        List<StockLine> lines = new ArrayList<>();
        int no = 1;
        for (PmProductionEntryProduct p : CollUtil.emptyIfNull(info.getProducts())) {
            lines.add(new StockLine(no++, image(p.getPdMainPath(), withImage), p.getPdCode(), p.getSkuPdCode(), p.getPdCnName(), p.getPdCnModel(),
                    p.getSpecsCnName(), p.getMeterUnitName(), p.getWarehouseName() != null ? p.getWarehouseName() : b.getWarehouseName(),
                    p.getSystemBatchNo(), null, p.getProductionNum(), p.getEntryCount(), p.getEntryUnitPrice(), p.getEntryCost(),
                    null, null, null, null, null, null));
        }
        lines = english(lines);
        StockBillPrint data = new StockBillPrint(b.getBillCode(), format(b.getBillDate()), b.getEntryTypeName(), b.getSourceBillTypeName(),
                b.getSourceBillCode(), b.getSaleOrderCode(), b.getProDeptName(), b.getWarehouseName(), null, null, b.getCooperationName(), format(b.getEntryDate()),
                null, null, null, null, null, b.getRemarks(), sum(lines, StockLine::qty), sum(lines, StockLine::amount), lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), request.id(), b.getBillStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        PmProductionEntryReqVo req = query.scoped(new PmProductionEntryReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<PmProductionEntryPageRespVo> page = pmProductionEntryService.getWmsProductionEntryByList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getEntryId()), o.getBillCode(), o.getProDeptName(), format(o.getBillDate())))
                .toList());
        return out;
    }
}
