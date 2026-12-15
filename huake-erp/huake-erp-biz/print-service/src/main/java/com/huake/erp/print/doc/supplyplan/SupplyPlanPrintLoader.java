package com.huake.erp.print.doc.supplyplan;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanReqVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanPageVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizOrderSaleTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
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
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 供货计划单取数（2026-11-07）。旧版没有打印，按内部单据新做：订单信息 + 每个产品的备货 SKU（备货方式、供货商、数量、可用库存）。
 * 产品与 SKU 用业务现有的查询（会顺带查可用库存）；图片模板用到才查。印章：没开审批，或审批通过才给。
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class SupplyPlanPrintLoader implements PrintLoader<SupplyPlanPrint> {

    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private PrintEnglish english;
    @Resource
    private BizSupplyPlanService bizSupplyPlanService;
    @Resource
    private BizSupplyPlanProductService bizSupplyPlanProductService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private PrintImageService imageService;

    @Override
    public Class<SupplyPlanPrint> type() {
        return SupplyPlanPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.SUPPLY_PLAN.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(bizSupplyPlanService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return Map.of("supplyPlanProducts", CollUtil.emptyIfNull(bizSupplyPlanProductService.getProductBySupplyPlanId(id)));
    }

    @Override
    public LoadedDoc<SupplyPlanPrint> load(PrintRequest request) {
        Long id = request.id();
        BizSupplyPlanBase b = bizSupplyPlanService.getById(id);
        if (b == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        boolean needLines = request.uses("plan.lines") || request.uses("plan.productQty");
        List<SupplyPlanLine> lines = needLines ? lines(id, request.uses("plan.lines.image")) : List.of();
        String follower = userName(b.getFollowerId(), request.uses("plan.follower"));
        String cooperation = userName(b.getCooperationBy(), request.uses("plan.cooperation"));
        SupplyPlanPrint data = new SupplyPlanPrint(
                b.getCode(),
                format(b.getBillDate()),
                b.getCurrencyName(),
                format(b.getDeliveryDate()),
                format(b.getShipmentDate()),
                b.getSaleOrderCode(),
                b.getSaleType() == null ? null : CharSequenceUtil.emptyToNull(BizOrderSaleTypeEnum.getDescByValue(b.getSaleType())),
                b.getSourceOrderByName(),
                PrintText.en(b.getSourceOrderByName(), request.uses("plan.salesman") ? english.user(b.getSourceOrderBy()) : null),
                follower,
                PrintText.en(follower, follower == null ? null : english.user(b.getFollowerId())),
                cooperation,
                PrintText.en(cooperation, cooperation == null ? null : english.user(b.getCooperationBy())),
                b.getRemark(),
                needLines ? productQty(lines) : null,
                new SupplyPlanCustomer(b.getCustomerName(), b.getCustomerCode(), b.getCustomerCountry(),
                        PrintText.en(b.getCustomerCountry(), request.uses("plan.customer.country") ? english.customerCountry(b.getCustomerId()) : null)),
                lines);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), id, b.getStatus(), b.getFlowStatus(), null, b), List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        BizSupplyPlanReqVo req = query.scoped(new BizSupplyPlanReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<BizSupplyPlanPageVo> page = bizSupplyPlanService.findList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getId()), o.getCode(), o.getSaleOrderCode(), format(o.getBillDate())))
                .toList());
        return out;
    }

    /** 产品与备货 SKU：每个 SKU 一行，产品各列每行都带（模板按行号合并）；没有 SKU 的产品只有一行 */
    private List<SupplyPlanLine> lines(Long id, boolean withImage) {
        List<BizSupplyPlanProduct> products = CollUtil.emptyIfNull(bizSupplyPlanProductService.getProductBySupplyPlanId(id));
        Map<Long, String> images = withImage && !products.isEmpty() ? pdImgAlbumRelationService.selectPdMainImgPathMap(
                products.stream().map(BizSupplyPlanProduct::getPdId).filter(Objects::nonNull).distinct().toList()) : Map.of();
        List<SupplyPlanLine> out = new ArrayList<>();
        int no = 1;
        for (BizSupplyPlanProduct p : products) {
            String image = withImage ? imageService.url(images.get(p.getPdId())) : null;
            List<BizSupplyPlanProductSku> skus = CollUtil.emptyIfNull(p.getSkuList());
            if (skus.isEmpty()) {
                out.add(line(no, image, p, null));
            }
            for (BizSupplyPlanProductSku s : skus) {
                out.add(line(no, image, p, s));
            }
            no++;
        }
        return out;
    }

    private static SupplyPlanLine line(int no, String image, BizSupplyPlanProduct p, BizSupplyPlanProductSku s) {
        return new SupplyPlanLine(no, image, p.getPdCode(),
                p.getPdCnName(), PrintText.en(p.getPdCnName(), p.getPdEnName()),
                p.getPdCnModel(), PrintText.en(p.getPdCnModel(), p.getPdEnModel()),
                p.getSpecsCnName(), PrintText.en(p.getSpecsCnName(), p.getSpecsEnName()),
                p.getMeterUnitName(), PrintText.en(p.getMeterUnitName(), p.getMeterUnitEnName()),
                p.getNormalQuantity(),
                p.getGiveawayQuantity(),
                s == null ? null : BizPdStockUpEnum.getNameByType(s.getStockUp()),
                s == null ? null : s.getSkuPdCode(),
                s == null ? null : s.getSupplierName(),
                s == null ? null : s.getManufacturerNo(),
                s == null ? null : s.getSkuNormalQuantity(),
                s == null ? null : s.getSkuGiveawayQuantity(),
                s == null ? null : s.getAvailableStock(),
                s == null ? null : s.getProductionCycle(),
                s == null ? null : CharSequenceUtil.blankToDefault(s.getSkuPdRemark(), null));
    }

    /** 标品数量合计：按产品算（同一产品的几行 SKU 只算一次） */
    private static BigDecimal productQty(List<SupplyPlanLine> lines) {
        BigDecimal total = BigDecimal.ZERO;
        Integer last = null;
        for (SupplyPlanLine l : lines) {
            if (!Objects.equals(l.no(), last) && l.qty() != null) {
                total = total.add(l.qty());
            }
            last = l.no();
        }
        return total;
    }

    private String userName(Long userId, boolean used) {
        return !used || userId == null || userId == 0L ? null : sysUserQueryService.getUserName(userId);
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
