package com.huake.erp.print.doc.exportorder;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderCollectionPlan;
import com.huake.erp.business.entity.BizExportOrderFinance;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizOrderDefinition;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.BizTradeTermNameEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderCollectionPlanService;
import com.huake.erp.business.service.BizExportOrderFinanceService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizExportOrderTradeService;
import com.huake.erp.business.service.BizOrderDefinitionService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.util.PackageCalcUtil;
import com.huake.erp.business.vo.req.BizExportOrderSelVo;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.business.vo.resp.BizExportOrderVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.print.common.BankInfo;
import com.huake.erp.print.common.PackInfo;
import com.huake.erp.print.common.PrintAttachmentService;
import com.huake.erp.print.common.PrintEnglish;
import com.huake.erp.print.common.PrintImageService;
import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintAttachment;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.product.vo.resp.PdHsInfoVo;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Resource;

/**
 * 出口订单的取数器：复用订单、产品、交易、财务等业务查询和列表分页查询，只查模板用到的部分，打印数据在这里重新组装。
 * <p>
 * 中英文（用户 2026-11-03 定）：不按打印语言取数，有英文版的数据中文、英文一起给（xxx、xxxEn，英文没填时同中文），
 * 模板里每个字段自己选用哪个。有英文版的包括字典数据：产品名称、型号、规格、品牌、单位、包装方式，装运港、目的港、
 * 目的国、客户国家、运输方式、付款方式、交期、费用项目；公司名称和地址、制单人、打印人见 CommonPartService。
 * 没有英文版的（客户名称、联系人、收货地址、签约地点、条款、备注、唛头、收款银行）照录入的内容打印。
 *
 * @author kian
 * @since 2026-11-02
 */
@Component
public class ExportOrderPrintLoader implements PrintLoader<ExportOrderPrint> {

    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private PrintEnglish english;
    @Resource
    private BizOrderDefinitionService definitionService;
    @Resource
    private BizExportOrderBaseService exportOrderService;
    @Resource
    private BizExportOrderProductService productService;
    @Resource
    private BizExportOrderTradeService tradeService;
    @Resource
    private BizExportOrderFinanceService financeService;
    @Resource
    private BizExportOrderCollectionPlanService collectionPlanService;
    @Resource
    private BizCostService costService;
    @Resource
    private BizOrderTransPlanService transPlanService;
    @Resource
    private BizProductPackSnapshotService packSnapshotService;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private PrintImageService imageService;
    @Resource
    private PrintAttachmentService attachmentService;

