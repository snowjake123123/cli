package com.huake.erp.print.doc.inquiry;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.service.inq.InqPurInquiryProductSpuRecommendService;
import com.huake.erp.business.service.inq.InqSaleInquiryProductSpuService;
import com.huake.erp.business.service.inq.InqSaleInquiryService;
import com.huake.erp.business.vo.req.BizPrintQuotationListReqVo.InquiryProductItem;
import com.huake.erp.business.vo.req.BizPrintQuotationListReqVo.QuotationItem;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryPageReqVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryPageRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryPrintVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductVo;
import com.huake.erp.business.vo.resp.inq.InqSaleQuotationProductOptionRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.PrintQuotationContextHolder;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Resource;

/**
 * 销售询价单的取数器：给客户的报价表。
 * <p>
 * 打印哪些产品、哪些报价由用户打印前在弹窗里勾选（与旧版同一个弹窗），作为打印参数 {"list": [...]} 传过来，
 * 格式与旧版打印入参一致（BizPrintQuotationListReqVo.list）；没有参数时（设计器用真实单据预览）按全部已采纳报价打印，等于弹窗默认全选。
 * 参数来自浏览器，先按这张询价单过滤：主产品必须属于这张单，推荐产品必须挂在这张单的主产品下；没勾报价的产品去掉。
 * 报价明细复用旧版取数（InqSaleInquiryService.getPrintData，经线程上下文传入勾选结果），
 * 同一产品后面几条报价的产品信息补成与第一条相同，模板按行号合并这些列。询价单没有审批，带公章。
 *
 * @author kian
 * @since 2026-11-05
 */
@Slf4j
@Component
public class SalesInquiryPrintLoader implements PrintLoader<SalesInquiryPrint> {

    private static final String DATE = "yyyy-MM-dd";
    private static final String SORT_ASC = "asc";
    private static final String SORT_DESC = "desc";

    @Resource
    private PrintEnglish english;
    @Resource
    private InqSaleInquiryService inquiryService;
    @Resource
    private InqSaleInquiryProductSpuService productService;
    @Resource
    private InqPurInquiryProductSpuRecommendService recommendService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PrintImageService imageService;
    @Resource
    private PrintAttachmentService attachmentService;
    @Resource
    private ObjectMapper mapper;

    /**
     * 过滤并排序后的主产品组（主产品及其推荐产品）
     *
     * @param item 勾选条目
     * @param main 对应的主产品记录（用于按创建时间与主产品 ID 排序）
     */
    private record SelectedGroup(InquiryProductItem item, InqSaleInquiryProductSpu main) {
    }

    /**
     * 勾选过滤结果：用于生成报价行与提取关联附件
     *
     * @param items      排序后的勾选条目
     * @param docObjIds  用于查销售询价附件的对象 ID（含单据 ID 与主产品 ID）
     * @param pdIds      选中的主产品与推荐产品对应的建档产品 ID（非空去重）
     */
    private record SelectionResult(List<InquiryProductItem> items, List<Long> docObjIds, List<Long> pdIds) {
    }

    @Override
    public Class<SalesInquiryPrint> type() {
        return SalesInquiryPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.INQ_SALE_INQUIRY.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        InqSaleInquiry inquiry = findActive(id);
        return inquiry == null ? null : inquiry.getOrgId();
    }

