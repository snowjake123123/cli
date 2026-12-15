package com.huake.erp.print.doc.packing;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.print.common.PrintEnglish;
import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.common.PackingMath;
import com.huake.erp.print.common.PrintImageService;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import com.huake.erp.wms.vo.req.WmsProductParcelGroupRelation;
import com.huake.erp.wms.vo.resp.WmsPackingDetailResp;
import com.huake.erp.wms.vo.resp.WmsPackingPageVo;
import com.huake.erp.wms.vo.resp.WmsPackingProductResp;
import com.huake.erp.wms.vo.search.WmsPackingQueryReq;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Resource;

/**
 * 拣配包装单取数（2026-11-07）：旧版打印数据就是单据详情（产品、包裹组、唛头），这里同样取详情；
 * 装箱明细按包裹组展开，每组一段连续箱号，组的箱数、净毛重、体积只放在第一行（合计不重复算）。拣配包装单没有审批，章随时可盖。
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class PackingSheetPrintLoader implements PrintLoader<PackingSheetPrint> {

    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private PrintEnglish english;
    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private PrintImageService imageService;

    @Override
    public Class<PackingSheetPrint> type() {
        return PackingSheetPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.PACKING_SHEET.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(wmsPackingBaseService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        BaseResult<WmsPackingDetailResp> res = wmsPackingBaseService.detail(id);
        return res == null ? null : res.getData();
    }

    @Override
    public LoadedDoc<PackingSheetPrint> load(PrintRequest request) {
        BaseResult<WmsPackingDetailResp> res = wmsPackingBaseService.detail(request.id());
        WmsPackingDetailResp d = res == null ? null : res.getData();
        if (d == null || d.getPackingBase() == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        WmsPackingBase b = d.getPackingBase();
        BizExportMarkVo mark = d.getLogistics();
        boolean withImage = request.uses("packing.lines.image");
        List<WmsPackingProductResp> products = CollUtil.emptyIfNull(d.getProducts());
        List<WmsPackingUpdateParcelGroup> groups = CollUtil.emptyIfNull(d.getParcels());
        // 英文：产品按编码取产品档案，单位按计量单位英文名
        Map<String, PrintEnglish.Product> pdEn = english.productsByCode(Stream.concat(products.stream().map(WmsPackingProductResp::getPdCode),
                groups.stream().flatMap(g -> CollUtil.emptyIfNull(g.getRelations()).stream()).map(WmsProductParcelGroupRelation::getPdCode)).toList());
        Map<String, String> unitsEn = english.units(Stream.concat(
                products.stream().flatMap(p -> Stream.of(p.getMeterUnitName(), p.getPackageUnit())),
                groups.stream().map(WmsPackingUpdateParcelGroup::getParcelGroupUnitName)).toList());
        List<PackingLine> lines = new ArrayList<>();
        int no = 1;
        for (WmsPackingProductResp p : products) {
            PrintEnglish.Product en = pdEn.get(p.getPdCode());
            lines.add(new PackingLine(no++, withImage ? imageService.url(p.getPdMainPath()) : null, p.getSaleOrderCode(), p.getPdCode(),
                    p.getSkuPdCode(), p.getPdCnName(), PrintText.en(p.getPdCnName(), en == null ? null : en.name()),
                    p.getPdCnModel(), PrintText.en(p.getPdCnModel(), en == null ? null : en.model()),
                    p.getSpecsCnName(), PrintText.en(p.getSpecsCnName(), en == null ? null : en.spec()),
                    p.getMeterUnitName(), PrintText.en(p.getMeterUnitName(), en != null && en.unit() != null ? en.unit() : unitsEn.get(p.getMeterUnitName())),
                    p.getOrderNum(), p.getSendNum(), p.getPackingNum(), p.getPackageCount(),
                    p.getPackageUnit(), PrintText.en(p.getPackageUnit(), unitsEn.get(p.getPackageUnit())), p.getParcelCode()));
        }
        List<PackingBox> boxes = boxes(groups, pdEn, unitsEn);
        PackingSheetPrint data = new PackingSheetPrint(b.getBillCode(), format(b.getBillDate()), b.getPurchaseTypeName(), b.getSourceOrderCode(),
                b.getFollowerName(), PrintText.en(b.getFollowerName(), request.uses("packing.follower") ? english.user(b.getFollowerId()) : null),
                b.getRemark(),
                mark == null ? null : mark.getFrontMarkDescription(), mark == null ? null : mark.getSideMarkDescription(),
                boxes.stream().map(PackingBox::cartons).filter(Objects::nonNull).reduce(0, Integer::sum),
                sum(boxes.stream().map(PackingBox::netWeight).toList()),
                sum(boxes.stream().map(PackingBox::grossWeight).toList()),
                sum(boxes.stream().map(PackingBox::volume).toList()),
                lines, boxes, request.uses("packing.cartonList") ? cartons(groups, products, pdEn, unitsEn) : List.of());
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), request.id(), b.getBillStatus(), null, null, b), List.of());
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        WmsPackingQueryReq req = query.scoped(new WmsPackingQueryReq());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<WmsPackingPageVo> page = wmsPackingBaseService.getWmsPackingPageList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getPackingId()), o.getBillCode(),
                        CharSequenceUtil.join(" · ", o.getSourceOrderCode(), o.getSaleOrderCode()), format(o.getBillDate())))
                .toList());
        return out;
    }

    /**
     * 箱贴记录：每个包裹组一条（箱号段、箱数、每箱内容与重量），标签按箱数复制成每箱一张
     */
    private static List<PackingCarton> cartons(List<WmsPackingUpdateParcelGroup> groups, List<WmsPackingProductResp> products,
                                               Map<String, PrintEnglish.Product> pdEn, Map<String, String> unitsEn) {
        Map<String, WmsPackingProductResp> byCode = new HashMap<>();
        products.forEach(p -> byCode.putIfAbsent(p.getPdCode(), p));
        List<PackingCarton> out = new ArrayList<>();
        int next = 1;
        for (WmsPackingUpdateParcelGroup g : groups) {
            int copies = g.getParcelGroupCopyNum() == null ? 0 : g.getParcelGroupCopyNum();
            List<WmsProductParcelGroupRelation> rels = CollUtil.emptyIfNull(g.getRelations());
            List<String> codes = new ArrayList<>();
            List<String> names = new ArrayList<>();
            List<String> namesEn = new ArrayList<>();
            List<String> models = new ArrayList<>();
            List<String> modelsEn = new ArrayList<>();
            List<String> contents = new ArrayList<>();
            List<String> contentsEn = new ArrayList<>();
            Set<String> orders = new LinkedHashSet<>();
            BigDecimal perCartonTotal = BigDecimal.ZERO;
            for (WmsProductParcelGroupRelation r : rels) {
                WmsPackingProductResp p = byCode.get(r.getPdCode());
                PrintEnglish.Product en = pdEn.get(r.getPdCode());
                String name = r.getPdCnName();
                String nameEn = PrintText.en(name, en == null ? null : en.name());
                String model = p == null ? null : p.getPdCnModel();
                BigDecimal each = r.getPackingNum();
                codes.add(r.getPdCode());
                names.add(name);
                namesEn.add(nameEn);
                if (CharSequenceUtil.isNotBlank(model)) {
                    models.add(model);
                    modelsEn.add(PrintText.en(model, en == null ? null : en.model()));
                }
                String qty = each == null ? "" : " × " + each.stripTrailingZeros().toPlainString();
                contents.add(CharSequenceUtil.nullToEmpty(name) + qty);
                contentsEn.add(CharSequenceUtil.nullToEmpty(nameEn) + qty);
                if (each != null) {
                    perCartonTotal = perCartonTotal.add(each);
                }
                if (p != null && CharSequenceUtil.isNotBlank(p.getSaleOrderCode())) {
                    orders.add(p.getSaleOrderCode());
                }
            }
            String unit = g.getParcelGroupUnitName();
            out.add(new PackingCarton(g.getParcelGroupCode(), PackingMath.cartonNo(next, copies), copies,
                    unit, PrintText.en(unit, unitsEn.get(unit)),
                    join(codes), join(names), join(namesEn), join(models), join(modelsEn),
                    String.join("\n", contents), String.join("\n", contentsEn),
                    rels.isEmpty() ? null : perCartonTotal,
                    g.getNetWeight(), g.getGrossWeight(),
                    PackingMath.size(g.getLength(), g.getWidth(), g.getHeight()),
                    PackingMath.volume(g.getLength(), g.getWidth(), g.getHeight(), 1),
                    join(new ArrayList<>(orders)),
                    codes.stream().distinct().count() == 1 ? codes.get(0) : null));
            next += copies;
        }
        return out;
    }

    private static String join(List<String> values) {
        String s = values.stream().filter(CharSequenceUtil::isNotBlank).distinct().collect(Collectors.joining("、"));
        return s.isEmpty() ? null : s;
    }

    /** 装箱明细：每个包裹组一段连续箱号，组里每种产品一行；组的箱数、整组净毛重、体积只放在第一行（表头与合计不重复累加） */
    private static List<PackingBox> boxes(List<WmsPackingUpdateParcelGroup> groups, Map<String, PrintEnglish.Product> pdEn, Map<String, String> unitsEn) {
        List<PackingBox> out = new ArrayList<>();
        int next = 1;
        for (WmsPackingUpdateParcelGroup g : CollUtil.emptyIfNull(groups)) {
            int copies = g.getParcelGroupCopyNum() == null ? 0 : g.getParcelGroupCopyNum();
            String cartonNo = PackingMath.cartonNo(next, copies);
            next += copies;
            String size = PackingMath.size(g.getLength(), g.getWidth(), g.getHeight());
            BigDecimal groupNet = multiply(g.getNetWeight(), copies);
            BigDecimal groupGross = multiply(g.getGrossWeight(), copies);
            BigDecimal volume = PackingMath.volume(g.getLength(), g.getWidth(), g.getHeight(), copies);
            boolean first = true;
            for (WmsProductParcelGroupRelation r : CollUtil.emptyIfNull(g.getRelations())) {
                PrintEnglish.Product en = pdEn.get(r.getPdCode());
                out.add(new PackingBox(g.getParcelGroupCode(), cartonNo, first ? copies : null,
                        g.getParcelGroupUnitName(), PrintText.en(g.getParcelGroupUnitName(), unitsEn.get(g.getParcelGroupUnitName())), r.getPdCode(),
                        r.getPdCnName(), PrintText.en(r.getPdCnName(), en == null ? null : en.name()),
                        multiply(r.getPackingNum(), copies), first ? groupNet : null, first ? groupGross : null,
                        size, first ? volume : null));
                first = false;
            }
        }
        return out;
    }

    /** 单箱值 × 箱数 = 整组值 */
    private static BigDecimal multiply(BigDecimal perCarton, int copies) {
        return perCarton == null ? null : perCarton.multiply(BigDecimal.valueOf(copies));
    }

    private static BigDecimal sum(List<BigDecimal> values) {
        return values.stream().filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
