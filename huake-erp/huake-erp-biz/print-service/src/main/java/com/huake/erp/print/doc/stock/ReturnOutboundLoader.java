package com.huake.erp.print.doc.stock;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.wms.entity.WmsReturnOutboundDelivery;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import com.huake.erp.wms.service.WmsReturnOutboundDeliveryService;
import com.huake.erp.wms.vo.req.WmsReturnOutboundDeliveryPageVo;
import com.huake.erp.wms.vo.resp.WmsReturnOutboundDeliveryPageRespVo;
import com.huake.erp.wms.vo.resp.WmsReturnOutboundDeliveryVo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 退货出库单（采购退货）取数（2026-11-07）：单据详情；收件人取运输方案里启用的第一条；数量为退货数量，带退货原因
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class ReturnOutboundLoader extends StockLoader {

    @Resource
    private WmsReturnOutboundDeliveryService wmsReturnOutboundDeliveryService;

    @Override
    protected String code() {
        return "RETURN_OUTBOUND_DELIVERY";
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(wmsReturnOutboundDeliveryService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public LoadedDoc<StockBillPrint> load(PrintRequest request) {
        WmsReturnOutboundDeliveryVo detail = requireDetail(wmsReturnOutboundDeliveryService.getOutboundDetail(request.id()));
        WmsReturnOutboundDelivery b = requireBase(detail.getReturnOutboundDelivery());
        BizOrderTransPlan t = detail.getTransPlanCard() == null ? null : CollUtil.emptyIfNull(detail.getTransPlanCard().getTransPlans()).stream()
                .filter(x -> !Boolean.FALSE.equals(x.getIsEnabled())).findFirst().orElse(null);
        boolean withImage = request.uses("stock.lines.image");
        List<StockLine> lines = new ArrayList<>();
        int no = 1;
        for (WmsReturnOutboundDeliveryProduct p : CollUtil.emptyIfNull(detail.getProducts())) {
            lines.add(new StockLine(no++, image(p.getPdMainPath(), withImage), p.getPdCode(), p.getSkuPdCode(), p.getPdCnName(), p.getPdCnModel(),
                    p.getSpecsCnName(), p.getMeterUnitName(), null, null, b.getSupplierName(), p.getOrderNum(), p.getReturnNum(), p.getOutboundUnitPrice(),
                    p.getOutboundCost(), null, null, null, null, p.getReturnReason(), p.getRemark()));
        }
        lines = english(lines);
        StockBillPrint data = new StockBillPrint(b.getBillCode(), format(b.getBillDate()),
                billTypeDesc(b.getBusinessType()), billTypeDesc(b.getSourceOrderType()),
                b.getSourceOrderCode(), b.getSaleCode(),
                b.getSupplierName(), null, null, null, b.getCooperationName(), format(b.getActualShippingDate()),
                t == null ? null : t.getCarrierName(), t == null ? null : t.getTrackingNumber(),
                t == null ? null : t.getAddressee(), t == null ? null : t.getReceivingNumber(), t == null ? null : t.getReceivingAddress(),
                b.getRemark(), sum(lines, StockLine::qty), sum(lines, StockLine::amount), lines);
        data = english(data);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), request.id(), b.getBillStatus(), b.getFlowStatus(), null, b),
                List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        WmsReturnOutboundDeliveryPageVo req = query.scoped(new WmsReturnOutboundDeliveryPageVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<WmsReturnOutboundDeliveryPageRespVo> page = wmsReturnOutboundDeliveryService.getOutboundPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getBillId()), o.getBillCode(), o.getSupplierName(), format(o.getBillDate())))
                .toList());
        return out;
    }
}