    @Override
    public LoadedDoc<SalesInquiryPrint> load(PrintRequest request) {
        Long id = request.id();
        InqSaleInquiry b = findActive(id);
        if (b == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        SelectionResult sel = selection(id, request.params());
        List<SalesInquiryLine> lines = request.uses("inquiry.lines") ? lines(id, sel.items()) : List.of();
        SalesInquiryPrint data = new SalesInquiryPrint(
                b.getSheetCode(),
                format(b.getSheetTime()),
                format(b.getQuotationValidity()),
                b.getCurrencyName(),
                b.getAbbreviation(),
                PrintText.en(b.getAbbreviation(), request.uses("inquiry.payment") ? english.baseData(b.getSettlementMethodId()) : null),
                delivery(b, false),
                delivery(b, true),
                new SalesInquiryCustomer(b.getCustomerName(), b.getCustomerCode(), b.getCountryName(),
                        PrintText.en(b.getCountryName(), !request.uses("inquiry.customer.country") || b.getCountryId() == null ? null
                                : english.country(b.getCountryId().longValue()))),
                lines);
        return new LoadedDoc<>(data, new PrintOwner(b.getOrgId(), b.getPreparedBy(), id, b.getSheetStatus(), null, null, b), attachments(sel));
    }

    /** 查询未删除的销售询价单（InqSaleInquiry 遮蔽了父类 @TableLogic，需走显式过滤 delete_flag = 0 的查询） */
    private InqSaleInquiry findActive(Long id) {
        InqSaleInquiry inquiry = inquiryService.getBaseMapper().getById(id);
        return inquiry == null || Objects.equals(1, inquiry.getDeleteFlag()) ? null : inquiry;
    }

    /** 可以随销售询价单打印的附件：销售询价附件（单据与主产品行）+ 所选建档产品的关联文件 */
    private List<PrintAttachment> attachments(SelectionResult sel) {
        List<PrintAttachment> out = new ArrayList<>();
        if (CollUtil.isNotEmpty(sel.docObjIds())) {
            out.addAll(attachmentService.of(
                    fileRelatedSearchService.queryFileRespByObj(sel.docObjIds(), FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType()),
                    PrintAttachmentService.Group.DOC));
        }
        if (CollUtil.isNotEmpty(sel.pdIds())) {
            out.addAll(attachmentService.of(
                    fileRelatedSearchService.queryFileRespByObj(sel.pdIds(), FileObjTypeEnum.RELEVANT_FILE.getObjType()),
                    PrintAttachmentService.Group.PRODUCT));
        }
        return out;
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        InqSaleInquiryPageReqVo req = query.scoped(new InqSaleInquiryPageReqVo());
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<InqSaleInquiryPageRespVo> page = inquiryService.page(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getInquiryId()), o.getSheetCode(), o.getCustomerName(), format(o.getSheetTime())))
                .toList());
        return out;
    }

    /** 勾选结果：打印参数里的 list；没有时全选（全部已采纳报价，含推荐产品）；非法格式安全忽略不抛 500 */
    private SelectionResult selection(Long id, JsonNode params) {
        List<InquiryProductItem> list;
        if (params != null && params.has("list") && !params.get("list").isNull()) {
            JsonNode listNode = params.get("list");
            if (!listNode.isArray()) {
                log.warn("销售询价单打印参数 list 格式非法，已忽略：inquiryId={}", id);
                list = List.of();
            } else {
                try {
                    list = mapper.convertValue(listNode, new TypeReference<List<InquiryProductItem>>() { });
                } catch (IllegalArgumentException e) {
                    log.warn("销售询价单打印参数 list 反序列化失败，已忽略：inquiryId={}", id, e);
                    list = List.of();
                }
            }
        } else {
            list = allSelected(id, sortDirection(params));
        }
        return scoped(id, CollUtil.emptyIfNull(list), sortDirection(params));
    }

    /** 解析排序方向参数：仅认 asc / desc */
    private static String sortDirection(JsonNode params) {
        if (params == null || !params.has("createTimeSort") || !params.get("createTimeSort").isTextual()) {
            return null;
        }
        String sort = params.get("createTimeSort").asText().trim().toLowerCase(Locale.ROOT);
        return SORT_ASC.equals(sort) || SORT_DESC.equals(sort) ? sort : null;
    }

    private List<InquiryProductItem> allSelected(Long id, String createTimeSort) {
        List<InqSaleQuotationProductOptionRespVo> options = CollUtil.emptyIfNull(inquiryService.getProductInfo(id, createTimeSort).getData());
        return options.stream().map(this::selectAll).toList();
    }

    private InquiryProductItem selectAll(InqSaleQuotationProductOptionRespVo o) {
        InquiryProductItem item = new InquiryProductItem();
        item.setInquiryProductId(o.getInquiryProductId());
        item.setQuotationList(CollUtil.emptyIfNull(o.getQuotationList()).stream().map(q -> {
            QuotationItem qi = new QuotationItem();
            qi.setId(q.getId());
            return qi;
        }).toList());
        item.setRecommendList(CollUtil.emptyIfNull(o.getRecommendList()).stream().map(this::selectAll).toList());
        return item;
    }

    /** 只保留这张询价单的主产品、挂在这些主产品下的推荐产品（打印参数来自浏览器，不能信任）；按 createTimeSort 排序主产品组 */
    private SelectionResult scoped(Long id, List<InquiryProductItem> list, String sort) {
        List<InqSaleInquiryProductSpu> mainList = productService.list(new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                .eq(InqSaleInquiryProductSpu::getSaleInquiryId, id)
                .select(InqSaleInquiryProductSpu::getInquiryProductId, InqSaleInquiryProductSpu::getPdId, InqSaleInquiryProductSpu::getCreateTime));
        Map<Long, InqSaleInquiryProductSpu> mainById = mainList.stream()
                .filter(p -> p.getInquiryProductId() != null)
                .collect(Collectors.toMap(InqSaleInquiryProductSpu::getInquiryProductId, p -> p, (a, b) -> a));
        Set<Long> recommendIds = list.stream().filter(Objects::nonNull)
                .flatMap(i -> CollUtil.emptyIfNull(i.getRecommendList()).stream())
                .filter(Objects::nonNull)
                .map(InquiryProductItem::getInquiryProductId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, InqPurInquiryProductSpuRecommend> recommendById = new HashMap<>();
        if (!recommendIds.isEmpty()) {
            recommendService.listByIds(recommendIds).stream()
                    .filter(r -> mainById.containsKey(r.getInquiryProductId()))
                    .forEach(r -> recommendById.put(r.getId(), r));
        }
        List<SelectedGroup> groups = new ArrayList<>();
        for (InquiryProductItem item : list) {
            if (item == null) {
                continue;
            }
            Long origMainId = item.getInquiryProductId();
            // 没勾报价的产品不打（旧版取数遇到空的报价列表会打出这个产品的全部报价，与旧版弹窗一样先去掉）
            if (item.getInquiryProductId() != null && (!mainById.containsKey(item.getInquiryProductId()) || CollUtil.isEmpty(item.getQuotationList()))) {
                item.setInquiryProductId(null);
            }
            item.setRecommendList(CollUtil.emptyIfNull(item.getRecommendList()).stream()
                    .filter(r -> r != null && recommendById.containsKey(r.getInquiryProductId()) && CollUtil.isNotEmpty(r.getQuotationList()))
                    .toList());
            if (item.getInquiryProductId() != null || !item.getRecommendList().isEmpty()) {
                Long groupMainId = resolveGroupMainId(item, origMainId, mainById, recommendById);
                groups.add(new SelectedGroup(item, groupMainId == null ? null : mainById.get(groupMainId)));
            }
        }
        if (sort != null) {
            boolean desc = SORT_DESC.equals(sort);
            Comparator<Date> timeCmp = desc ? Comparator.nullsLast(Comparator.reverseOrder()) : Comparator.nullsLast(Comparator.naturalOrder());
            Comparator<Long> idCmp = desc ? Comparator.nullsLast(Comparator.reverseOrder()) : Comparator.nullsLast(Comparator.naturalOrder());
            groups.sort(Comparator.comparing((SelectedGroup g) -> g.main() == null ? null : g.main().getCreateTime(), timeCmp)
                    .thenComparing(g -> g.main() == null ? null : g.main().getInquiryProductId(), idCmp));
        }
        List<InquiryProductItem> out = new ArrayList<>(groups.size());
        Set<Long> docObjIds = new LinkedHashSet<>();
        docObjIds.add(id);
        Set<Long> pdIds = new LinkedHashSet<>();
        for (SelectedGroup g : groups) {
            InquiryProductItem item = g.item();
            out.add(item);
            if (g.main() != null && g.main().getInquiryProductId() != null) {
                docObjIds.add(g.main().getInquiryProductId());
            }
            if (item.getInquiryProductId() != null) {
                InqSaleInquiryProductSpu main = mainById.get(item.getInquiryProductId());
                if (main != null && main.getPdId() != null) {
                    pdIds.add(main.getPdId());
                }
            }
            for (InquiryProductItem rec : CollUtil.emptyIfNull(item.getRecommendList())) {
                InqPurInquiryProductSpuRecommend recommend = recommendById.get(rec.getInquiryProductId());
                if (recommend != null && recommend.getPdId() != null) {
                    pdIds.add(recommend.getPdId());
                }
            }
        }
        return new SelectionResult(out, new ArrayList<>(docObjIds), new ArrayList<>(pdIds));
    }

    /** 找到当前勾选条目所属的主产品 ID（主产品未勾选时从推荐产品反查其父主产品） */
    private static Long resolveGroupMainId(InquiryProductItem item, Long origMainId,
                                           Map<Long, InqSaleInquiryProductSpu> mainById,
                                           Map<Long, InqPurInquiryProductSpuRecommend> recommendById) {
        if (item.getInquiryProductId() != null) {
            return item.getInquiryProductId();
        }
        if (origMainId != null && mainById.containsKey(origMainId)) {
            return origMainId;
        }
        if (!item.getRecommendList().isEmpty()) {
            InqPurInquiryProductSpuRecommend firstRec = recommendById.get(item.getRecommendList().get(0).getInquiryProductId());
            if (firstRec != null) {
                return firstRec.getInquiryProductId();
            }
        }
        return null;
    }

    /** 报价明细：旧版取数按勾选结果顺序组装并编行号 1..N；同一产品后面几行补上产品信息，英文缺省回退中文 */
    private List<SalesInquiryLine> lines(Long id, List<InquiryProductItem> selection) {
        if (selection.isEmpty()) {
            return List.of();
        }
        InqSaleInquiryPrintVo vo;
        PrintQuotationContextHolder.setContext(selection);
        try {
            vo = (InqSaleInquiryPrintVo) inquiryService.getPrintData(id);
        } finally {
            PrintQuotationContextHolder.clearContext();
        }
        List<SalesInquiryLine> out = new ArrayList<>();
        InqSaleInquiryProductVo head = null;
        for (InqSaleInquiryProductVo p : vo == null ? List.<InqSaleInquiryProductVo>of() : CollUtil.emptyIfNull(vo.getProducts())) {
            if (head == null || !Objects.equals(head.getLineNum(), p.getLineNum())) {
                head = p;
            }
            String pdCnName = blankToNull(head.getPdCnName());
            String pdCnModel = blankToNull(head.getPdCnModel());
            String specsCnName = blankToNull(head.getSpecsCnName());
            String meterUnitName = blankToNull(head.getMeterUnitName());
            out.add(new SalesInquiryLine(
                    p.getLineNum(),
                    imageService.url(blankToNull(head.getProductImg())),
                    imageService.url(blankToNull(head.getCustomerImg())),
                    blankToNull(head.getPdCode()),
                    pdCnName,
                    PrintText.en(pdCnName, blankToNull(head.getPdEnName())),
                    pdCnModel,
                    PrintText.en(pdCnModel, blankToNull(head.getPdEnModel())),
                    specsCnName,
                    PrintText.en(specsCnName, blankToNull(head.getSpecsEnName())),
                    meterUnitName,
                    PrintText.en(meterUnitName, blankToNull(head.getMeterUnitEnName())),
                    blankToNull(head.getSaleRemark()),
                    decimal(p.getPdNumber()),
                    decimal(p.getUnitPrice()),
                    format(p.getQuotationValidity()),
                    blankToNull(p.getPackageModes()),
                    blankToNull(p.getPackageSize()),
                    blankToNull(p.getProductInteriorQuantity()),
                    blankToNull(p.getPackageGrossWeight())));
        }
        return out;
    }

    /** 交货日期：0 指定日期，1 预付款到账后 N 天，2 全款到账后 N 天（英文与旧版打印一致） */
    private String delivery(InqSaleInquiry b, boolean en) {
        if (b.getDeliveryDateType() == null) {
            return null;
        }
        Integer days = b.getDeliveryDay();
        return switch (b.getDeliveryDateType()) {
            case 0 -> format(b.getDeliveryDate());
            case 1 -> en ? (days == null ? "After receiving the advance payment" : "In " + days + " days after receiving the advance payment")
                    : (days == null ? "预付款到账后" : "预付款到账后" + days + "个自然日内");
            case 2 -> en ? (days == null ? "After full payment is received" : "Within " + days + " calendar days after full payment is received")
                    : (days == null ? "全款到账后" : "全款到账后" + days + "个自然日内");
            default -> null;
        };
    }

    private static BigDecimal decimal(String s) {
        if (CharSequenceUtil.isBlank(s)) {
            return null;
        }
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String blankToNull(String s) {
        return CharSequenceUtil.isBlank(s) ? null : s;
    }

    private static String format(Date date) {
        return date == null ? null : DateUtil.format(date, DATE);
    }
}
