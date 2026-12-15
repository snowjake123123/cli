package com.huake.erp.print.doc.purchasechange;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderChangeService;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderChangeReqVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderChangeListVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderRespVo;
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
import com.huake.erp.print.doc.purchase.PurchaseOrderPrintLoader;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.huake.erp.print.doc.change.OrderChangeDiff.format;
import static com.huake.erp.print.doc.change.OrderChangeDiff.money;
import static com.huake.erp.print.doc.change.OrderChangeDiff.version;

/**
 * 采购变更单取数（2026-11-07）。旧版打印按钮组在页面上是注释掉的，新做「采购订单变更确认单」。
 * 变更单是采购订单的一个版本（版本 ID = 变更单 ID，初始版本 V1 也是一张变更单），上一版本是同一订单里版本号排在它前面的那张；
 * 两个版本按 {@link BizPurchaseQueryService#findByVersionId} 取出整理成订单快照，对比由 {@link OrderChangeDiff} 完成（与销售变更单共用）。
 * 产品按 SKU 对齐；赠品数量与订单打印一样另起一行。印章：没开审批，或审批通过才给。
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class PurchaseChangePrintLoader implements PrintLoader<PurchaseChangePrint> {

    @Resource
    private BizPurchaseOrderChangeService bizPurchaseOrderChangeService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private PrintImageService imageService;

    /**
     * 采购订单一个版本：对比用的快照，加上只取本版本的抬头信息
     *
     * @param snapshot 对比用的快照
     * @param base     订单基本信息
     * @param delivery 交货日期
     */
    private record PurchaseVersion(OrderSnapshot snapshot, BizPurchaseOrderBase base, String delivery) {
    }

    @Override
    public Class<PurchaseChangePrint> type() {
        return PurchaseChangePrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.PURCHASE_CHANGE_ORDER.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(bizPurchaseOrderChangeService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        BizPurchaseOrderRespVo d = purchaseQueryService.findByVersionId(id);
        if (d == null) {
            return null;
        }
        BizPurchaseOrderFinance finance = d.getOrderFinance();
        if (finance != null && CharSequenceUtil.isBlank(finance.getPaymentClauseName())) {
            finance.setPaymentClauseName(PurchaseOrderPrintLoader.payment(finance));
        }
        Map<String, Object> detail = new HashMap<>();
        detail.put("purchaseBaseVo", d.getOrderBase());
        detail.put("purchaseFinanceVo", finance);
        detail.put("purchaseTradeVo", d.getOrderTrades());
        detail.put("purchaseLogisticsVo", d.getOrderLogistics());
        detail.put("purchasePaymentList", CollUtil.emptyIfNull(d.getOrderPayments()));
        detail.put("purchaseExpenseList", CollUtil.emptyIfNull(d.getBizCosts()));
        return detail;
    }

    @Override
    public LoadedDoc<PurchaseChangePrint> load(PrintRequest request) {
        BizPurchaseOrderChange change = bizPurchaseOrderChangeService.getById(request.id());
        if (change == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        BizPurchaseOrderChange prev = previousVersion(change);
        boolean withImage = request.uses("change.lines.image");
        PurchaseVersion after = loadVersion(change.getId(), withImage);
        if (after == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        PurchaseVersion prevVersion = prev == null ? null : loadVersion(prev.getId(), withImage);
        OrderSnapshot before = prevVersion == null ? null : prevVersion.snapshot();
        OrderChangeDiff.Result r = OrderChangeDiff.compare(before, after.snapshot());
        BizPurchaseOrderBase b = after.base();
        PurchaseChangePrint data = new PurchaseChangePrint(
                change.getChangeCode(),
                format(change.getChangeTime()),
                version(change.getVersion()),
                version(prev == null ? change.getVersion() : prev.getVersion()),
                CharSequenceUtil.blankToDefault(b.getOrderCode(), change.getSourceOrderCode()),
                b.getFactoryNum(),
                b.getCurrencyName(),
                change.getChangeReason(),
                r.items().size(),
                r.totalBefore(),
                r.totalAfter(),
                r.totalDiff(),
                after.delivery(),
                new PurchaseChangeSupplier(b.getSupplierName(), b.getSupplierCode(), b.getContactName(), b.getContactNum()),
                r.items(),
                r.lines(),
                r.charges());
        return new LoadedDoc<>(data, new PrintOwner(change.getOrgId(), change.getPreparedBy(), change.getId(), change.getOrderStatus(), change.getFlowState(), null, change), List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        BizPurchaseOrderChangeReqVo req = query.scoped(new BizPurchaseOrderChangeReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<BizPurchaseOrderChangeListVo> page = bizPurchaseOrderChangeService.getList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(c -> new PrintRecordItem(String.valueOf(c.getId()), c.getChangeCode(),
                        CharSequenceUtil.join(" · ", c.getSourceOrderCode(), c.getSupplierName()), format(c.getChangeTime())))
                .toList());
        return out;
    }

    /** 上一版本：同一采购订单里版本号排在它前面的那张变更单；没有时为空 */
    private BizPurchaseOrderChange previousVersion(BizPurchaseOrderChange change) {
        List<BizPurchaseOrderChange> versions = bizPurchaseOrderChangeService.list(new LambdaQueryWrapper<BizPurchaseOrderChange>()
                .eq(BizPurchaseOrderChange::getSourceOrderId, change.getSourceOrderId())
                .lt(BizPurchaseOrderChange::getVersion, change.getVersion())
                .orderByDesc(BizPurchaseOrderChange::getVersion)
                .last("LIMIT 1"));
        return versions.isEmpty() ? null : versions.get(0);
    }

    private PurchaseVersion loadVersion(Long versionId, boolean withImage) {
        BizPurchaseOrderRespVo d = purchaseQueryService.findByVersionId(versionId);
        if (d == null || d.getOrderBase() == null) {
            return null;
        }
        BizPurchaseOrderBase b = d.getOrderBase();
        BizPurchaseOrderTrade trade = d.getOrderTrades();
        BizPurchaseOrderFinance finance = d.getOrderFinance();
        String delivery = format(trade == null ? null : trade.getDeliveryDate());
        Map<String, String> h = new LinkedHashMap<>();
        h.put("供货商名称", b.getSupplierName());
        h.put("采购类型", b.getPurchaseType() == null ? null : PurchaseTypeEnum.getDescByValue(b.getPurchaseType()));
        h.put("厂家单号", b.getFactoryNum());
        h.put("币别", b.getCurrencyName());
        h.put("采购部门", b.getDeptName());
        h.put("采购公司", b.getCompanyName());
        h.put("签约地点", b.getSignPlace());
        h.put("跟单员", b.getFollowerName());
        h.put("销售单号", b.getSaleOrderCode());
        h.put("交货日期", delivery);
        h.put("付款条件", PurchaseOrderPrintLoader.payment(finance));
        h.put("是否含税", finance == null || finance.getTax() == null ? null : (Boolean.TRUE.equals(finance.getTax()) ? "是" : "否"));
        h.put("订单条款", trade == null ? null : PurchaseOrderPrintLoader.clause(trade.getClauseContent()));
        h.put("补充条款", trade == null ? null : PurchaseOrderPrintLoader.clause(trade.getReplenishClauseContent()));
        h.put("订单备注", b.getRemark());
        h.put("产品金额合计", money(b.getTotalProductAmount()));
        h.put("费用金额合计", money(b.getTotalExpensesAmount()));
        h.put("订单总金额", money(b.getTotalOrderAmount()));
        Map<String, ChangeRow> products = new LinkedHashMap<>();
        int no = 1;
        for (BizPurchaseOrderProduct p : CollUtil.emptyIfNull(purchaseQueryService.findAllProductsByVersionIdWithDetails(versionId))) {
            ChangeLine line = new ChangeLine(no, withImage ? imageService.url(p.getPdMainPath()) : null, p.getPdCode(),
                    p.getPdCnName(), PrintText.en(p.getPdCnName(), p.getPdEnName()),
                    p.getPdCnModel(), PrintText.en(p.getPdCnModel(), p.getPdEnModel()),
                    p.getSpecsCnName(), PrintText.en(p.getSpecsCnName(), p.getSpecsEnName()),
                    p.getMeterUnitName(), PrintText.en(p.getMeterUnitName(), p.getMeterUnitEnName()),
                    p.getPurchaseNum(), p.getUnitPrice(), p.getOrderPrice(), p.getRemark(), null, null);
            String key = String.valueOf(p.getSkuPdId() != null ? p.getSkuPdId() : p.getPdId());
            no = OrderChangeDiff.addProduct(products, key, false, p.getGiveawayNum(),
                    p.getDeliveryCycle() == null ? null : String.valueOf(p.getDeliveryCycle()), line);
        }
        return new PurchaseVersion(new OrderSnapshot(h, products, OrderChangeDiff.charges(d.getBizCosts()), b.getTotalOrderAmount()), b, delivery);
    }
}
