package com.huake.erp.print.doc.declaration;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.print.common.PackingMath;
import com.huake.erp.print.common.PrintEnglish;
import com.huake.erp.print.common.PrintImageService;
import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElements;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import com.huake.erp.wms.vo.req.WmsDeclarationContractPageQueryReq;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentPdSettingInfo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateParcelGroup;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateParcelGroupRelation;
import com.huake.erp.wms.vo.req.WmsDeclarationOrderGenerateVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsDetailResp;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsPageVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsTradeResp;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 报关单证取数（2026-11-07）。直接用旧版打印的取数 {@link WmsDeclarationDocumentsService#getPrintDetail}（运费分摊、合计、
 * 结算方式与银行、货物名称汇总等业务口径都在那里），再整理成打印字段：产品合并过时用合并后的产品和包裹组。
 * 装箱明细按包裹组展开，每组一段连续箱号；组里的箱数、总净重 / 毛重、体积只放在第一行（合计不重复算）。
 * 数量口径与详情页一致：每箱数量为每箱打包数量（packingNum），总数量为每箱数量 × 箱数（相同包裹数），表头装箱总数量按全部包裹关系行总数量求和。
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class DeclarationPrintLoader implements PrintLoader<DeclarationPrint> {

    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private SysUserService sysUserService;
    @Resource
    private BizOrderTransPlanService transPlanService;
    @Resource
    private PrintEnglish english;
    @Resource
    private WmsDeclarationDocumentsService wmsDeclarationDocumentsService;
    @Resource
    private PrintImageService imageService;

    @Override
    public Class<DeclarationPrint> type() {
        return DeclarationPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        WmsDeclarationDocumentsBase base = wmsDeclarationDocumentsService.getById(id);
        if (base == null || Boolean.TRUE.equals(base.getIsMerged())) {
            return null;
        }
        return base.getOrgId();
    }

    @Override
    public Object detail(Long id) {
        BaseResult<WmsDeclarationDocumentsDetailResp> res = wmsDeclarationDocumentsService.getPrintDetail(id);
        return res == null ? null : res.getData();
    }

    @Override
    public LoadedDoc<DeclarationPrint> load(PrintRequest request) {
        Long id = request.id();
        BaseResult<WmsDeclarationDocumentsDetailResp> res = wmsDeclarationDocumentsService.getPrintDetail(id);
        WmsDeclarationDocumentsDetailResp d = res == null ? null : res.getData();
        if (d == null || d.getBase() == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        WmsDeclarationDocumentsBase b = d.getBase();
        WmsDeclarationDocumentsDetailResp.BaseFieldInfo info = d.getBaseFieldInfo();
        BizExportMarkVo mark = d.getMark();
        List<WmsDeclarationOrderGenerateVo> products = CollUtil.emptyIfNull(d.getProducts());
        List<WmsDeclarationDocumentUpdateParcelGroup> groups = Boolean.TRUE.equals(b.getProductMergedStatus()) ? d.getMergedParcelGroups() : d.getParcelGroups();
        Map<String, String> unitsEn = english.units(CollUtil.emptyIfNull(groups).stream().map(WmsDeclarationDocumentUpdateParcelGroup::getParcelGroupUnitName).toList());
        Map<Long, PrintEnglish.Product> productsEn = request.uses("customs.lines.customsName")
                ? english.products(products.stream().map(WmsDeclarationOrderGenerateVo::getPdId).toList()) : new HashMap<>();
        List<DeclarationPacking> packing = packing(groups, products, unitsEn);
        BizOrderTransPlan consignee = request.uses("customs.customer") ? consignee(b.getSelectedSaleOrderId()) : null;
        DeclarationPrint data = new DeclarationPrint(
                b.getDocumentCode(),
                format(b.getDocumentDate()),
                b.getSaleNo(),
                b.getCustomerOrderNumber(),
                b.getCurrencyName(),
                format(b.getDeliveryDate()),
                b.getFollowerName(),
                PrintText.en(b.getFollowerName(), request.uses("customs.follower") ? english.user(b.getFollowerId()) : null),
                b.getRemark(),
                info == null ? null : info.getEntrustingParty(),
                info == null ? null : info.getProductStr(),
                info == null ? null : info.getHsCode(),
                info == null ? null : info.getProductNumStr(),
                info == null ? null : info.getPackageType(),
                packing.stream().map(DeclarationPacking::cartons).filter(Objects::nonNull).reduce(0, Integer::sum),
                sum(packing, DeclarationPacking::qty),
                sum(packing, DeclarationPacking::netWeight),
                sum(packing, DeclarationPacking::grossWeight),
                sum(packing, DeclarationPacking::volume),
                info == null ? b.getTotalProductAmount() : info.getTotalAmount(),
                info == null ? b.getTotalExpensesAmount() : info.getTotalCostAmount(),
                info == null ? b.getTotalOrderAmount() : info.getTotalAlloyAmount(),
                mark == null ? null : mark.getFrontMarkDescription(),
                mark == null ? null : mark.getSideMarkDescription(),
                new DeclarationCustomer(b.getCustomerName(), b.getCustomerAddress(), b.getCustomerCountryName(),
                        PrintText.en(b.getCustomerCountryName(), request.uses("customs.customer.country") ? english.country(b.getCustomerCountryId()) : null),
                        b.getContactName(), b.getContactPhone(),
                        consignee == null ? null : consignee.getRecipient(), consignee == null ? null : consignee.getAddressee(),
                        consignee == null ? null : consignee.getReceivingNumber(), consignee == null ? null : consignee.getReceivingMail(),
                        consignee == null ? null : consignee.getReceivingAddress(),
                        consignee == null ? null : consignee.getPostalCode()),
                salesUser(request.uses("customs.salesUser") ? d.getPrintSaleUserId() : null),
                trade(d.getTrade(), info),
                elements(d.getElements()),
                lines(products, request.uses("customs.lines.image"), productsEn),
                packing,
                declareItems(d.getSettings(), products),
                CollUtil.emptyIfNull(d.getCosts()).stream()
                        .map(c -> new DeclarationCharge(c.getCostName(), PrintText.en(c.getCostName(), c.getCostEnName()), c.getCostAmount(), c.getRemarks())).toList());
        // 报关单证没有审批，章随时可以盖
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getCreateBy(), id, b.getDocumentStatus(), null, null, b), List.of());
    }

    /** 收件信息：销售订单运输方案里「客户地址」那一条 */
    private BizOrderTransPlan consignee(Long saleOrderId) {
        if (saleOrderId == null) {
            return null;
        }
        List<BizOrderTransPlanCard> cards = transPlanService.getTransPlanBySaleId(saleOrderId, false);
        if (CollUtil.isEmpty(cards) || CollUtil.isEmpty(cards.get(0).getTransPlans())) {
            return null;
        }
        return cards.get(0).getTransPlans().stream()
                .filter(t -> Objects.equals(t.getTransportationModeId(), BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue()))
                .findFirst().orElse(null);
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        WmsDeclarationContractPageQueryReq req = query.scoped(new WmsDeclarationContractPageQueryReq());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<WmsDeclarationDocumentsPageVo> page = wmsDeclarationDocumentsService.getDocumentsPage(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getDocumentId()), o.getDocumentCode(),
                        CharSequenceUtil.join(" · ", o.getSaleNo(), o.getCustomerName()), format(o.getDocumentDate())))
                .toList());
        return out;
    }

    private static DeclarationTrade trade(WmsDeclarationDocumentsTradeResp t, WmsDeclarationDocumentsDetailResp.BaseFieldInfo info) {
        String settlement = info == null ? null : info.getSettlementMethodName();
        String settlementEn = info == null ? null : PrintText.en(settlement, info.getSettlementMethodEnName());
        if (t == null) {
            return new DeclarationTrade(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                    null, null, null, null, null, settlement, settlementEn, null, null, null);
        }
        return new DeclarationTrade(
                info == null ? null : info.getTradeTermName(),
                info == null ? null : info.getFormCommerce(),
                t.getNatureTrade() == null ? null : (t.getNatureTrade() == 1 ? "代理出口" : "自营出口"),
                t.getTransportName(), PrintText.en(t.getTransportName(), t.getTransportNameEn()),
                t.getOriginCountry(), t.getOriginPlace(), t.getGoodsSource(), t.getShipmentCountry(),
                t.getShipmentPort(), PrintText.en(t.getShipmentPort(), t.getShipmentPortEn()),
                t.getDestinationCountry(), PrintText.en(t.getDestinationCountry(), t.getDestinationCountryEn()),
                t.getDestinationPort(), PrintText.en(t.getDestinationPort(), t.getDestinationPortEn()),
                t.getFreight(), t.getPremium(), t.getIncidentals(), t.getCreditCode(), format(t.getCreditDate()),
                settlement, settlementEn,
                info == null ? null : info.getBankName(),
                info == null ? null : info.getBankAccount(),
                info == null ? null : info.getBankAddress());
    }

    private static DeclarationElements elements(WmsDeclarationDocumentsElements e) {
        if (e == null) {
            return new DeclarationElements(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        return new DeclarationElements(
                e.getDeclarationStatus() == null ? null : (e.getDeclarationStatus() == 1 ? "代理报关" : "自主报关"),
                e.getCustomsRecordNumber(), e.getManufacturer(), e.getContainerNumber(), e.getVoyageNumber(), e.getFlightNumber(),
                e.getWaybillNumber(), e.getApprovalNumber(), e.getLicenseNumber(), e.getExemptionNature(), e.getPackagingType(),
                e.getItemCount(), e.getAttachedDocuments(), e.getBillNetWeight(), e.getBillGrossWeight());
    }

    private List<DeclarationLine> lines(List<WmsDeclarationOrderGenerateVo> products, boolean withImage, Map<Long, PrintEnglish.Product> productsEn) {
        List<DeclarationLine> out = new ArrayList<>();
        int no = 1;
        for (WmsDeclarationOrderGenerateVo p : products) {
            out.add(new DeclarationLine(no++, withImage ? imageService.url(p.getPdMainPath()) : null, p.getSourceSalesOrderCode(), p.getPdCode(),
                    p.getPdCnName(), PrintText.en(p.getPdCnName(), p.getPdEnName()),
                    p.getPdCnModel(), PrintText.en(p.getPdCnModel(), p.getPdEnModel()),
                    p.getSpecsCnName(), PrintText.en(p.getSpecsCnName(), p.getSpecsEnName()),
                    p.getCustomsCnName(), PrintText.en(p.getCustomsCnName(), Optional.ofNullable(productsEn.get(p.getPdId())).map(PrintEnglish.Product::customs).orElse(null)),
                    p.getCustomsCode(),
                    p.getMeterUnitName(), PrintText.en(p.getMeterUnitName(), p.getMeterUnitNameEn()), p.getMeterUnitNameSymbol(),
                    p.getOrderNum(), p.getUnitPrice(), p.getOrderAmount(), p.getShareEquallyAmount(),
                    p.getOriginCountry(), p.getGoodsSource(), p.getDestinationCountry(), cleanLineBreaks(p.getExemptionNature()),
                    p.getPackageModes(), PrintText.en(p.getPackageModes(), p.getPackageEnModes()),
                    p.getRemark()));
        }
        return out;
    }

    /** 申报要素：每个产品的每一项一行（按排序），没设要素的产品只出一行 */
    private static List<DeclarationElementRow> declareItems(List<WmsDeclarationDocumentPdSettingInfo> settings,
                                                            List<WmsDeclarationOrderGenerateVo> products) {
        Map<Long, String> hsCodes = products.stream().filter(p -> p.getPdId() != null && p.getCustomsCode() != null)
                .collect(Collectors.toMap(WmsDeclarationOrderGenerateVo::getPdId, WmsDeclarationOrderGenerateVo::getCustomsCode, (a, x) -> a));
        List<DeclarationElementRow> out = new ArrayList<>();
        int no = 1;
        for (WmsDeclarationDocumentPdSettingInfo s : CollUtil.emptyIfNull(settings)) {
            List<WmsDeclarationDocumentPdSettingInfo.SettingInfo> items = CollUtil.emptyIfNull(s.getSettingInfos()).stream()
                    .sorted(Comparator.comparing(i -> i.getSort() == null ? Integer.MAX_VALUE : i.getSort())).toList();
            String hs = hsCodes.get(s.getPdId());
            if (items.isEmpty()) {
                out.add(new DeclarationElementRow(no, s.getPdCnName(), hs, null, null));
            }
            for (WmsDeclarationDocumentPdSettingInfo.SettingInfo i : items) {
                out.add(new DeclarationElementRow(no, s.getPdCnName(), hs, i.getSettingName(), i.getSettingDesc()));
            }
            no++;
        }
        return out;
    }

    /** 装箱明细：每个包裹组一段连续箱号，组里每种产品一行；组的箱数、重量、体积只放在第一行 */
    private static List<DeclarationPacking> packing(List<WmsDeclarationDocumentUpdateParcelGroup> groups,
                                                    List<WmsDeclarationOrderGenerateVo> products, Map<String, String> unitsEn) {
        Map<Long, String> packingEn = products.stream().filter(p -> p.getPdId() != null)
                .collect(Collectors.toMap(WmsDeclarationOrderGenerateVo::getPdId, p -> CharSequenceUtil.nullToEmpty(p.getPackageEnModes()), (a, x) -> a));
        Map<Long, String> enNames = products.stream().filter(p -> p.getPdId() != null)
                .collect(Collectors.toMap(WmsDeclarationOrderGenerateVo::getPdId, p -> CharSequenceUtil.nullToEmpty(p.getPdEnName()), (a, x) -> a));
        List<DeclarationPacking> out = new ArrayList<>();
        int next = 1;
        for (WmsDeclarationDocumentUpdateParcelGroup g : CollUtil.emptyIfNull(groups)) {
            int copies = g.getParcelGroupCopyNum() == null ? 0 : g.getParcelGroupCopyNum();
            String cartonNo = PackingMath.cartonNo(next, copies);
            next += copies;
            String size = PackingMath.size(g.getLength(), g.getWidth(), g.getHeight());
            BigDecimal volume = PackingMath.volume(g.getLength(), g.getWidth(), g.getHeight(), copies);
            boolean first = true;
            for (WmsDeclarationDocumentUpdateParcelGroupRelation r : CollUtil.emptyIfNull(g.getRelations())) {
                String en = enNames.get(r.getPdId());
                BigDecimal lineQty = r.getPackingNum() != null ? total(r.getPackingNum(), copies) : r.getTotalPackingNum();
                out.add(new DeclarationPacking(g.getParcelGroupCode(), cartonNo,
                        first ? copies : null, g.getParcelGroupUnitName(), PrintText.en(g.getParcelGroupUnitName(), unitsEn.get(g.getParcelGroupUnitName())),
                        r.getPdCode(),
                        r.getPdCnName(), PrintText.en(r.getPdCnName(), en), r.getCustomsCode(),
                        r.getPackingNum(), lineQty,
                        g.getNetWeight(), g.getGrossWeight(),
                        first ? total(g.getNetWeight(), copies) : null, first ? total(g.getGrossWeight(), copies) : null,
                        size, first ? volume : null, r.getPackageModes(), PrintText.en(r.getPackageModes(), packingEn.get(r.getPdId()))));
                first = false;
            }
        }
        return out;
    }

    /** 清理旧版 Excel 打印按每 6 字强插的换行符 */
    private static String cleanLineBreaks(String s) {
        return s == null ? null : s.replace("\r\n", "").replace("\n", "").replace("\r", "");
    }

    /** 包裹组的总重量：包裹信息里的净重、毛重是每箱的，乘相同包裹数（与旧版装箱单的汇总包装净重、毛重一致） */
    private static BigDecimal total(BigDecimal perCarton, int copies) {
        return perCarton == null ? null : perCarton.multiply(BigDecimal.valueOf(copies));
    }

    private static BigDecimal sum(List<DeclarationPacking> packing, Function<DeclarationPacking, BigDecimal> f) {
        return packing.stream().map(f).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** 销售制单人：选择唛头对应的销售订单的制单人 */
    private DeclarationSalesUser salesUser(Long userId) {
        SysUser user = userId == null ? null : sysUserService.getById(userId);
        return user == null ? null : new DeclarationSalesUser(user.getRealName(), PrintText.en(user.getRealName(), user.getUserEnName()),
                user.getPhoneNumber(), user.getSpecialEmail());
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
