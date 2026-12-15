package com.huake.erp.print.doc.domestic;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderCollectionPlan;
import com.huake.erp.business.entity.BizDomesticOrderFinancialInfo;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizDomesticOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderCollectionPlanService;
import com.huake.erp.business.service.BizDomesticOrderFinancialInfoService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizDomesticOrderTradeService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.util.PackageCalcUtil;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseReqVo;
import com.huake.erp.business.vo.req.pd.snapshot.CommonSpuSnapshotConvertUtil;
import com.huake.erp.business.vo.resp.BizDomesticOrderBaseDetailRespVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderDetailVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderProductDetailRespVo;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.enums.BizOrderSaleTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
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
 * 内销订单的取数器：与出口订单一样按需查各部分（基础信息、产品快照与包装、费用、交易、财务、收款计划、唛头、运输方案），
 * 不走订单详情接口——详情里的产品查询会远程查可用库存（WMS），打印用不到，而且 WMS 不可用时会打印失败。
 * 赠品另起一行（单价、金额为 0），包装件数和毛重体积按行数量计算，与旧版打印一致。印章与出口订单一致：「未完成」的订单不给章。
 *
 * @author kian
 * @since 2026-11-04
 */
@Component
public class DomesticOrderPrintLoader implements PrintLoader<DomesticOrderPrint> {

    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private BizDomesticOrderBaseService domesticOrderService;
    @Resource
    private BizDomesticOrderProductService productService;
    @Resource
    private BizDomesticOrderTradeService tradeService;
    @Resource
    private BizDomesticOrderFinancialInfoService financialInfoService;
    @Resource
    private BizDomesticOrderCollectionPlanService collectionPlanService;
    @Resource
    private BizCostService costService;
    @Resource
    private BizExportOrderBaseService exportOrderService;
    @Resource
    private BizOrderTransPlanService transPlanService;
    @Resource
    private BizProductSpuSnapshotService spuSnapshotService;
    @Resource
    private BizProductPackSnapshotService packSnapshotService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PrintImageService imageService;
    @Resource
    private PrintAttachmentService attachmentService;
    @Resource
    private PrintEnglish english;

    @Override
    public Class<DomesticOrderPrint> type() {
        return DomesticOrderPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(domesticOrderService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    /**
     * 组装内销订单补充详情（不查产品可用库存，彻底解耦 WMS 远程调用）。
     * 返回与 {@link BizDomesticOrderBaseService#detail(Long)} 相同结构的 {@link BizDomesticOrderDetailVo}，
     * 兼容 field-profile.json 中 orderBase / financialInfo / orderTrade / mark / collectionPlans 等路径。
     */
    @Override
    public Object detail(Long id) {
        BizDomesticOrderBase b = domesticOrderService.getById(id);
        if (b == null) {
            return null;
        }
        BizDomesticOrderBaseDetailRespVo baseDetail = BeanUtil.copyProperties(b, BizDomesticOrderBaseDetailRespVo.class);
        List<Long> userIds = Stream.of(b.getCooperationBy(), b.getFollowerId())
                .filter(u -> u != null && u != 0L)
                .distinct()
                .toList();
        if (!userIds.isEmpty()) {
            Map<Long, String> userMap = CollUtil.emptyIfNull(sysUserService.getUserByIds(userIds)).stream()
                    .filter(u -> u.getUserId() != null && u.getRealName() != null)
                    .collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName, (a, c) -> a));
            baseDetail.setCooperationName(userMap.get(b.getCooperationBy()));
            baseDetail.setFollowerName(userMap.get(b.getFollowerId()));
        }
        List<BizFileResp> files = CollUtil.emptyIfNull(fileRelatedSearchService.getFullFileByObjId(id));
        BizDomesticOrderDetailVo detail = new BizDomesticOrderDetailVo();
        detail.setOrderBase(baseDetail);
        detail.setOrderTrade(tradeService.getTradeByOrderId(id));
        BizDomesticOrderFinancialInfo financialInfo = financialInfoService.getFinancialInfoByOrderId(id);
        if (financialInfo == null) {
            financialInfo = new BizDomesticOrderFinancialInfo();
            financialInfo.setOrderId(id);
        }
        detail.setFinancialInfo(financialInfo);
        detail.setCollectionPlans(collectionPlanService.getCollectionPlansByOrderId(id));
        detail.setOrderCosts(costService.getCostListByBillId(id));
        detail.setMark(exportOrderService.getMarkByOrderId(id, files));
        detail.setTransPlanCards(transPlanService.getTransPlanBySaleId(id,
                Objects.equals(BizOrderStatusEnum.CANCELLED.getValue(), b.getOrderStatus())));
        detail.setFiles(files);
        return detail;
    }

