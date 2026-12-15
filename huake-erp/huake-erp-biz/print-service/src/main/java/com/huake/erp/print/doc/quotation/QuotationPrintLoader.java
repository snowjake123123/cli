package com.huake.erp.print.doc.quotation;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleQuotationExpense;
import com.huake.erp.business.entity.BizSaleQuotationFinance;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.enums.SaleQuotationTypeEnum;
import com.huake.erp.business.service.BizSaleQuotationSheetService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.util.PackageCalcUtil;
import com.huake.erp.business.vo.req.BizSaleQuotationSheetReqVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationProductDetailRespVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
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
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Resource;

/**
 * 销售报价单的取数器：复用旧版打印的取数（BizSaleQuotationSheetService#getPrintData：详情 + 港口、币别、国家、运输方式、
 * 费用的英文名，客户地址，报价人英文名，包装件数和毛重体积），在这里重新组装成新版打印数据。
 * <p>
 * 印章：开启了审批的报价单审批通过后才给；没开审批的直接给。
 *
 * @author kian
 * @since 2026-11-04
 */
@Component
public class QuotationPrintLoader implements PrintLoader<QuotationPrint> {

    private static final String DATE = "yyyy-MM-dd";

    @Resource
    private PrintEnglish english;
    @Resource
    private BizSaleQuotationSheetService quotationService;
    @Resource
    private BizProductPackSnapshotService packSnapshotService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PrintImageService imageService;
    @Resource
    private PrintAttachmentService attachmentService;

    @Override
    public Class<QuotationPrint> type() {
        return QuotationPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.SALES_QUOTATION_SHEET.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(quotationService.getById(id)).map(e -> e.getOrgId()).orElse(null);
    }

    @Override
    public Object detail(Long id) {
        return quotationService.getPrintData(id);
    }

