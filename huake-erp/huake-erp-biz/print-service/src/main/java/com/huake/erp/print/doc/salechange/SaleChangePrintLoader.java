package com.huake.erp.print.doc.salechange;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizDomesticOrderCollectionPlan;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.entity.purchase.version.BizProductSpuSnapshotVersion;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderBaseVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderCollectionPlanVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderProductVersion;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderTradeVersion;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizTradeTermNameEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.service.purchase.BizCostVersionService;
import com.huake.erp.business.service.purchase.BizProductSpuSnapshotVersionService;
import com.huake.erp.business.service.sale.BizDomesticOrderBaseVersionService;
import com.huake.erp.business.service.sale.BizDomesticOrderCollectionPlanVersionService;
import com.huake.erp.business.service.sale.BizDomesticOrderProductVersionService;
import com.huake.erp.business.service.sale.BizDomesticOrderTradeVersionService;
import com.huake.erp.business.service.sale.BizExportOrderBaseVersionService;
import com.huake.erp.business.service.sale.BizSaleOrderChangeService;
import com.huake.erp.business.vo.req.pd.snapshot.CommonSpuSnapshotConvertUtil;
import com.huake.erp.business.vo.req.sale.BizSaleOrderChangeReqVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderProductDetailRespVo;
import com.huake.erp.business.vo.resp.BizExportOrderDetailVo;
import com.huake.erp.business.vo.resp.BizExportOrderVo;
import com.huake.erp.business.vo.resp.BizSaleOrderChangeListVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.print.common.PrintImageService;
import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.print.doc.change.ChangeLine;
import com.huake.erp.print.doc.change.ChangeRow;
import com.huake.erp.print.doc.change.OrderChangeDiff;
import com.huake.erp.print.doc.change.OrderSnapshot;
import com.huake.erp.print.doc.domestic.DomesticOrderPrintLoader;
import com.huake.erp.print.doc.exportorder.ExportOrderPrintLoader;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import static com.huake.erp.print.doc.change.OrderChangeDiff.format;
import static com.huake.erp.print.doc.change.OrderChangeDiff.money;
import static com.huake.erp.print.doc.change.OrderChangeDiff.version;

/**
 * 销售变更单取数（2026-11-06）。变更单就是出口订单或内销订单的一个版本（版本 ID = 变更单 ID），
 * 上一版本是同一订单里版本号排在它前面的那张变更单（与订单「版本对比」的规则一致）。
 * 两个版本整理成同样的订单快照，对比、打标记由 {@link OrderChangeDiff} 统一完成（与采购变更单共用）。
 *
 * @author kian
 * @since 2026-11-06
 */
@Component
public class SaleChangePrintLoader implements PrintLoader<SaleChangePrint> {

    @Resource
    private BizSaleOrderChangeService changeService;
    @Resource
    private BizExportOrderBaseVersionService exportVersionService;
    @Resource
    private BizDomesticOrderBaseVersionService domesticVersionService;
    @Resource
    private BizDomesticOrderTradeVersionService domesticTradeVersionService;
    @Resource
    private BizDomesticOrderCollectionPlanVersionService domesticPlanVersionService;
    @Resource
    private BizDomesticOrderProductVersionService domesticProductVersionService;
    @Resource
    private BizProductSpuSnapshotVersionService spuSnapshotVersionService;
    @Resource
    private BizCostVersionService costVersionService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private PrintImageService imageService;

    /**
     * 销售订单一个版本：对比用的快照，加上只取本版本的抬头信息
     *
     * @param snapshot        对比用的快照
     * @param currency        币别
     * @param delivery        交货日期
     * @param deliveryEn      交货日期（英文）
     * @param customer        客户
     * @param orderCode       订单编号
     * @param customerOrderNo 客户订单号
     */
    private record SaleVersion(OrderSnapshot snapshot, String currency, String delivery, String deliveryEn, SaleChangeCustomer customer, String orderCode,
                               String customerOrderNo) {
    }

