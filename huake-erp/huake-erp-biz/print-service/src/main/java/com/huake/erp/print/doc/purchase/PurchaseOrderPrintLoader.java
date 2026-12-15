package com.huake.erp.print.doc.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.bp.service.BpSupplierArchivesDetailsService;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizPurchaseOrderFinanceService;
import com.huake.erp.business.service.BizPurchaseOrderPaymentService;
import com.huake.erp.business.service.BizPurchaseOrderLogisticsService;
import com.huake.erp.business.service.BizPurchaseOrderTradeService;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.util.PackageCalcUtil;
import com.huake.erp.business.vo.req.BizPurchaseOrderReqVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderListVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Resource;

/**
 * 采购订单的取数器：按需查各部分（基础信息、产品与包装快照、财务、交易、物流、费用、供货商档案）。
 * 只打印订单当前内容；旧版打印在详情页可以按变更版本打印，新版先不做（打印预览页没有版本选择）。
 * 赠品另起一行（单价、金额为 0），包装件数和毛重体积按行数量计算。印章与报价单一致：没开审批，或审批通过才给章。
 *
 * @author kian
 * @since 2026-11-04
 */
@Component
public class PurchaseOrderPrintLoader implements PrintLoader<PurchaseOrderPrint> {

    private static final String DATE = "yyyy-MM-dd";
    private static final int BANK_STATUS_ENABLED = 0;
    private static final int BANK_IS_DEFAULT = 0;
    /** 唛头图片也存在订单附件里，不当附件打印 */
    private static final Set<Integer> MARK_FILES = Set.of(FileBizTypeEnum.GENUINE_MARK.getBizType(), FileBizTypeEnum.SIDE_MARK.getBizType());

    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private PrintEnglish english;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizPurchaseOrderPaymentService paymentService;
    @Resource
    private BizPurchaseOrderFinanceService financeService;
    @Resource
    private BizPurchaseOrderTradeService tradeService;
    @Resource
    private BizPurchaseOrderLogisticsService logisticsService;
    @Resource
    private BizCostService costService;
    @Resource
    private BpSupplierArchivesDetailsService supplierDetailsService;
    @Resource
    private BizProductPackSnapshotService packSnapshotService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PrintImageService imageService;
    @Resource
    private PrintAttachmentService attachmentService;

    @Override
    public Class<PurchaseOrderPrint> type() {
        return PurchaseOrderPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.PURCHASE_ORDER.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(purchaseQueryService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        BizPurchaseOrderBase base = purchaseQueryService.getById(id);
        fillUserNames(base);
        BizPurchaseOrderLogistics logistics = logisticsService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderLogistics>().eq(BizPurchaseOrderLogistics::getPurchaseId, id), false);
        logistics = fillMarkFiles(id, logistics);
        Map<String, Object> detail = new HashMap<>();
        detail.put("purchaseBaseVo", base);
        detail.put("purchaseFinanceVo", financeService.getOne(new LambdaQueryWrapper<BizPurchaseOrderFinance>().eq(BizPurchaseOrderFinance::getPurchaseId, id), false));
        detail.put("purchaseTradeVo", tradeService.getOne(new LambdaQueryWrapper<BizPurchaseOrderTrade>().eq(BizPurchaseOrderTrade::getPurchaseId, id), false));
        detail.put("purchaseLogisticsVo", logistics);
        detail.put("purchasePaymentList", paymentService.list(new LambdaQueryWrapper<BizPurchaseOrderPayment>().eq(BizPurchaseOrderPayment::getPurchaseId, id)));
        detail.put("purchaseExpenseList", costService.getCostListByBillId(id));
        return detail;
    }