    @Override
    public LoadedDoc<DomesticOrderPrint> load(PrintRequest request) {
        Long id = request.id();
        BizDomesticOrderBase b = domesticOrderService.getById(id);
        if (b == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        // 模板没用到的部分不查（每一部分都是单独的查询）
        BizDomesticOrderTrade trade = request.uses("order.delivery") || request.uses("order.terms") ? tradeService.getTradeByOrderId(id) : null;
        BizDomesticOrderFinancialInfo finance = request.uses("order.invoice") || request.uses("order.tax") || request.uses("org")
                ? financialInfoService.getFinancialInfoByOrderId(id) : null;
        List<BizDomesticOrderCollectionPlan> plans = request.uses("order.payment") ? collectionPlanService.getCollectionPlansByOrderId(id) : List.of();
        String follower = !request.uses("order.follower") || b.getFollowerId() == null ? null
                : Optional.ofNullable(sysUserService.getById(b.getFollowerId())).map(SysUser::getRealName).orElse(null);
        String mark = request.uses("order.shippingMark") ? shippingMark(exportOrderService.getMarkByOrderId(id, new ArrayList<>())) : null;
        String address = request.uses("order.customer.address") ? customerAddress(transPlanService.getTransPlanBySaleId(id,
                Objects.equals(BizOrderStatusEnum.CANCELLED.getValue(), b.getOrderStatus()))) : null;
        DomesticOrderPrint data = new DomesticOrderPrint(
                b.getOrderCode(),
                format(b.getOrderDate()),
                b.getSaleType() == null ? null : BizOrderSaleTypeEnum.getDescByValue(b.getSaleType()),
                b.getCustomerOrderNumber(),
                format(b.getValidityPeriod()),
                b.getMiddlemanName(),
                b.getCurrencyType(),
                format(b.getShipmentDate()),
                b.getShippingTypeName(),
                PrintText.en(b.getShippingTypeName(), request.uses("order.shippingType") ? english.baseData(b.getShippingTypeId()) : null),
                b.getContractPlace(),
                b.getSaleDepartment(),
                PrintText.en(b.getSaleDepartment(), request.uses("order.saleDept") ? english.dept(b.getSaleDepartmentId()) : null),
                b.getSaleCompany(),
                PrintText.en(b.getSaleCompany(), request.uses("order.saleCompany") ? english.org(b.getSaleCompanyId()) : null),
                follower,
                PrintText.en(follower, follower == null ? null : english.user(b.getFollowerId())),
                delivery(trade, false),
                delivery(trade, true),
                payment(plans, null),
                payment(plans, english),
                yesNo(finance == null ? null : finance.getIsInvoice()),
                PrintEnglish.yesNo(finance == null ? null : finance.getIsInvoice()),
                yesNo(finance == null ? null : finance.getIsTax()),
                PrintEnglish.yesNo(finance == null ? null : finance.getIsTax()),
                b.getTotalProductAmount(),
                b.getTotalExpensesAmount(),
                b.getTotalOrderAmount(),
                b.getRemark(),
                terms(trade),
                mark,
                new DomesticOrderCustomer(b.getCustomerName(), b.getCustomerCode(), b.getCustomerUser(), b.getCustomerNumber(), address),
                request.uses("order.lines") ? lines(id, request.uses("order.lines.image")) : List.of(),
                request.uses("order.charges") ? charges(costService.getCostListByBillId(id)) : List.of());
        PrintOwner owner = new PrintOwner(b.getOrgId(), b.getPreparedBy(), id, b.getOrderStatus(), b.getFlowStatus(), bank(finance), b);
        return new LoadedDoc<>(data, owner, attachments(id));
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        BizDomesticOrderBaseReqVo req = query.scoped(new BizDomesticOrderBaseReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<BizDomesticOrderBasePageVo> page = domesticOrderService.findList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getOrderId()), o.getOrderCode(), o.getCustomerName(), format(o.getOrderDate())))
                .toList());
        return out;
    }

    /**
     * 可以随订单打印的附件：订单附件、订单里产品的关联文件（与出口订单同一口径）。
     * 产品关联文件按产品快照取产品 ID 再查（订单服务里的写法会先查产品详情，带远程库存查询）。
     */
    private List<PrintAttachment> attachments(Long id) {
        List<PrintAttachment> out = new ArrayList<>(attachmentService.of(
                domesticOrderService.getAttachment(id, AttachmentTypeEnum.DOCUMENT_ATTACHMENT), PrintAttachmentService.Group.DOC));
        List<BizDomesticOrderProduct> products = productService.getProductBaseListByOrderId(id);
        if (CollUtil.isNotEmpty(products)) {
            CommonSpuSnapshotConvertUtil.convert(spuSnapshotService.querySpuSnapshotByIds(
                    products.stream().map(BizDomesticOrderProduct::getSpuSnapshotId).filter(Objects::nonNull).distinct().toList()), products);
            List<Long> pdIds = products.stream().map(BizDomesticOrderProduct::getPdId).filter(Objects::nonNull).distinct().toList();
            out.addAll(attachmentService.of(fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType()),
                    PrintAttachmentService.Group.PRODUCT));
        }
        return out;
    }

    /**
     * 产品行：产品快照、包装快照、主图批量查；纯赠品数量取赠品数，含赠品的另起一行赠品（单价、金额为 0）；
     * 包装件数、毛重（包装件数 × 单件毛重）、体积（包装件数 × 单件体积）按行数量算。
     */
    private List<DomesticOrderLine> lines(Long id, boolean withImage) {
        List<BizDomesticOrderProduct> rows = productService.getProductBaseListByOrderId(id);
        if (CollUtil.isEmpty(rows)) {
            return List.of();
        }
        List<BizDomesticOrderProductDetailRespVo> products = BeanUtil.copyToList(rows, BizDomesticOrderProductDetailRespVo.class);
        CommonSpuSnapshotConvertUtil.convert(spuSnapshotService.querySpuSnapshotByIds(
                products.stream().map(BizDomesticOrderProductDetailRespVo::getSpuSnapshotId).filter(Objects::nonNull).distinct().toList()), products);
        List<Long> snapshotIds = products.stream().map(BizDomesticOrderProductDetailRespVo::getPackageSnapshotId).filter(Objects::nonNull).distinct().toList();
        Map<Long, BizProductPackSnapshot> packages = new HashMap<>();
        if (!snapshotIds.isEmpty()) {
            packSnapshotService.listByIds(snapshotIds).forEach(ps -> packages.put(ps.getPdPackageSnapshotId(), ps));
        }
        Map<Long, String> packingEn = english.packageModes(packages.values().stream().map(BizProductPackSnapshot::getPdPackageId).toList());
        // 包装信息里的重量、体积、长度单位的英文名
        Map<String, String> unitsEn = english.units(PackInfo.unitNames(packages.values()).toList());
        Map<Long, String> images = withImage ? pdImgAlbumRelationService.selectPdMainImgPathMap(
                products.stream().map(BizDomesticOrderProductDetailRespVo::getPdId).filter(Objects::nonNull).distinct().toList()) : Map.of();
        List<DomesticOrderLine> lines = new ArrayList<>();
        int no = 1;
        for (BizDomesticOrderProductDetailRespVo p : products) {
            BizProductPackSnapshot ps = p.getPackageSnapshotId() == null ? null : packages.get(p.getPackageSnapshotId());
            if (ps != null) {
                BeanUtil.copyProperties(ps, p);
                p.setPackageEnModes(packingEn.get(ps.getPdPackageId()));
            }
            boolean pureGift = Objects.equals(SalesOrderProductTypeEnum.GIFT.getCode(), p.getProductType());
            BigDecimal qty = pureGift ? p.getGiveawayCount() : p.getCount();
            String image = withImage ? imageService.url(images.get(p.getPdId())) : null;
            PackInfo pack = PackInfo.of(ps, unitsEn);
            lines.add(line(no++, p, pack, pureGift, qty, pureGift ? BigDecimal.ZERO : p.getUnitPrice(), pureGift ? BigDecimal.ZERO : p.getOrderAmount(), image));
            if (!pureGift && p.getGiveawayCount() != null && p.getGiveawayCount().compareTo(BigDecimal.ZERO) > 0) {
                lines.add(line(no++, p, pack, true, p.getGiveawayCount(), BigDecimal.ZERO, BigDecimal.ZERO, image));
            }
        }
        return lines;
    }

    private DomesticOrderLine line(int no, BizDomesticOrderProductDetailRespVo p, PackInfo pack, boolean gift, BigDecimal qty, BigDecimal price,
                                   BigDecimal amount, String image) {
        // 单件体积：包装里维护的体积优先，没有时按长×宽×高
        BigDecimal unitVolume = p.getVolume();
        if (unitVolume == null && p.getLength() != null && p.getWidth() != null && p.getHeight() != null) {
            unitVolume = p.getLength().multiply(p.getWidth()).multiply(p.getHeight());
        }
        return new DomesticOrderLine(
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
                gift ? "赠品" : "标准品",
                gift ? "Gift" : "Standard",
                p.getMeterUnitName(),
                PrintText.en(p.getMeterUnitName(), p.getMeterUnitEnName()),
                p.getMeterUnitSymbol(),
                qty,
                price,
                amount,
                p.getPackageModes(),
                PrintText.en(p.getPackageModes(), p.getPackageEnModes()),
                p.getPackageCount(),
                p.getPackageUnit(),
                PackageCalcUtil.calcPackageNum(qty, p.getPackageCount()),
                PackageCalcUtil.calcPackageGrossWeight(qty, p.getPackageCount(), p.getPackageGrossWeight()),
                PackageCalcUtil.calcTotalVolume(qty, p.getPackageCount(), unitVolume),
                p.getLength(),
                p.getWidth(),
                p.getHeight(),
                pack,
                p.getRemark());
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

    private List<DomesticOrderCharge> charges(List<BizCost> costs) {
        return CollUtil.emptyIfNull(costs).stream()
                .map(c -> new DomesticOrderCharge(c.getCostName(), PrintText.en(c.getCostName(), c.getCostEnName()), c.getCostAmount(), c.getRemarks()))
                .toList();
    }

    /**
     * 结算方式：收款计划里的结算方式去重后用顿号连接；英文时取基础资料的英文名（没填时用中文）
     *
     * @param plans   收款计划
     * @param english 英文取值；null 时中文
     * @return 结算方式
     */
    public static String payment(List<BizDomesticOrderCollectionPlan> plans, PrintEnglish english) {
        Map<Long, String> en = english == null ? new HashMap<>()
                : english.baseData(CollUtil.emptyIfNull(plans).stream().map(BizDomesticOrderCollectionPlan::getSettlementMethodId).toList());
        return CollUtil.emptyIfNull(plans).stream()
                .filter(pl -> CharSequenceUtil.isNotBlank(pl.getSettlementMethodName()))
                .map(pl -> english == null ? pl.getSettlementMethodName() : PrintText.en(pl.getSettlementMethodName(), en.get(pl.getSettlementMethodId())))
                .distinct()
                .collect(Collectors.joining(english == null ? "、" : ", "));
    }

    /**
     * 交期：0 指定日期，1 预付款到账后 N 天，2 全款到账后 N 天（与出口订单同一套说法）
     *
     * @param trade 交易信息
     * @param en    是否英文
     * @return 交期文字
     */
    public static String delivery(BizDomesticOrderTrade trade, boolean en) {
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

    private String terms(BizDomesticOrderTrade trade) {
        if (trade == null) {
            return null;
        }
        return Stream.of(trade.getClauseContent(), trade.getReplenishClauseContent())
                .map(PrintText::plain)
                .filter(s -> CharSequenceUtil.isNotBlank(s) && !"/".equals(s.trim()))
                .collect(Collectors.joining("\n"));
    }

    private String shippingMark(BizExportMarkVo mark) {
        if (mark == null) {
            return null;
        }
        return Stream.of(mark.getFrontMarkDescription(), mark.getSideMarkDescription())
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining("\n"));
    }

    /** 收款账户：订单财务信息里选的账户（开户行优先取支行，为空回退银行名称） */
    private static BankInfo bank(BizDomesticOrderFinancialInfo f) {
        return f == null ? null : new BankInfo(f.getAccountName(),
                CharSequenceUtil.blankToDefault(f.getBankOfDeposit(), f.getBankName()),
                f.getBankAccount(), null, f.getBankAddress());
    }

    private static String yesNo(Boolean b) {
        return b == null ? null : (b ? "是" : "否");
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
