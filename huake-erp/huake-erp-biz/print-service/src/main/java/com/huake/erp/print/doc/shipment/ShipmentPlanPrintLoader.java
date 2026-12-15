package com.huake.erp.print.doc.shipment;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.service.BizExportOrderTradeService;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.print.common.PrintEnglish;
import com.huake.erp.print.common.PrintImageService;
import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.service.WmsInvoiceQueryService;
import com.huake.erp.wms.service.WmsInvoiceService;
import com.huake.erp.wms.vo.req.WmsInvoiceTodoListReq;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceDetailBaseResp;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceDetailResp;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceTodoListResp;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * 出运计划单（物流发货单）取数（2026-11-07）。内容与旧版打印数据一致：基本信息、运输方案（取启用的第一条）、
 * 唛头（正唛、侧唛描述）、产品（应发、计划发货数量按产品汇总各 SKU）。各部分模板用到才查。印章：没开审批，或审批通过才给。
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class ShipmentPlanPrintLoader implements PrintLoader<ShipmentPlanPrint> {

    private static final String DATE = "yyyy-MM-dd";
    private static final String[] PLANS = {"客户地址", "国内货代", "国内仓储", "客户代理人", "物流收货地址", "退货地址"};
    private static final String[] PLANS_EN = {"Customer Address", "Domestic Forwarder", "Domestic Warehouse", "Customer's Agent",
        "Logistics Address", "Return Address"};
    private static final String[] TRADE_MODES = {"一般贸易", "来料加工", "进料加工", "其他贸易"};
    private static final String[] TRADE_NATURES = {"自营出口", "代理出口"};

    @Resource
    private PrintEnglish english;
    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private BizExportOrderTradeService bizExportOrderTradeService;
    @Resource
    private SysGeographicalCountryService sysGeographicalCountryService;
    @Resource
    private PrintImageService imageService;

    @Override
    public Class<ShipmentPlanPrint> type() {
        return ShipmentPlanPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        WmsInvoiceBase base = wmsInvoiceService.getById(id);
        if (base == null || Objects.equals(1, base.getDeleteFlag()) || Boolean.TRUE.equals(base.getIsMerged())) {
            return null;
        }
        return base.getOrgId();
    }

    @Override
    public Object detail(Long id) {
        BaseResult<WmsInvoiceDetailResp> res = wmsInvoiceService.queryDetail(id);
        return res == null ? null : res.getData();
    }

    @Override
    public LoadedDoc<ShipmentPlanPrint> load(PrintRequest request) {
        Long id = request.id();
        BaseResult<WmsInvoiceDetailResp> res = wmsInvoiceService.queryDetail(id);
        WmsInvoiceDetailResp d = res == null ? null : res.getData();
        if (d == null || d.getBase() == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        WmsInvoiceDetailBaseResp b = d.getBase();
        BizExportMarkVo mark = CollUtil.getFirst(d.getMarkList());
        BizExportOrderTrade trade = exportTrade(id, request);
        ShipmentPlanPrint data = new ShipmentPlanPrint(
                b.getBillCode(),
                b.getBillDate() == null ? null : format(new Date(b.getBillDate())),
                b.getSaleCode(),
                b.getSaleTypeName(),
                b.getDeliveryDate() == null ? null : format(new Date(b.getDeliveryDate())),
                format(b.getShipmentDate()),
                b.getPortShipmentName(),
                request.uses("shipment.portOfLoading") ? portEn(b.getPortShipmentName(), b.getPortShipmentId(), trade == null ? null : trade.getPortShipmentId(),
                        trade == null ? null : trade.getPortShipmentEnName()) : b.getPortShipmentName(),
                b.getDestinationPortName(),
                request.uses("shipment.portOfDischarge") ? portEn(b.getDestinationPortName(), b.getDestinationPortId(),
                        trade == null ? null : trade.getDestinationPortId(), trade == null ? null : trade.getDestinationPortEnName()) : b.getDestinationPortName(),
                b.getDestinationCountryName(),
                b.getDestinationCountryId() == null || !request.uses("shipment.destination") ? b.getDestinationCountryName()
                        : PrintText.en(b.getDestinationCountryName(), sysGeographicalCountryService.getNameEnById(b.getDestinationCountryId())),
                yesNo(b.getIsDeclareCustoms()),
                PrintEnglish.yesNo(b.getIsDeclareCustoms()),
                yesNo(b.getIsCommodityInspection()),
                PrintEnglish.yesNo(b.getIsCommodityInspection()),
                pick(TRADE_MODES, b.getFormCommerce()),
                pick(TRADE_NATURES, b.getNatureTrade()),
                yesNo(b.getIsFactoryDirect()),
                PrintEnglish.yesNo(b.getIsFactoryDirect()),
                b.getCurrencyName(),
                b.getAmount(),
                b.getFollowerName(),
                PrintText.en(b.getFollowerName(), request.uses("shipment.follower") ? english.user(b.getFollowerId()) : null),
                b.getRemark(),
                mark == null ? null : mark.getFrontMarkDescription(),
                mark == null ? null : mark.getSideMarkDescription(),
                new ShipmentCustomer(b.getCustomerName(), b.getCountryName(),
                        PrintText.en(b.getCountryName(), request.uses("shipment.customer.country") ? english.customerCountry(b.getCustomerId()) : null)),
                transport(d.getTransPlanCard()),
                request.uses("shipment.lines") ? lines(id, request.uses("shipment.lines.image")) : List.of());
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getBillStatus(), b.getFlowState(), null, b), List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        WmsInvoiceTodoListReq req = query.scoped(new WmsInvoiceTodoListReq());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<WmsInvoiceTodoListResp> page = wmsInvoiceQueryService.queryPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getInvoiceId()), o.getBillCode(),
                        CharSequenceUtil.join(" · ", o.getSaleCode(), o.getCustomerName()),
                        o.getBillDate() == null ? null : format(new Date(o.getBillDate()))))
                .toList());
        return out;
    }

    /**
     * 港口的英文：出运计划单只存了中文名；来源是出口订单且港口与订单交易信息里的相同时，取订单里存的英文名，
     * 否则按港口 ID 取基础资料（港口）的英文名，都没有时用中文
     */
    private String portEn(String cn, Long portId, Long tradePortId, String tradeEn) {
        if (portId != null && Objects.equals(portId, tradePortId) && CharSequenceUtil.isNotBlank(tradeEn)) {
            return tradeEn;
        }
        return PrintText.en(cn, english.baseData(portId));
    }

    /** 来源出口订单的交易信息（港口英文名在这里）；模板没用到港口、或不是出口订单时为空 */
    private BizExportOrderTrade exportTrade(Long id, PrintRequest request) {
        if (!request.uses("shipment.portOfLoading") && !request.uses("shipment.portOfDischarge")) {
            return null;
        }
        WmsInvoiceBase base = wmsInvoiceService.getById(id);
        if (base == null || base.getSaleId() == null || !Objects.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), base.getSaleType())) {
            return null;
        }
        return bizExportOrderTradeService.getOne(new LambdaQueryWrapper<BizExportOrderTrade>()
                .eq(BizExportOrderTrade::getExportOdId, base.getSaleId()), false);
    }

    /** 运输方案：取启用的第一条 */
    private static ShipmentTransport transport(BizOrderTransPlanCard card) {
        BizOrderTransPlan p = card == null ? null : CollUtil.emptyIfNull(card.getTransPlans()).stream()
                .filter(t -> !Boolean.FALSE.equals(t.getIsEnabled())).findFirst().orElse(null);
        if (p == null) {
            return new ShipmentTransport(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        return new ShipmentTransport(pick(PLANS, p.getTransportationModeId()), pick(PLANS_EN, p.getTransportationModeId()),
                p.getTransportName(), PrintText.en(p.getTransportName(), p.getTransportEnName()),
                p.getCarrierName(), p.getRecipient(), p.getAddressee(), p.getReceivingNumber(), p.getReceivingAddress(), p.getPostalCode(),
                p.getTrackingNumber(), p.getContactPerson(), p.getContactNumber(), format(p.getWarehousingDate()), format(p.getArrivalDate()),
                p.getRemark());
    }

    /** 产品：应发、计划发货数量按产品汇总各 SKU（打印专用查询，不走 WMS 实时承诺校验） */
    private List<ShipmentLine> lines(Long id, boolean withImage) {
        BaseResult<List<WmsInvoiceProduct>> res = wmsInvoiceService.queryProductsAllForPrint(id);
        List<WmsInvoiceProduct> products = CollUtil.emptyIfNull(res == null ? null : res.getData());
        Map<Long, String> images = withImage && !products.isEmpty() ? pdImgAlbumRelationService.selectPdMainImgPathMap(
                products.stream().map(WmsInvoiceProduct::getPdId).filter(Objects::nonNull).distinct().toList()) : Map.of();
        List<ShipmentLine> out = new ArrayList<>();
        int no = 1;
        for (WmsInvoiceProduct p : products) {
            List<WmsInvoiceProductSku> skus = CollUtil.emptyIfNull(p.getSkuList());
            BigDecimal should = skus.isEmpty() ? p.getShouldBeCount() : sum(skus, WmsInvoiceProductSku::getSkuShouldBeCount);
            BigDecimal planned = skus.isEmpty() ? p.getPlannedShipmentCount() : sum(skus, WmsInvoiceProductSku::getSkuPlannedShipmentCount);
            out.add(new ShipmentLine(no++, withImage ? imageService.url(images.get(p.getPdId())) : null, p.getSaleCode(), p.getPdCode(),
                    p.getPdCnName(), PrintText.en(p.getPdCnName(), p.getPdEnName()),
                    p.getPdCnModel(), PrintText.en(p.getPdCnModel(), p.getPdEnModel()),
                    p.getSpecsCnName(), PrintText.en(p.getSpecsCnName(), p.getSpecsEnName()),
                    p.getMeterUnitName(), PrintText.en(p.getMeterUnitName(), p.getMeterUnitEnName()), p.getMeterUnitSymbol(),
                    p.getOrderNum(), should, planned, p.getPrice(), p.getAmount(),
                    p.getPackageModes(), PrintText.en(p.getPackageModes(), p.getPackageEnModes())));
        }
        return out;
    }

    private static BigDecimal sum(List<WmsInvoiceProductSku> skus, Function<WmsInvoiceProductSku, BigDecimal> f) {
        return skus.stream().map(f).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String pick(String[] names, Integer i) {
        return i == null || i < 0 || i >= names.length ? null : names[i];
    }

    private static String yesNo(Boolean b) {
        return b == null ? null : (b ? "是" : "否");
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