    @Override
    public Class<ExportOrderPrint> type() {
        return ExportOrderPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.EXPORT_ORDER.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(exportOrderService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return exportOrderService.getOrderById(id).getData();
    }

    @Override
    public LoadedDoc<ExportOrderPrint> load(PrintRequest request) {
        Long id = request.id();
        BizExportOrderBase base = exportOrderService.getById(id);
        if (base == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        // 模板没用到的部分不查（每一部分都是单独的查询）
        BizExportOrderTrade trade = request.uses("order.tradeTerm") || request.uses("order.delivery") || request.uses("order.shipmentDate")
                || request.uses("order.portOfLoading") || request.uses("order.portOfDischarge") || request.uses("order.destination")
                || request.uses("order.terms") ? tradeService.getTradeByExportOrdId(id) : null;
        List<ExportOrderLine> lines = request.uses("order.lines") ? lines(id, request) : List.of();
        List<ExportOrderCharge> charges = !request.uses("order.charges") ? List.of() : CollUtil.emptyIfNull(costService.getCostListByBillId(id)).stream()
                .map(c -> new ExportOrderCharge(c.getCostName(), PrintText.en(c.getCostName(), c.getCostEnName()), c.getCostAmount(), c.getRemarks()))
                .toList();
        List<BizExportOrderCollectionPlan> plans = request.uses("order.payment") || request.uses("order.paymentTerms")
                ? collectionPlanService.getCollectionPlanByExportOrdId(id) : List.of();
        String mark = request.uses("order.shippingMark") ? shippingMark(exportOrderService.getMarkByOrderId(id, new ArrayList<>())) : null;
        String address = request.uses("order.customer.address") ? customerAddress(transPlanService.getTransPlanBySaleId(id,
                Objects.equals(BizOrderStatusEnum.CANCELLED.getValue(), base.getDocumentStatus()))) : null;
        BankInfo bank = request.uses("org") ? bank(financeService.getFinanceByExportOrdId(id)) : null;
        BizOrderDefinition terms = request.uses("order.paymentTerms") ? definitionService.getDefinition(id) : null;

        ExportOrderPrint data = new ExportOrderPrint(
                base.getCode(),
                format(base.getDocumentDate()),
                base.getCustomerOrderNumber(),
                Objects.equals(1, base.getSource()) ? base.getSourceOrderCode() : null,
                format(base.getOrderValidityPeriod()),
                trade == null ? null : BizTradeTermNameEnum.getDescByValue(trade.getTradeTerm()),
                base.getCurrencyName(),
                payment(plans, false),
                payment(plans, true),
                terms == null || CharSequenceUtil.isBlank(terms.getCnDefinition()) ? payment(plans, false) : terms.getCnDefinition(),
                terms == null || CharSequenceUtil.isAllBlank(terms.getCnDefinition(), terms.getEnDefinition()) ? payment(plans, true)
                        : PrintText.en(terms.getCnDefinition(), terms.getEnDefinition()),
                delivery(trade, false),
                delivery(trade, true),
                format(trade == null ? null : trade.getShipmentDate()),
                trade == null ? null : trade.getPortShipmentCnName(),
                trade == null ? null : PrintText.en(trade.getPortShipmentCnName(), trade.getPortShipmentEnName()),
                trade == null ? null : trade.getDestinationPortCnName(),
                trade == null ? null : PrintText.en(trade.getDestinationPortCnName(), trade.getDestinationPortEnName()),
                trade == null ? null : trade.getDestinationCountryCnName(),
                trade == null ? null : PrintText.en(trade.getDestinationCountryCnName(), trade.getDestinationCountryEnName()),
                base.getShippingTypeName(),
                PrintText.en(base.getShippingTypeName(), base.getShippingTypeEnName()),
                base.getContractPlace(),
                base.getTotalProductAmount(),
                base.getTotalExpensesAmount(),
                base.getTotalOrderAmount(),
                base.getRemark(),
                terms(trade),
                mark,
                new ExportOrderCustomer(base.getCustomerName(), base.getCustomerCode(), base.getCustomerCountryName(),
                        PrintText.en(base.getCustomerCountryName(), request.uses("order.customer.country") ? english.customerCountry(base.getCustomerId()) : null),
                        base.getContactName(), base.getContactPhone(), address),
                lines,
                charges);
        // 未完成的订单不带章（用户 2026-11-03 定）
        PrintOwner owner = new PrintOwner(base.getOrgId(), base.getPreparedBy(), base.getId(), base.getDocumentStatus(), base.getFlowState(), bank, base);
        return new LoadedDoc<>(data, owner, attachments(id));
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        BizExportOrderSelVo selVo = query.scoped(new BizExportOrderSelVo());
        selVo.setPageNum(query.page());
        selVo.setPageSize(query.size());
        BaseResult<Page<BizExportOrderVo>> result = exportOrderService.pageExportOrderBase(selVo);
        Page<BizExportOrderVo> page = result.getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getId()), o.getCode(), o.getCustomerName(),
                        format(o.getDocumentDate())))
                .toList());
        return out;
    }

    /** 可以随订单打印的附件：订单附件、订单里产品的关联文件（与旧版打印同一查询） */
    private List<PrintAttachment> attachments(Long id) {
        List<PrintAttachment> out = new ArrayList<>(attachmentService.of(
                exportOrderService.getAttachment(id, AttachmentTypeEnum.DOCUMENT_ATTACHMENT), PrintAttachmentService.Group.DOC));
        out.addAll(attachmentService.of(
                exportOrderService.getAttachment(id, AttachmentTypeEnum.PRODUCT_ASSOCIATION_FILE), PrintAttachmentService.Group.PRODUCT));
        return out;
    }

    /**
     * 产品行：赠品单独一行（单价、金额为 0），与订单详情页的显示一致。
     * 产品快照一次查；主图、海关编码、包装快照按需批量查（详情页的写法是每行单独查包装）。
     */
    private List<ExportOrderLine> lines(Long id, PrintRequest request) {
        List<BizExportOrderProduct> products = productService.getProductDetailListByOrderId(id);
        if (CollUtil.isEmpty(products)) {
            return List.of();
        }
        boolean withImage = request.uses("order.lines.image");
        List<Long> pdIds = products.stream().map(BizExportOrderProduct::getPdId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> images = withImage ? pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds) : Map.of();
        Map<Long, PdHsInfoVo> hsCodes = request.uses("order.lines.customsCode") ? pdInfoDetailService.getPdHsInfoMap(pdIds) : Map.of();
        boolean withPackage = Stream.of("packageMode", "pcsPerCarton", "cartons", "netWeight", "grossWeight", "volume", "length", "width", "height", "pack")
                .anyMatch(f -> request.uses("order.lines." + f));
        Map<Long, BizProductPackSnapshot> packages = new HashMap<>();
        Map<Long, PdPackage> pdPackages = new HashMap<>();
        if (withPackage) {
            List<Long> snapshotIds = products.stream().map(BizExportOrderProduct::getPackageSnapshotId).filter(Objects::nonNull).distinct().toList();
            if (!snapshotIds.isEmpty()) {
                packSnapshotService.listByIds(snapshotIds).forEach(ps -> packages.put(ps.getPdPackageSnapshotId(), ps));
                List<Long> packageIds = packages.values().stream().map(BizProductPackSnapshot::getPdPackageId).filter(Objects::nonNull).distinct().toList();
                if (!packageIds.isEmpty()) {
                    pdPackageService.listByIds(packageIds).forEach(pp -> pdPackages.put(pp.getPackageId(), pp));
                }
            }
        }
        // 包装信息里的重量、体积、长度单位的英文名（模板用到包装信息时才查）
        Map<String, String> unitsEn = request.uses("order.lines.pack") ? english.units(PackInfo.unitNames(packages.values()).toList()) : Map.of();
        List<ExportOrderLine> lines = new ArrayList<>();
        int no = 1;
        for (BizExportOrderProduct product : products) {
            BizExportOrderProductDetailRespVo p = BeanUtil.copyProperties(product, BizExportOrderProductDetailRespVo.class);
            p.setPdMainPath(images.get(p.getPdId()));
            PdHsInfoVo hs = hsCodes.get(p.getPdId());
            p.setCustomsCode(hs == null ? null : hs.getHsCode());
            BizProductPackSnapshot ps = p.getPackageSnapshotId() == null ? null : packages.get(p.getPackageSnapshotId());
            if (ps != null) {
                BeanUtil.copyProperties(ps, p);
                PdPackage pp = pdPackages.get(ps.getPdPackageId());
                p.setPackageEnModes(pp == null ? null : pp.getPackageEnModes());
            }
            boolean pureGift = Objects.equals(SalesOrderProductTypeEnum.GIFT.getCode(), p.getProductType());
            BigDecimal qty = pureGift ? p.getGiveawayCount() : p.getQuantity();
            PackInfo pack = PackInfo.of(ps, unitsEn);
            lines.add(line(no++, p, pack, qty, pureGift ? BigDecimal.ZERO : p.getUnitPrice(),
                    pureGift ? BigDecimal.ZERO : p.getOrderAmount(), withImage));
            if (!pureGift && p.getGiveawayCount() != null && p.getGiveawayCount().compareTo(BigDecimal.ZERO) > 0) {
                lines.add(line(no++, p, pack, p.getGiveawayCount(), BigDecimal.ZERO, BigDecimal.ZERO, withImage));
            }
        }
        return lines;
    }

    private ExportOrderLine line(int no, BizExportOrderProductDetailRespVo p, PackInfo pack, BigDecimal qty, BigDecimal price,
                                 BigDecimal amount, boolean withImage) {
        // 体积：包装方式里维护的单件体积优先，没有时按长×宽×高；整行 = 单件 × 箱数
        BigDecimal unitVolume = p.getVolume();
        if (unitVolume == null && p.getLength() != null && p.getWidth() != null && p.getHeight() != null) {
            unitVolume = p.getLength().multiply(p.getWidth()).multiply(p.getHeight());
        }
        return new ExportOrderLine(
                no,
                withImage ? imageService.url(p.getPdMainPath()) : null,
                p.getPdCode(),
                p.getPdCnName(),
                PrintText.en(p.getPdCnName(), p.getPdEnName()),
                p.getPdCnModel(),
                PrintText.en(p.getPdCnModel(), p.getPdEnModel()),
                p.getSpecsCnName(),
                PrintText.en(p.getSpecsCnName(), p.getSpecsEnName()),
                p.getBrandNameCn(),
                PrintText.en(p.getBrandNameCn(), p.getBrandNameEn()),
                p.getCustomsCode(),
                p.getMeterUnitName(),
                PrintText.en(p.getMeterUnitName(), p.getMeterUnitEnName()),
                p.getMeterUnitSymbol(),
                qty,
                price,
                amount,
                p.getPackageModes(),
                PrintText.en(p.getPackageModes(), p.getPackageEnModes()),
                p.getPackageCount(),
                PackageCalcUtil.calcPackageNum(qty, p.getPackageCount()),
                qty == null || p.getNetWeight() == null ? null : qty.multiply(p.getNetWeight()),
                PackageCalcUtil.calcPackageGrossWeight(qty, p.getPackageCount(), p.getPackageGrossWeight()),
                PackageCalcUtil.calcTotalVolume(qty, p.getPackageCount(), unitVolume),
                p.getLength(),
                p.getWidth(),
                p.getHeight(),
                pack,
                p.getRemark());
    }

    /**
     * 付款方式：每条收款计划一段，例如「T/T 30% 预付款」（销售变更单打印对比版本时也用它）
     *
     * @param plans 收款计划
     * @param en    是否英文
     * @return 付款方式文字
     */
    public static String payment(List<BizExportOrderCollectionPlan> plans, boolean en) {
        if (CollUtil.isEmpty(plans)) {
            return null;
        }
        return plans.stream().map(p -> Stream.of(
                        en ? PrintText.en(p.getSettlementMethodCnName(), p.getSettlementMethodEnName()) : p.getSettlementMethodCnName(),
                        p.getProportion() == null ? null : p.getProportion().stripTrailingZeros().toPlainString() + "%",
                        en ? PrintText.en(p.getPaymentAttributeCnName(), p.getPaymentAttributeEnName()) : p.getPaymentAttributeCnName())
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining(" ")))
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.joining(en ? "; " : "；"));
    }

    /**
     * 交期：0 指定日期，1 预付款到账后 N 天，2 全款到账后 N 天（销售变更单打印对比版本时也用它）
     *
     * @param trade 交易信息
     * @param en    是否英文
     * @return 交期文字
     */
    public static String delivery(BizExportOrderTrade trade, boolean en) {
        if (trade == null || trade.getDeliveryDateType() == null) {
            return null;
        }
        Integer days = trade.getDay();
        return switch (trade.getDeliveryDateType()) {
            case 0 -> format(trade.getDeliveryDate());
            case 1 -> days == null ? (en ? "after receipt of the deposit" : "预付款到账后")
                    : (en ? "within " + days + " days after receipt of the deposit" : "预付款到账后" + days + "个自然日内");
            default -> days == null ? (en ? "after receipt of the full payment" : "全款到账后")
                    : (en ? "within " + days + " days after receipt of the full payment" : "全款到账后" + days + "个自然日内");
        };
    }

    private String terms(BizExportOrderTrade trade) {
        if (trade == null) {
            return null;
        }
        // 条款在编辑器里保存成 HTML，打印成纯文字
        return Stream.of(trade.getClauseContent(), trade.getReplenishClauseContent())
                .map(PrintText::plain)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining("\n"));
    }

    private String shippingMark(BizExportMarkVo mark) {
        if (mark == null) {
            return null;
        }
        return Stream.of(mark.getFrontMarkDescription(), mark.getSideMarkDescription())
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining("\n"));
    }

    /** 收货地址：运输方案里「客户地址」那一条 */
    private String customerAddress(List<BizOrderTransPlanCard> cards) {
        if (CollUtil.isEmpty(cards) || CollUtil.isEmpty(cards.get(0).getTransPlans())) {
            return null;
        }
        return cards.get(0).getTransPlans().stream()
                .filter(t -> Objects.equals(t.getTransportationModeId(), BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue()))
                .map(BizOrderTransPlan::getReceivingAddress)
                .filter(CharSequenceUtil::isNotBlank)
                .findFirst().orElse(null);
    }

    /** 收款银行：订单财务信息里选的收款账户（开户行优先取支行，为空回退银行名称） */
    private static BankInfo bank(BizExportOrderFinance f) {
        return f == null ? null : new BankInfo(f.getAccountName(),
                CharSequenceUtil.blankToDefault(f.getBankOfDeposit(), f.getBankName()),
                f.getBankAccount(), f.getSwiftAccount(), f.getBankAddress());
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