    @Override
    public LoadedDoc<QuotationPrint> load(PrintRequest request) {
        Long id = request.id();
        BizSaleQuotationSheetRespVo vo = (BizSaleQuotationSheetRespVo) quotationService.getPrintData(id);
        if (vo == null || vo.getQuotationSheetBase() == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        BizSaleQuotationSheetBase b = vo.getQuotationSheetBase();
        BizSaleQuotationFinance finance = vo.getFinance();
        boolean export = Objects.equals(SaleQuotationTypeEnum.EXPORT.getVal(), b.getQuotationType());
        Boolean tax = finance == null ? null : finance.getTax();
        QuotationPrint data = new QuotationPrint(
                b.getSheetCode(),
                format(b.getSheetTime()),
                export ? SaleQuotationTypeEnum.EXPORT.getDesc() : SaleQuotationTypeEnum.DOMESTIC.getDesc(),
                export ? "Export" : "Domestic",
                b.getCustomerOrderNumber(),
                format(b.getQuotationValidity()),
                b.getCurrencyName(),
                b.getClearingFormName(),
                PrintText.en(b.getClearingFormName(), b.getClearingFormEnName()),
                request.uses("quote.paymentAbbr") ? english.baseDataAbbr(b.getClearingFormId()) : null,
                b.getTradTermName(),
                b.getShippingTypeName(),
                PrintText.en(b.getShippingTypeName(), b.getShippingTypeEnName()),
                delivery(b, false),
                delivery(b, true),
                b.getSourceCountry(),
                PrintText.en(b.getSourceCountry(), b.getSourceCountryEn()),
                b.getSourceArea(),
                b.getShippingPortName(),
                PrintText.en(b.getShippingPortName(), b.getShippingPortEnName()),
                b.getDestinationCountry(),
                PrintText.en(b.getDestinationCountry(), b.getDestinationCountryEn()),
                b.getUnloadingPortName(),
                PrintText.en(b.getUnloadingPortName(), b.getUnloadingPortEnName()),
                b.getSourceOrderCode(),
                b.getPreparedName(),
                PrintText.en(b.getPreparedName(), b.getCreateEnName()),
                b.getQuotationDeptName(),
                PrintText.en(b.getQuotationDeptName(), request.uses("quote.quoteDept") ? english.dept(b.getQuotationDeptId()) : null),
                b.getQuotationUnit(),
                PrintText.en(b.getQuotationUnit(), request.uses("quote.quoteUnit") ? english.org(b.getOrgId()) : null),
                tax == null ? null : (tax ? "是" : "否"),
                tax == null ? null : (tax ? "Yes" : "No"),
                b.getTotalProductAmount(),
                b.getTotalExpensesAmount(),
                b.getTotalOrderAmount(),
                b.getRemark(),
                new QuotationCustomer(b.getCustomerName(), b.getCustomerCode(), b.getCountryName(),
                        PrintText.en(b.getCountryName(), request.uses("quote.customer.country") ? english.customerCountry(b.getCustomerId()) : null), b.getContactName(),
                        b.getContactNum(), b.getBusinessAddress(), b.getPostCode()),
                request.uses("quote.lines") ? lines(vo.getQuotationProducts(), request.uses("quote.lines.image")) : List.of(),
                charges(vo.getQuotationExpenses()));
        PrintOwner owner = new PrintOwner(b.getOrgId(), b.getPreparedBy(), id, b.getSheetStatus(), b.getFlowState(), bank(finance), b);
        return new LoadedDoc<>(data, owner, attachments(vo));
    }

    /** 可以随报价单打印的附件：报价单附件 + 报价单产品的关联文件 */
    private List<PrintAttachment> attachments(BizSaleQuotationSheetRespVo vo) {
        List<PrintAttachment> out = new ArrayList<>(attachmentService.of(
                vo.getQuotationAttachments(), PrintAttachmentService.Group.DOC));
        List<Long> pdIds = CollUtil.emptyIfNull(vo.getQuotationProducts()).stream()
                .map(BizSaleQuotationProductDetailRespVo::getPdId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (!pdIds.isEmpty()) {
            out.addAll(attachmentService.of(
                    fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType()),
                    PrintAttachmentService.Group.PRODUCT));
        }
        return out;
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        BizSaleQuotationSheetReqVo req = query.scoped(new BizSaleQuotationSheetReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<BizSaleQuotationSheetPageVo> page = quotationService.findList(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getQuotationId()), o.getSheetCode(), o.getCustomerName(), format(o.getSheetTime())))
                .toList());
        return out;
    }

    /**
     * 产品行：赠品数量另起一行（单价、金额为 0），与出口订单一致。
     * getPrintData 会用主行数量原地覆写包装件数、毛重和体积，这里重新读包装快照中的单件毛重/体积，
     * 按主行与赠品行各自数量独立计算，避免赠品行复用主行汇总值导致翻倍。
     */
    private List<QuotationLine> lines(List<BizSaleQuotationProductDetailRespVo> products, boolean withImage) {
        if (CollUtil.isEmpty(products)) {
            return List.of();
        }
        List<Long> snapshotIds = products.stream()
                .map(BizSaleQuotationProductDetailRespVo::getPackageSnapshotId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, BizProductPackSnapshot> packages = new HashMap<>();
        if (!snapshotIds.isEmpty()) {
            packSnapshotService.listByIds(snapshotIds).forEach(ps -> packages.put(ps.getPdPackageSnapshotId(), ps));
        }
        // 包装单位和包装信息里的重量、体积、长度单位一起查英文名
        Map<String, String> unitsEn = english.units(Stream.concat(products.stream().map(BizSaleQuotationProductDetailRespVo::getPackageUnit),
                PackInfo.unitNames(packages.values())).toList());
        List<QuotationLine> lines = new ArrayList<>();
        int no = 1;
        for (BizSaleQuotationProductDetailRespVo p : products) {
            BizProductPackSnapshot ps = p.getPackageSnapshotId() == null ? null : packages.get(p.getPackageSnapshotId());
            lines.add(line(no++, p, ps, p.getPdNum(), p.getUnitPrice(), p.getOrderPrice(), withImage, unitsEn));
            if (p.getGiveawayCount() != null && p.getGiveawayCount().compareTo(BigDecimal.ZERO) > 0) {
                lines.add(line(no++, p, ps, p.getGiveawayCount(), BigDecimal.ZERO, BigDecimal.ZERO, withImage, unitsEn));
            }
        }
        return lines;
    }

    private QuotationLine line(int no, BizSaleQuotationProductDetailRespVo p, BizProductPackSnapshot ps, BigDecimal qty, BigDecimal price, BigDecimal amount,
                               boolean withImage, Map<String, String> unitsEn) {
        BigDecimal unitGrossWeight = ps == null ? null : ps.getPackageGrossWeight();
        BigDecimal unitVolume = ps == null ? null : ps.getVolume();
        if (unitVolume == null && p.getLength() != null && p.getWidth() != null && p.getHeight() != null) {
            unitVolume = p.getLength().multiply(p.getWidth()).multiply(p.getHeight());
        }
        return new QuotationLine(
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
                PrintText.en(p.getPackageUnit(), unitsEn.get(p.getPackageUnit())),
                PackageCalcUtil.calcPackageNum(qty, p.getPackageCount()),
                PackageCalcUtil.calcPackageGrossWeight(qty, p.getPackageCount(), unitGrossWeight),
                PackageCalcUtil.calcTotalVolume(qty, p.getPackageCount(), unitVolume),
                p.getLength(),
                p.getWidth(),
                p.getHeight(),
                PackInfo.of(ps, unitsEn),
                p.getRemark());
    }

    private List<QuotationCharge> charges(List<BizSaleQuotationExpense> expenses) {
        return CollUtil.emptyIfNull(expenses).stream()
                .map(e -> new QuotationCharge(e.getExpenseName(), PrintText.en(e.getExpenseName(), e.getExpenseEnName()), e.getAmount(), e.getRemark()))
                .toList();
    }

    /** 交货日期：0 指定日期，1 预付款到账后 N 天，2 全款到账后 N 天（与出口订单同一写法） */
    private String delivery(BizSaleQuotationSheetBase b, boolean en) {
        if (b.getDeliveryDateType() == null) {
            return null;
        }
        Integer days = b.getDeliveryDay();
        return switch (b.getDeliveryDateType()) {
            case 0 -> format(b.getDeliveryDate());
            case 1 -> days == null ? (en ? "after receipt of the deposit" : "预付款到账后")
                    : (en ? "within " + days + " days after receipt of the deposit" : "预付款到账后" + days + "个自然日内");
            default -> days == null ? (en ? "after receipt of the full payment" : "全款到账后")
                    : (en ? "within " + days + " days after receipt of the full payment" : "全款到账后" + days + "个自然日内");
        };
    }

    /** 收款银行：报价单财务信息里选的收款账户（开户行优先取支行，为空回退银行名称） */
    private static BankInfo bank(BizSaleQuotationFinance f) {
        return f == null ? null : new BankInfo(f.getAccountName(),
                CharSequenceUtil.blankToDefault(f.getBankOfDeposit(), f.getBankName()),
                f.getBankAccount(), f.getSwiftAccount(), f.getBankAddress());
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
