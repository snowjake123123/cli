package com.huake.erp.print.doc.stock;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.wms.dao.WmsOtherOutOrderMapper;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import com.huake.erp.wms.service.WmsOtherOutOrderService;
import com.huake.erp.wms.vo.req.WmsOtherOutOrderVo;
import com.huake.erp.wms.vo.search.WmsOtherReqVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * 其他出库单取数（2026-11-07）：单据详情；数量、单价与旧版打印一致
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class OtherOutLoader extends StockLoader {

    @Resource
    private WmsOtherOutOrderService wmsOtherOutOrderService;
    @Resource
    private WmsOtherOutOrderMapper wmsOtherOutOrderMapper;

    @Override
    protected String code() {
        return "OTHER_OUTBOUND_SHEET";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(wmsOtherOutOrderMapper.selectById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return wmsOtherOutOrderService.getDetail(id).getData();
    }

    @Override
    public LoadedDoc<StockBillPrint> load(PrintRequest request) {
        WmsOtherOutOrderVo detail = requireDetail(wmsOtherOutOrderService.getDetail(request.id()));
        WmsOtherOutOrder b = requireBase(detail.getOtherBase());
        boolean withImage = request.uses("stock.lines.image");
        List<StockLine> lines = new ArrayList<>();
        int no = 1;
        for (WmsOtherOutProduct p : CollUtil.emptyIfNull(detail.getProducts())) {
            lines.add(new StockLine(no++, image(p.getPdMainPath(), withImage), p.getPdCode(), p.getSkuPdCode(), p.getPdCnName(), p.getPdCnModel(),
                    p.getSpecsCnName(), p.getMeterUnitName(), b.getWarehouseName(), null, p.getSupplierName(), null, p.getOutCount(), p.getOutboundUnitPrice(),
                    p.getOutboundCost() != null ? p.getOutboundCost() : amount(p.getOutCount(), p.getOutboundUnitPrice()), null, null, null, null, null, p.getRemarks()));
        }
        lines = english(lines);
        StockBillPrint data = new StockBillPrint(b.getBillCode(), format(b.getBillDate()), b.getBusinessTypeName(), null, b.getSourceBillCode(), null,
                null, b.getWarehouseName(), b.getWarehouseKeeperName(), null, null, null, null, null, null, null, null, b.getRemarks(),
                sum(lines, StockLine::qty), sum(lines, StockLine::amount), lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), request.id(), b.getBillStatus(), b.getFlowState(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        WmsOtherReqVo req = query.scoped(new WmsOtherReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<WmsOtherOutOrder> page = wmsOtherOutOrderService.getOrderPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getOtherId()), o.getBillCode(),
                        String.join(" · ", CollUtil.removeBlank(new ArrayList<>(Arrays.asList(o.getBusinessTypeName(), o.getWarehouseName())))),
                        format(o.getBillDate())))
                .toList());
        return out;
    }
}