    @Override
    public Class<SaleChangePrint> type() {
        return SaleChangePrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.SALE_CHANGE_ORDER.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(changeService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public LoadedDoc<SaleChangePrint> load(PrintRequest request) {
        BizSaleOrderChange change = changeService.getById(request.id());
        if (change == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        BizSaleOrderChange base = previousVersion(change);
        boolean export = Objects.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), change.getSourceOrderType());
        boolean withImage = request.uses("change.lines.image");
        Function<Long, SaleVersion> load = export ? id -> exportVersion(id, withImage) : id -> domesticVersion(id, withImage);
        SaleVersion after = load.apply(change.getId());
        if (after == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        SaleVersion prev = base == null ? null : load.apply(base.getId());
        OrderSnapshot before = prev == null ? null : prev.snapshot();
        OrderChangeDiff.Result r = OrderChangeDiff.compare(before, after.snapshot());
        SaleChangePrint data = new SaleChangePrint(
                change.getChangeCode(),
                format(change.getChangeTime()),
                version(change.getVersion()),
                version(base == null ? change.getVersion() : base.getVersion()),
                export ? BizSourceBillTypeEnum.EXPORT_ORDER.getDesc() : BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc(),
                export ? "Export Order" : "Domestic Order",
                CharSequenceUtil.blankToDefault(after.orderCode(), change.getSourceOrderCode()),
                after.customerOrderNo(),
                after.currency(),
                change.getChangeReason(),
                r.items().size(),
                r.totalBefore(),
                r.totalAfter(),
                r.totalDiff(),
                after.delivery(),
                after.deliveryEn(),
                after.customer(),
                r.items(),
                r.lines(),
                r.charges());
        // 未完成的变更单不带章（与订单一致）
        return new LoadedDoc<>(data, new PrintOwner(change.getOrgId(), change.getPreparedBy(), change.getId(), change.getOrderStatus(), change.getFlowState(), null, change), List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        BizSaleOrderChangeReqVo req = query.scoped(new BizSaleOrderChangeReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<BizSaleOrderChangeListVo> page = changeService.getList(req);
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(c -> new PrintRecordItem(String.valueOf(c.getId()), c.getChangeCode(),
                        CharSequenceUtil.join(" · ", c.getSourceOrderCode(), c.getCustomerName()), format(c.getChangeTime())))
                .toList());
        return out;
    }

    /** 上一版本：同一订单、同一订单类型里版本号排在它前面的最近一张已完成变更单；没有时为空 */
    private BizSaleOrderChange previousVersion(BizSaleOrderChange change) {
        List<BizSaleOrderChange> versions = changeService.list(new LambdaQueryWrapper<BizSaleOrderChange>()
                .eq(BizSaleOrderChange::getSourceOrderId, change.getSourceOrderId())
                .eq(BizSaleOrderChange::getSourceOrderType, change.getSourceOrderType())
                .eq(BizSaleOrderChange::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .lt(BizSaleOrderChange::getVersion, change.getVersion())
                .orderByDesc(BizSaleOrderChange::getVersion)
                .last("LIMIT 1"));
        return versions.isEmpty() ? null : versions.get(0);
    }

    private SaleVersion exportVersion(Long versionId, boolean withImage) {
        BizExportOrderDetailVo d = exportVersionService.getExportDetailByVersionId(versionId);
        if (d == null || d.getBase() == null) {
            return null;
        }
        BizExportOrderVo b = d.getBase();
        BizExportOrderTrade trade = d.getTrade();
        String delivery = ExportOrderPrintLoader.delivery(trade, false);
        String deliveryEn = ExportOrderPrintLoader.delivery(trade, true);
        Map<String, String> h = new LinkedHashMap<>();
        h.put("客户名称", b.getCustomerName());
        h.put("客户订单号", b.getCustomerOrderNumber());
        h.put("币别", b.getCurrencyName());
        h.put("订单有效期", format(b.getOrderValidityPeriod()));
        h.put("贸易术语", trade == null ? null : BizTradeTermNameEnum.getDescByValue(trade.getTradeTerm()));
        h.put("付款方式", ExportOrderPrintLoader.payment(d.getCollectionPlans(), false));
        h.put("交货日期", delivery);
        h.put("装运日期", format(trade == null ? null : trade.getShipmentDate()));
        h.put("装运港口", trade == null ? null : trade.getPortShipmentCnName());
        h.put("目的港口", trade == null ? null : trade.getDestinationPortCnName());
        h.put("目的国", trade == null ? null : trade.getDestinationCountryCnName());
        h.put("运输方式", b.getShippingTypeName());
        h.put("签约地点", b.getContractPlace());
        h.put("订单备注", b.getRemark());
        h.put("产品金额合计", money(b.getTotalProductAmount()));
        h.put("费用金额合计", money(b.getTotalExpensesAmount()));
        h.put("订单总金额", money(b.getTotalOrderAmount()));
        Map<String, ChangeRow> products = new LinkedHashMap<>();
        int no = 1;
        for (BizExportOrderProductDetailRespVo p : CollUtil.emptyIfNull(d.getProducts())) {
            boolean pureGift = Objects.equals(SalesOrderProductTypeEnum.GIFT.getCode(), p.getProductType());
            String image = withImage ? imageService.url(p.getPdMainPath()) : null;
            BigDecimal qty = pureGift ? p.getGiveawayCount() : p.getQuantity();
            ChangeLine line = new ChangeLine(no, image, p.getPdCode(),
                    p.getPdCnName(), PrintText.en(p.getPdCnName(), p.getPdEnName()),
                    p.getPdCnModel(), PrintText.en(p.getPdCnModel(), p.getPdEnModel()),
                    p.getSpecsCnName(), PrintText.en(p.getSpecsCnName(), p.getSpecsEnName()),
                    p.getMeterUnitName(), PrintText.en(p.getMeterUnitName(), p.getMeterUnitEnName()),
                    qty, pureGift ? BigDecimal.ZERO : p.getUnitPrice(), pureGift ? BigDecimal.ZERO : p.getOrderAmount(), p.getRemark(), null, null);
            no = OrderChangeDiff.addProduct(products, String.valueOf(p.getPdId()), pureGift, pureGift ? null : p.getGiveawayCount(), null, line);
        }
        return new SaleVersion(new OrderSnapshot(h, products, OrderChangeDiff.charges(d.getCosts()), b.getTotalOrderAmount()),
                b.getCurrencyName(), delivery, deliveryEn,
                new SaleChangeCustomer(b.getCustomerName(), b.getCustomerCode(), b.getContactName(), b.getContactPhone()),
                b.getCode(), b.getCustomerOrderNumber());
    }

    /** 直接按版本快照表读取内销订单版本（不走 getDomesticDetailByVersionId / getVersionProductDetails，避免远程查 WMS 可用库存） */
    private SaleVersion domesticVersion(Long versionId, boolean withImage) {
        BizDomesticOrderBaseVersion b = domesticVersionService.getOne(
                new LambdaQueryWrapper<BizDomesticOrderBaseVersion>().eq(BizDomesticOrderBaseVersion::getVersionId, versionId), false);
        if (b == null) {
            return null;
        }
        BizDomesticOrderTradeVersion trade = domesticTradeVersionService.getOne(
                new LambdaQueryWrapper<BizDomesticOrderTradeVersion>().eq(BizDomesticOrderTradeVersion::getVersionId, versionId), false);
        List<BizDomesticOrderCollectionPlanVersion> planVersions = CollUtil.emptyIfNull(domesticPlanVersionService.list(
                new LambdaQueryWrapper<BizDomesticOrderCollectionPlanVersion>().eq(BizDomesticOrderCollectionPlanVersion::getVersionId, versionId)));
        List<BizCostVersion> costVersions = CollUtil.emptyIfNull(costVersionService.list(
                new LambdaQueryWrapper<BizCostVersion>().eq(BizCostVersion::getVersionId, versionId)));
        List<BizDomesticOrderProductVersion> productVersions = CollUtil.emptyIfNull(domesticProductVersionService.list(
                new LambdaQueryWrapper<BizDomesticOrderProductVersion>().eq(BizDomesticOrderProductVersion::getVersionId, versionId)));
        List<BizDomesticOrderProductDetailRespVo> rows = BeanUtil.copyToList(productVersions, BizDomesticOrderProductDetailRespVo.class);
        if (!rows.isEmpty()) {
            List<BizProductSpuSnapshotVersion> spuVersions = CollUtil.emptyIfNull(spuSnapshotVersionService.list(
                    new LambdaQueryWrapper<BizProductSpuSnapshotVersion>().eq(BizProductSpuSnapshotVersion::getVersionId, versionId)));
            if (!spuVersions.isEmpty()) {
                CommonSpuSnapshotConvertUtil.convert(new ArrayList<BizProductSpuSnapshot>(spuVersions), rows);
            }
        }
        String delivery = DomesticOrderPrintLoader.delivery(trade, false);
        String deliveryEn = DomesticOrderPrintLoader.delivery(trade, true);
        Map<String, String> h = new LinkedHashMap<>();
        h.put("客户名称", b.getCustomerName());
        h.put("客户订单号", b.getCustomerOrderNumber());
        h.put("币别", b.getCurrencyType());
        h.put("订单有效期", format(b.getValidityPeriod()));
        h.put("结算方式", DomesticOrderPrintLoader.payment(new ArrayList<BizDomesticOrderCollectionPlan>(planVersions), null));
        h.put("交货日期", delivery);
        h.put("出运日期", format(b.getShipmentDate()));
        h.put("运输方式", b.getShippingTypeName());
        h.put("签约地点", b.getContractPlace());
        h.put("订单备注", b.getRemark());
        h.put("产品金额合计", money(b.getTotalProductAmount()));
        h.put("费用金额合计", money(b.getTotalExpensesAmount()));
        h.put("订单总金额", money(b.getTotalOrderAmount()));
        Map<Long, String> images = !withImage || rows.isEmpty() ? Map.of() : pdImgAlbumRelationService.selectPdMainImgPathMap(
                rows.stream().map(BizDomesticOrderProductDetailRespVo::getPdId).filter(Objects::nonNull).distinct().toList());
        Map<String, ChangeRow> products = new LinkedHashMap<>();
        int no = 1;
        for (BizDomesticOrderProductDetailRespVo p : rows) {
            boolean pureGift = Objects.equals(SalesOrderProductTypeEnum.GIFT.getCode(), p.getProductType());
            String image = withImage ? imageService.url(images.get(p.getPdId())) : null;
            BigDecimal qty = pureGift ? p.getGiveawayCount() : p.getCount();
            ChangeLine line = new ChangeLine(no, image, p.getPdCode(),
                    p.getPdCnName(), PrintText.en(p.getPdCnName(), p.getPdEnName()),
                    p.getPdCnModel(), PrintText.en(p.getPdCnModel(), p.getPdEnModel()),
                    p.getSpecsCnName(), PrintText.en(p.getSpecsCnName(), p.getSpecsEnName()),
                    p.getMeterUnitName(), PrintText.en(p.getMeterUnitName(), p.getMeterUnitEnName()),
                    qty, pureGift ? BigDecimal.ZERO : p.getUnitPrice(), pureGift ? BigDecimal.ZERO : p.getOrderAmount(), p.getRemark(), null, null);
            no = OrderChangeDiff.addProduct(products, String.valueOf(p.getPdId()), pureGift, pureGift ? null : p.getGiveawayCount(), null, line);
        }
        return new SaleVersion(new OrderSnapshot(h, products, OrderChangeDiff.charges(costVersions), b.getTotalOrderAmount()),
                b.getCurrencyType(), delivery, deliveryEn,
                new SaleChangeCustomer(b.getCustomerName(), b.getCustomerCode(), b.getCustomerUser(), b.getCustomerNumber()),
                b.getOrderCode(), b.getCustomerOrderNumber());
    }
}