    @Override
    public LoadedDoc<PurchaseOrderPrint> load(PrintRequest request) {
        Long id = request.id();
        BizPurchaseOrderBase b = purchaseQueryService.getById(id);
        if (b == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        // 模板没用到的部分不查（每一部分都是单独的查询）
        BizPurchaseOrderFinance finance = request.uses("purchase.payment") || request.uses("purchase.tax")
                ? financeService.getOne(new LambdaQueryWrapper<BizPurchaseOrderFinance>().eq(BizPurchaseOrderFinance::getPurchaseId, id), false) : null;
        BizPurchaseOrderTrade trade = request.uses("purchase.delivery") || request.uses("purchase.terms")
                ? tradeService.getOne(new LambdaQueryWrapper<BizPurchaseOrderTrade>().eq(BizPurchaseOrderTrade::getPurchaseId, id), false) : null;
        BizPurchaseOrderLogistics logistics = request.uses("purchase.receiver") || request.uses("purchase.shippingMark")
                ? logisticsService.getOne(new LambdaQueryWrapper<BizPurchaseOrderLogistics>().eq(BizPurchaseOrderLogistics::getPurchaseId, id), false) : null;
        BpSupplierArchivesDetails supplier = b.getSupplierId() != null && (request.uses("purchase.supplier.telephone")
                || request.uses("purchase.supplier.address") || request.uses("purchase.supplier.postCode") || request.uses("purchase.supplier.creditCode"))
                ? supplierDetailsService.getOne(new LambdaQueryWrapper<BpSupplierArchivesDetails>()
                .eq(BpSupplierArchivesDetails::getSupplierId, b.getSupplierId()), false) : null;
        boolean needBank = request.uses("purchase.supplier.bankAccountName") || request.uses("purchase.supplier.bankName")
                || request.uses("purchase.supplier.bankAccount");
        SysBankAccount bank = b.getSupplierId() != null && needBank ? supplierBank(b.getSupplierId()) : null;
        String follower = request.uses("purchase.follower") ? userName(b.getFollowerId()) : null;
        if (CharSequenceUtil.isNotBlank(follower)) {
            b.setFollowerName(follower);
        }
        if (CharSequenceUtil.isBlank(b.getCooperationName())) {
            b.setCooperationName(userName(b.getCooperationBy()));
        }
        PurchaseOrderPrint data = new PurchaseOrderPrint(
                b.getOrderCode(),
                format(b.getOrderDate()),
                b.getPurchaseType() == null ? null : PurchaseTypeEnum.getDescByValue(b.getPurchaseType()),
                b.getFactoryNum(),
                b.getCurrencyName(),
                b.getDeptName(),
                PrintText.en(b.getDeptName(), request.uses("purchase.dept") ? english.dept(b.getDeptId()) : null),
                b.getCompanyName(),
                PrintText.en(b.getCompanyName(), request.uses("purchase.company") ? english.org(b.getOrgId()) : null),
                b.getSignPlace(),
                follower,
                PrintText.en(follower, follower == null ? null : english.user(b.getFollowerId())),
                b.getSaleOrderCode(),
                trade == null ? null : format(trade.getDeliveryDate()),
                payment(finance),
                finance == null || finance.getTax() == null ? null : (Boolean.TRUE.equals(finance.getTax()) ? "是" : "否"),
                PrintEnglish.yesNo(finance == null ? null : finance.getTax()),
                b.getTotalProductAmount(),
                b.getTotalExpensesAmount(),
                b.getTotalOrderAmount(),
                b.getRemark(),
                trade == null ? null : clause(trade.getClauseContent()),
                trade == null ? null : clause(trade.getReplenishClauseContent()),
                shippingMark(logistics),
                new PurchaseOrderSupplier(b.getSupplierName(), b.getSupplierCode(), b.getContactName(), b.getContactNum(),
                        supplier == null ? null : supplier.getTelephone(),
                        supplier == null ? null : supplier.getBusinessAddress(),
                        supplier == null ? null : supplier.getPostCode(),
                        supplier == null ? null : supplier.getCertificatesNo(),
                        bank == null ? null : bank.getAccountName(),
                        bank == null ? null : CharSequenceUtil.blankToDefault(bank.getBankOfDeposit(), bank.getBankName()),
                        bank == null ? null : bank.getBankAccount()),
                logistics == null ? new PurchaseOrderReceiver(null, null, null, null, null)
                        : new PurchaseOrderReceiver(logistics.getReceiveUnit(), logistics.getReceiveName(), logistics.getContactNumber(),
                        logistics.getReceiveAddress(), logistics.getPostcode()),
                request.uses("purchase.lines") ? lines(id, request.uses("purchase.lines.image")) : List.of(),
                request.uses("purchase.charges") ? charges(costService.getCostListByBillId(id)) : List.of());
        PrintOwner owner = new PrintOwner(b.getOrgId(), b.getPreparedBy(), id, b.getOrderStatus(), b.getFlowState(), null, b);
        return new LoadedDoc<>(data, owner, attachments(id));
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        BizPurchaseOrderReqVo req = query.scoped(new BizPurchaseOrderReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<BizPurchaseOrderListVo> page = purchaseQueryService.getList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getOrderId()), o.getOrderCode(), o.getSupplierName(), format(o.getOrderDate())))
                .toList());
        return out;
    }

    /** 可以随订单打印的附件：订单附件（不含唛头图片） */
    private List<PrintAttachment> attachments(Long id) {
        return attachmentService.of(CollUtil.emptyIfNull(fileRelatedSearchService.getFullFileByObjId(id)).stream()
                .filter(f -> f.getBizType() == null || !MARK_FILES.contains(f.getBizType())).toList(), PrintAttachmentService.Group.DOC);
    }

    /**
     * 产品行：产品快照随产品一起查出，包装快照、主图批量查；含赠品的另起一行赠品（单价、金额为 0）；
     * 包装件数、毛重（包装件数 × 单件毛重）、体积（包装件数 × 单件体积）按行数量算。
     */
    private List<PurchaseOrderLine> lines(Long id, boolean withImage) {
        List<BizPurchaseOrderProduct> products = purchaseQueryService.getPurchaseOrderProducts(id);
        if (CollUtil.isEmpty(products)) {
            return List.of();
        }
        List<Long> snapshotIds = products.stream().map(BizPurchaseOrderProduct::getPackageSnapshotId).filter(Objects::nonNull).distinct().toList();
        Map<Long, BizProductPackSnapshot> packages = new HashMap<>();
        if (!snapshotIds.isEmpty()) {
            packSnapshotService.listByIds(snapshotIds).forEach(ps -> packages.put(ps.getPdPackageSnapshotId(), ps));
        }
        Map<Long, String> packingEn = english.packageModes(packages.values().stream().map(BizProductPackSnapshot::getPdPackageId).toList());
        // 包装信息里的重量、体积、长度单位的英文名
        Map<String, String> unitsEn = english.units(PackInfo.unitNames(packages.values()).toList());
        Map<Long, String> images = withImage ? pdImgAlbumRelationService.selectPdMainImgPathMap(
                products.stream().map(BizPurchaseOrderProduct::getPdId).filter(Objects::nonNull).distinct().toList()) : Map.of();
        List<PurchaseOrderLine> lines = new ArrayList<>();
        int no = 1;
        for (BizPurchaseOrderProduct p : products) {
            BizProductPackSnapshot ps = p.getPackageSnapshotId() == null ? null : packages.get(p.getPackageSnapshotId());
            String image = withImage ? imageService.url(images.get(p.getPdId())) : null;
            String packing = ps == null ? null : packingEn.get(ps.getPdPackageId());
            PackInfo pack = PackInfo.of(ps, unitsEn);
            lines.add(line(no++, p, ps, pack, packing, false, p.getPurchaseNum(), p.getUnitPrice(), p.getOrderPrice(), image));
            if (p.getGiveawayNum() != null && p.getGiveawayNum().compareTo(BigDecimal.ZERO) > 0) {
                lines.add(line(no++, p, ps, pack, packing, true, p.getGiveawayNum(), BigDecimal.ZERO, BigDecimal.ZERO, image));
            }
        }
        return lines;
    }

    private PurchaseOrderLine line(int no, BizPurchaseOrderProduct p, BizProductPackSnapshot ps, PackInfo pack, String packingEn, boolean gift, BigDecimal qty,
                                   BigDecimal price, BigDecimal amount, String image) {
        BigDecimal pcsPerCarton = ps != null && ps.getPackageCount() != null ? ps.getPackageCount() : p.getPackageCount();
        String packing = ps != null && ps.getPackageModes() != null ? ps.getPackageModes() : p.getPackageModes();
        // 单件体积：包装里维护的体积优先，没有时按长×宽×高
        BigDecimal unitVolume = null;
        BigDecimal unitGross = null;
        if (ps != null) {
            unitGross = ps.getPackageGrossWeight();
            unitVolume = ps.getVolume();
            if (unitVolume == null && ps.getLength() != null && ps.getWidth() != null && ps.getHeight() != null) {
                unitVolume = ps.getLength().multiply(ps.getWidth()).multiply(ps.getHeight());
            }
        }
        return new PurchaseOrderLine(
                no,
                image,
                p.getPdCode(),
                p.getPdCnName(),
                PrintText.en(p.getPdCnName(), p.getPdEnName()),
                p.getPdCnModel(),
                PrintText.en(p.getPdCnModel(), p.getPdEnModel()),
                p.getSpecsCnName(),
                PrintText.en(p.getSpecsCnName(), p.getSpecsEnName()),
                p.getBrandNameCn(),
                PrintText.en(p.getBrandNameCn(), p.getBrandNameEn()),
                p.getManufacturerNo(),
                gift ? "赠品" : "标准品",
                gift ? "Gift" : "Standard",
                p.getMeterUnitName(),
                PrintText.en(p.getMeterUnitName(), p.getMeterUnitEnName()),
                p.getMeterUnitSymbol(),
                qty,
                price,
                amount,
                p.getValueAddedTax(),
                p.getDeliveryCycle(),
                packing,
                PrintText.en(packing, packingEn),
                pcsPerCarton,
                ps != null && ps.getPackageUnit() != null ? ps.getPackageUnit() : p.getPackageUnit(),
                PackageCalcUtil.calcPackageNum(qty, pcsPerCarton),
                PackageCalcUtil.calcPackageGrossWeight(qty, pcsPerCarton, unitGross),
                PackageCalcUtil.calcTotalVolume(qty, pcsPerCarton, unitVolume),
                ps == null ? null : ps.getLength(),
                ps == null ? null : ps.getWidth(),
                ps == null ? null : ps.getHeight(),
                pack,
                p.getRemark());
    }

    /** 供货商的收款账户：仅查启用账户，默认账户（isDefault=0）优先，否则按创建时间最早取第一条 */
    private SysBankAccount supplierBank(Long supplierId) {
        List<SysBankAccount> accounts = bankAccountService.lambdaQuery()
                .eq(SysBankAccount::getModuleName, "Supplier")
                .eq(SysBankAccount::getModuleId, supplierId)
                .eq(SysBankAccount::getAccountStatus, BANK_STATUS_ENABLED)
                .orderByAsc(SysBankAccount::getIsDefault)
                .orderByAsc(SysBankAccount::getCreateTime)
                .list();
        if (CollUtil.isEmpty(accounts)) {
            return null;
        }
        return accounts.stream()
                .filter(a -> Objects.equals(BANK_IS_DEFAULT, a.getIsDefault()))
                .findFirst()
                .orElse(accounts.get(0));
    }

    /** 补查采购订单的唛头附件（正唛/侧唛），填到物流对象供补充字段读取 */
    private BizPurchaseOrderLogistics fillMarkFiles(Long id, BizPurchaseOrderLogistics logistics) {
        BizFileResp frontMark = null;
        BizFileResp sideMark = null;
        for (BizFileResp file : CollUtil.emptyIfNull(fileRelatedSearchService.getFullFileByObjId(id))) {
            if (Objects.equals(file.getBizType(), FileBizTypeEnum.GENUINE_MARK.getBizType()) && frontMark == null) {
                frontMark = file;
            } else if (Objects.equals(file.getBizType(), FileBizTypeEnum.SIDE_MARK.getBizType()) && sideMark == null) {
                sideMark = file;
            }
        }
        if (frontMark == null && sideMark == null) {
            return logistics;
        }
        BizPurchaseOrderLogistics out = logistics == null ? new BizPurchaseOrderLogistics() : logistics;
        out.setFrontMarkFilePath(frontMark);
        out.setSideMarkFilePath(sideMark);
        return out;
    }

    /** 回填非持久化用户姓名（跟单员、协作人） */
    private void fillUserNames(BizPurchaseOrderBase base) {
        if (base == null) {
            return;
        }
        if (CharSequenceUtil.isBlank(base.getFollowerName())) {
            base.setFollowerName(userName(base.getFollowerId()));
        }
        if (CharSequenceUtil.isBlank(base.getCooperationName())) {
            base.setCooperationName(userName(base.getCooperationBy()));
        }
    }

    private String userName(Long userId) {
        return userId == null || userId == 0L ? null : sysUserQueryService.getUserName(userId);
    }

    private List<PurchaseOrderCharge> charges(List<BizCost> costs) {
        return CollUtil.emptyIfNull(costs).stream()
                .map(c -> new PurchaseOrderCharge(c.getCostName(), PrintText.en(c.getCostName(), c.getCostEnName()), c.getCostAmount(), c.getRemarks()))
                .toList();
    }

    /**
     * 付款条件：0 按订单付款，1 指定日期付款（每月 N 日支付上月 / 本月），2 按账期付款（账期 N 天），3 自定义条件（与旧版打印同一口径）。
     * 采购变更单对比版本时也用
     *
     * @param f 财务信息
     * @return 付款条件文字
     */
    public static String payment(BizPurchaseOrderFinance f) {
        if (f == null || f.getPaymentClause() == null) {
            return null;
        }
        return switch (f.getPaymentClause()) {
            case 0 -> "按订单付款";
            case 1 -> f.getPaymentDateDay() == null || f.getPaymentDateMonth() == null ? "指定日期付款"
                    : "指定日期付款（每月 " + f.getPaymentDateDay() + " 日支付" + (f.getPaymentDateMonth() == 0 ? "上月" : "本月") + "）";
            case 2 -> f.getPaymentDays() == null ? "按账期付款" : "按账期付款（账期 " + f.getPaymentDays() + " 天）";
            case 3 -> f.getCustomizeCondition();
            default -> null;
        };
    }

    /**
     * 条款文字（编辑器里存的是 HTML，打印成纯文字；旧版取数没填补充条款时写成「/」，这里去掉）
     *
     * @param html 条款内容
     * @return 条款文字，没填时为 null
     */
    public static String clause(String html) {
        String text = PrintText.plain(html);
        return CharSequenceUtil.isBlank(text) || "/".equals(text.trim()) ? null : text;
    }

    private String shippingMark(BizPurchaseOrderLogistics l) {
        if (l == null) {
            return null;
        }
        return Stream.of(l.getFrontMarkDescription(), l.getSideMarkDescription())
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining("\n"));
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
