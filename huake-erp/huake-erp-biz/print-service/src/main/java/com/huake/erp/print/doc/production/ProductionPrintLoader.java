package com.huake.erp.print.doc.production;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizProductionMaterialService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizProductionOrderProductService;
import com.huake.erp.business.vo.req.BizProductionOrderPageReqVo;
import com.huake.erp.business.vo.resp.BizProductionMaterialRespVo;
import com.huake.erp.business.vo.resp.BizProductionOrderBasePageVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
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
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.service.inv.WmsInvCommonService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 生产订单（生产任务单）取数（2026-11-07）。旧版只有后端打印数据、页面按钮没接，新版按内部单据重新设计：
 * 基础信息、产品（BOM、生产 / 销售 / 补充数量、生产周期）、物料（用量、建议 / 领料数量、可用库存）、费用。
 * 各部分模板用到才查；可用库存要查库存，只在模板用到时查。印章与采购订单一致：没开审批，或审批通过才给章。
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class ProductionPrintLoader implements PrintLoader<ProductionPrint> {

    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private WmsInvCommonService wmsInvCommonService;
    @Resource
    private PrintEnglish english;
    @Resource
    private BizProductionOrderBaseService bizProductionOrderBaseService;
    @Resource
    private BizProductionOrderProductService bizProductionOrderProductService;
    @Resource
    private BizProductionMaterialService bizProductionMaterialService;
    @Resource
    private BizCostService costService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PrintImageService imageService;
    @Resource
    private PrintAttachmentService attachmentService;

    @Override
    public Class<ProductionPrint> type() {
        return ProductionPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(bizProductionOrderBaseService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return Map.of("base", bizProductionOrderBaseService.getById(id));
    }

    @Override
    public LoadedDoc<ProductionPrint> load(PrintRequest request) {
        Long id = request.id();
        BizProductionOrderBase b = bizProductionOrderBaseService.getById(id);
        if (b == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        boolean needLines = request.uses("production.lines") || request.uses("production.productQty");
        List<ProductionLine> lines = needLines ? lines(id, request.uses("production.lines.image")) : List.of();
        List<ProductionMaterial> materials = request.uses("production.materials")
                ? materials(id, request.uses("production.materials.stock"), request.uses("production.materials.image")) : List.of();
        List<ProductionCharge> charges = request.uses("production.charges") ? charges(costService.getCostListByBillId(id)) : List.of();
        // 协作人姓名直接按用户 ID 查询，避免带审批表 JOIN 的潜在空指针与多行异常
        String cooperation = request.uses("production.cooperation") && b.getCooperationBy() != null && b.getCooperationBy() != 0L
                ? sysUserQueryService.getUserName(b.getCooperationBy()) : null;
        ProductionPrint data = new ProductionPrint(
                b.getOrderCode(),
                format(b.getOrderTime()),
                b.getDeptName(),
                PrintText.en(b.getDeptName(), request.uses("production.dept") ? english.dept(b.getDeptId()) : null),
                format(b.getEstimatedDeliveryDate()),
                BizSourceBillTypeEnum.getDescByValue(b.getSaleType()),
                b.getSaleCode(),
                b.getSaleCreateName(),
                PrintText.en(b.getSaleCreateName(), request.uses("production.salesman") ? english.user(b.getSaleCreateBy()) : null),
                b.getCustomerCode(),
                cooperation,
                PrintText.en(cooperation, cooperation == null ? null : english.user(b.getCooperationBy())),
                b.getRemark(),
                needLines ? lines.stream().map(ProductionLine::qty).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add) : null,
                b.getTotalCostAmount(),
                lines,
                materials,
                charges);
        List<PrintAttachment> attachments = attachmentService.of(
                fileRelatedSearchService.getFullFileByObjId(id), PrintAttachmentService.Group.DOC);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), id, b.getOrderStatus(), b.getFlowStatus(), null, b), attachments);
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        BizProductionOrderPageReqVo req = query.scoped(new BizProductionOrderPageReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<BizProductionOrderBasePageVo> page = bizProductionOrderBaseService.getBizProductionOrderList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getId()), o.getOrderCode(),
                        String.join(" · ", CollUtil.removeBlank(new ArrayList<>(Arrays.asList(o.getDeptName(), o.getSaleCode())))),
                        format(o.getOrderTime())))
                .toList());
        return out;
    }

    /** 产品行：产品快照与主图随产品一起查出 */
    private List<ProductionLine> lines(Long id, boolean withImage) {
        List<ProductionLine> out = new ArrayList<>();
        int no = 1;
        for (BizProductionOrderProduct p : CollUtil.emptyIfNull(bizProductionOrderProductService.getBizProductionOrderProductByOrderId(id))) {
            out.add(new ProductionLine(no++,
                    withImage ? imageService.url(p.getPdMainPath()) : null,
                    p.getPdCode(),
                    p.getPdCnName(), PrintText.en(p.getPdCnName(), p.getPdEnName()),
                    p.getPdCnModel(), PrintText.en(p.getPdCnModel(), p.getPdEnModel()),
                    p.getSpecsCnName(), PrintText.en(p.getSpecsCnName(), p.getSpecsEnName()),
                    p.getMeterUnitName(), PrintText.en(p.getMeterUnitName(), p.getMeterUnitEnName()),
                    p.getBomCode(),
                    p.getBomVersion(),
                    p.getProductionNum(),
                    p.getSaleNum(),
                    p.getReplenishmentQuantity(),
                    p.getProductionCycle(),
                    p.getSupplierName(),
                    p.getManufacturerNo(),
                    p.getRemark()));
        }
        return out;
    }

    /** 物料行：可用库存要查库存，模板用到才查 */
    private List<ProductionMaterial> materials(Long id, boolean withStock, boolean withImage) {
        List<BizProductionMaterialRespVo> rows = CollUtil.emptyIfNull(bizProductionMaterialService.getBizProductionMaterialByOrderId(id));
        if (withStock) {
            // 多规格上线前的历史物料没有 SKU，查库存时跳过，否则整张单据打印不出来
            wmsInvCommonService.setAvailableStock(rows.stream().filter(m -> m.getSkuPdId() != null).toList(),
                    BizProductionMaterialRespVo::getSkuPdId, BizProductionMaterialRespVo::setAvailableStock);
        }
        List<ProductionMaterial> out = new ArrayList<>();
        int no = 1;
        for (BizProductionMaterialRespVo m : CollUtil.emptyIfNull(rows)) {
            out.add(new ProductionMaterial(no++,
                    withImage ? imageService.url(m.getPdMainPath()) : null,
                    m.getPdCode(),
                    m.getPdCnName(),
                    PrintText.en(m.getPdCnName(), m.getPdEnName()),
                    m.getPdCnModel(),
                    PrintText.en(m.getPdCnModel(), m.getPdEnModel()),
                    m.getSpecsCnName(),
                    PrintText.en(m.getSpecsCnName(), m.getSpecsEnName()),
                    m.getMeterUnitName(),
                    PrintText.en(m.getMeterUnitName(), m.getMeterUnitEnName()),
                    m.getBomCode(),
                    m.getUsage(),
                    m.getSuggestedMaterialQuantity(),
                    m.getMaterialQuantity(),
                    m.getReceiveMaterialQuantity(),
                    m.getRefundMaterialQuantity(),
                    m.getAvailableStock(),
                    m.getSkuPdRemark()));
        }
        return out;
    }

    private static List<ProductionCharge> charges(List<BizCost> costs) {
        return CollUtil.emptyIfNull(costs).stream()
                .map(c -> new ProductionCharge(c.getCostName(), PrintText.en(c.getCostName(), c.getCostEnName()), c.getCostAmount(), c.getRemarks()))
                .toList();
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
