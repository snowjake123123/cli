package com.huake.erp.wms.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.bp.service.BpCategoryService;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.wms.dao.WmsCarrierStatisticsMapper;
import com.huake.erp.wms.enums.InvoiceShippingTypeEnum;
import com.huake.erp.wms.vo.req.WmsCarrierStatisticsReqVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsFunnelRespVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsSummaryRespVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsTotalsRespVo;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * 承运商统计只读查询，统一组织本位币、费用明细及双付款路径口径。
 *
 * @author lwk
 * @since 2026-11-03
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WmsCarrierStatisticsService {

    @Resource
    private WmsCarrierStatisticsMapper statisticsMapper;
    @Resource
    private BaseCurrencyFreezeService freezeService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private BpCategoryService categoryService;

    /**
     * 分页查询承运商汇总。
     *
     * @param request 列表筛选条件
     * @return 承运商汇总分页
     */
    public Page<WmsCarrierStatisticsSummaryRespVo> summaryPage(WmsCarrierStatisticsReqVo request) {
        // 1. 绑定可信身份及币别，不使用客户端组织与权限集合。
        WmsCarrierStatisticsReqVo req = prepare(request, null);
        log.info("查询承运商统计汇总，orgId={}, page={}", req.getOrgId(), req.getPageNum());
        // 2. 金额和次数均在数据库按结算单聚合后分页。
        Page<WmsCarrierStatisticsSummaryRespVo> result = statisticsMapper.summaryPage(page(req), req);
        result.getRecords().forEach(row -> {
            formatTotals(row, req.getBaseCurrency());
            // 名称保留原值供无 ID 详情精确定位，空值文案由页面展示。
            row.setCarrierKey(row.getCarrierId() > 0
                    ? "ID:" + row.getCarrierId() : "NAME:" + row.getCarrierName());
        });
        verifyCurrency(req);
        log.debug("承运商统计汇总完成，total={}", result.getTotal());
        return result;
    }

    /**
     * 查询汇总页全量合计。
     *
     * @param request 列表筛选条件
     * @return 全量合计及本位币代码
     */
    public WmsCarrierStatisticsTotalsRespVo summaryTotals(WmsCarrierStatisticsReqVo request) {
        return queryTotals(prepare(request, null));
    }

    /**
     * 查询继承列表条件的承运商结算明细。
     *
     * @param request 包含承运商 ID、无 ID 分组名称的列表及详情追加条件
     * @return 一张结算单一行的数据库分页
     */
    public Page<WmsCarrierStatisticsDetailRespVo> detailPage(WmsCarrierStatisticsReqVo request) {
        // 1. 校验承运商 ID 及无 ID 分组名称，保留日期及其他父级筛选。
        WmsCarrierStatisticsReqVo req = prepareDetail(request);
        log.info("查询承运商统计明细，orgId={}, carrierId={}", req.getOrgId(), req.getCarrierId());
        // 2. 仅对分页结果做格式化，不在内存分页或重新换算。
        Page<WmsCarrierStatisticsDetailRespVo> result = statisticsMapper.detailPage(page(req), req);
        result.getRecords().forEach(row -> {
            row.setBaseCurrency(req.getBaseCurrency());
            row.setSourceBillTypeName(sourceTypeName(row.getSourceBillType()));
            row.setAmount(amount(row.getAmount()));
            row.setBaseAmount(amount(row.getBaseAmount()));
            row.setSettlementAmount(amount(row.getSettlementAmount()));
            row.setBaseSettlementAmount(amount(row.getBaseSettlementAmount()));
            row.setTransportWeight(weight(row.getTransportWeight()));
        });
        verifyCurrency(req);
        log.debug("承运商统计明细完成，total={}", result.getTotal());
        return result;
    }

    /**
     * 查询承运商抽屉全部命中记录的合计。
     *
     * @param request 包含承运商 ID、无 ID 分组名称的列表及详情追加条件
     * @return 全量明细合计
     */
    public WmsCarrierStatisticsTotalsRespVo detailTotals(WmsCarrierStatisticsReqVo request) {
        return queryTotals(prepareDetail(request));
    }

    /**
     * 分页查询指定承运商的详情漏斗，承运商 ID 与漏斗类型均必填。
     *
     * @param request 包含承运商 ID、无 ID 分组名称、漏斗类型及父子普通筛选的查询条件
     * @return 当前承运商范围的漏斗候选分页
     */
    public Page<WmsCarrierStatisticsFunnelRespVo> detailFunnelPage(WmsCarrierStatisticsReqVo request) {
        WmsCarrierStatisticsReqVo req = prepareDetail(request);
        return queryFunnel(req, request.getFunnelField());
    }

    /**
     * 执行详情漏斗查询，固定承运商分组后仅清空列筛选。
     */
    private Page<WmsCarrierStatisticsFunnelRespVo> queryFunnel(WmsCarrierStatisticsReqVo req, String field) {
        // 1. 校验 body 中的漏斗类型，清空全部列筛选并保留普通查询范围。
        prepareFunnel(req, field);
        log.debug("查询承运商统计漏斗，orgId={}, carrierId={}, field={}", req.getOrgId(), req.getCarrierId(), field);
        // 2. 使用与列表相同的权限查询，候选去重、分页及置顶由数据库完成。
        Page<WmsCarrierStatisticsFunnelRespVo> result = statisticsMapper.funnelPage(page(req), req);
        Map<String, String> labels = enumLabels(field);
        result.getRecords().forEach(row -> {
            if ("-99".equals(row.getValue())) {
                row.setLabel(emptyLabel());
            } else if (labels.containsKey(row.getValue())) {
                row.setLabel(labels.get(row.getValue()));
            }
        });
        verifyCurrency(req);
        log.debug("承运商统计漏斗完成，field={}, total={}", field, result.getTotal());
        return result;
    }

    private WmsCarrierStatisticsTotalsRespVo queryTotals(WmsCarrierStatisticsReqVo req) {
        log.info("查询承运商统计全量合计，orgId={}, carrierId={}", req.getOrgId(), req.getCarrierId());
        WmsCarrierStatisticsTotalsRespVo result = statisticsMapper.totals(req);
        formatTotals(result, req.getBaseCurrency());
        verifyCurrency(req);
        return result;
    }

    /**
     * 详情入口必须指定合法承运商，防止漏传后退化为跨承运商查询。
     */
    private WmsCarrierStatisticsReqVo prepareDetail(WmsCarrierStatisticsReqVo request) {
        if (request == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Long carrierId = requireCarrier(request.getCarrierId());
        if (carrierId == -99L && request.getCarrierName() == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return prepare(request, carrierId);
    }

    /**
     * 清除外部上下文，记录本位币版本，补齐本次请求的可信范围。
     */
    private WmsCarrierStatisticsReqVo prepare(WmsCarrierStatisticsReqVo request, Long carrierId) {
        if (request == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        WmsCarrierStatisticsReqVo req = new WmsCarrierStatisticsReqVo();
        BeanUtils.copyProperties(request, req);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null || !JHLongUtil.isNotNullOrZero(simpleUser.getOrgId())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        req.setOrgId(simpleUser.getOrgId());
        req.setUserId(simpleUser.getUserId());
        req.setUserIdsPermission(null);
        req.setDeptIdsPermission(null);
        req.setPostIdsPermission(null);
        req.setParams(new LinkedHashMap<>());
        req.setCarrierId(carrierId);
        req.setCarrierName(Objects.equals(carrierId, -99L) ? CharSequenceUtil.trim(request.getCarrierName()) : null);
        req.setEnglish("en".equals(locale().getLanguage()));
        req.setFunnelField(null);
        req.setFunnelMatchValues(null);
        req.setFunnelMatchNull(false);
        req.setCurrencySessionVersion(currencyVersion());
        freezeService.checkNotFrozen(req.getOrgId());
        req.setBaseCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        normalizeDates(req);
        prepareCategoryScope(req);
        validateConditions(req);
        normalizeSorts(req);
        return req;
    }

    /**
     * 统计接口统一校验并展开当前及下级分类，保留请求原对象及其集合。
     */
    private void prepareCategoryScope(WmsCarrierStatisticsReqVo req) {
        List<Long> categoryIds = req.getCategoryIds();
        if (categoryIds == null || categoryIds.isEmpty()) {
            req.setCategoryIds(null);
            return;
        }
        if (categoryIds.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id) || id < 0)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        req.setCategoryIds(categoryService.getChildrenIds(
                categoryIds.stream().distinct().toList(), BusinessPartnerEnum.CARRIER.getValue()));
    }

    private void normalizeDates(WmsCarrierStatisticsReqVo req) {
        // 未传入的日期保持为空，仅规范化显式传入的日期边界。
        req.setStartTime(req.getStartTime() == null ? null : DateUtil.beginOfDay(req.getStartTime()));
        req.setEndTime(req.getEndTime() == null ? null : DateUtil.endOfDay(req.getEndTime()));
        if (req.getCarrierId() == null) {
            req.setDetailStartTime(null);
            req.setDetailEndTime(null);
            req.setDetailKeyword(null);
        } else {
            req.setDetailKeyword(CharSequenceUtil.trim(req.getDetailKeyword()));
            req.setDetailStartTime(req.getDetailStartTime() == null ? null : DateUtil.beginOfDay(req.getDetailStartTime()));
            req.setDetailEndTime(req.getDetailEndTime() == null ? null : DateUtil.endOfDay(req.getDetailEndTime()));
        }
        if (reversed(req.getStartTime(), req.getEndTime())
                || reversed(req.getDetailStartTime(), req.getDetailEndTime())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    private boolean reversed(Date start, Date end) {
        return start != null && end != null && start.after(end);
    }

    private void validateConditions(WmsCarrierStatisticsReqVo req) {
        if (req.getPageNum() == null || req.getPageNum() < 1
                || req.getPageSize() == null || req.getPageSize() < 1 || req.getPageSize() > 500) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        validateIds(req.getCarrierIds());
        if (req.getCarrierIds() != null && req.getCarrierIds().stream().anyMatch(id -> id < 0)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (req.getCarrierNames() != null) {
            if (req.getCarrierNames().stream().anyMatch(Objects::isNull)) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            req.setCarrierNames(req.getCarrierNames().stream().map(CharSequenceUtil::trim).distinct().toList());
        }
        validateIds(req.getTransportIds());
        validateIds(req.getSettlementMethodIds());
        validateValues(req.getSourceBillTypes(), List.of(9, 11, 25, 114, 116, 117));
        validateValues(req.getShippingTypes(), List.of(NullDefaultConstants.NULL_INTEGER,
                InvoiceShippingTypeEnum.FACTORY_DIRECT.getValue(), InvoiceShippingTypeEnum.NOT_FACTORY_DIRECT.getValue()));
        validateValues(req.getPaymentStatuses(), List.of(FmsPaymentStatusEnum.PAID.getVal(), FmsPaymentStatusEnum.UNPAID.getVal()));
        if (req.getCurrencies() != null && req.getCurrencies().stream()
                .anyMatch(value -> value == null || !value.matches("(?:[A-Z]{3}|-99)"))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    private void validateIds(List<Long> values) {
        if (values != null && values.stream().anyMatch(value ->
                !JHLongUtil.isNotNullOrZero(value) || (value < 0 && value != -99L))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    private void validateValues(List<Integer> values, List<Integer> supported) {
        if (values != null && values.stream().anyMatch(value -> value == null || !supported.contains(value))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    private Long requireCarrier(Long carrierId) {
        validateIds(carrierId == null ? List.of(0L) : List.of(carrierId));
        return carrierId;
    }

    /**
     * 规范化 PageVO 的全部排序项，保留顺序，不修改原请求中的排序对象。
     */
    private void normalizeSorts(WmsCarrierStatisticsReqVo req) {
        if (req.getSorts() == null || req.getSorts().isEmpty()) {
            req.setSorts(null);
            return;
        }
        List<SortVO> normalized = new ArrayList<>();
        for (SortVO sort : req.getSorts()) {
            if (sort == null || CharSequenceUtil.isBlank(sort.getSortKey())
                    || !sort.getSortKey().matches("[a-zA-Z][a-zA-Z0-9_]*")) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            String direction = CharSequenceUtil.blankToDefault(sort.getSortValue(), "DESC").toUpperCase(Locale.ROOT);
            if (!List.of("ASC", "DESC").contains(direction)) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            SortVO item = new SortVO();
            item.setSortKey(sort.getSortKey());
            item.setSortValue(direction);
            normalized.add(item);
        }
        req.setSorts(normalized);
    }

    private void prepareFunnel(WmsCarrierStatisticsReqVo req, String field) {
        if (field == null || !List.of("transport", "settlement", "source").contains(field)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        req.setFunnelField(field);
        req.setCarrierIds(null);
        req.setCarrierNames(null);
        req.setTransportIds(null);
        req.setSettlementMethodIds(null);
        req.setSourceBillTypes(null);
        req.setShippingTypes(null);
        req.setCurrencies(null);
        req.setPaymentStatuses(null);
        req.setFunnelKeyword(CharSequenceUtil.trim(req.getFunnelKeyword()));
        String keyword = CharSequenceUtil.blankToDefault(req.getFunnelKeyword(), "").toLowerCase(locale());
        req.setFunnelMatchNull(emptyLabel().toLowerCase(locale()).contains(keyword));
        List<String> matching = new ArrayList<>();
        enumLabels(field).forEach((value, label) -> {
            if (label.toLowerCase(locale()).contains(keyword) || value.contains(keyword)) {
                matching.add(value);
            }
        });
        req.setFunnelMatchValues(matching);
    }

    private Map<String, String> enumLabels(String field) {
        Map<String, String> labels = new LinkedHashMap<>();
        if ("source".equals(field)) {
            List.of(9, 11, 25, 114, 116, 117)
                    .forEach(code -> labels.put(code.toString(), sourceTypeName(code)));
        }
        return labels;
    }

    private String sourceTypeName(Integer type) {
        BizSourceBillTypeEnum value = BizSourceBillTypeEnum.getByValue(type);
        return value == null ? null : text(value.getI18nKey());
    }

    private String emptyLabel() {
        return text(NullDefaultConstants.NULL);
    }

    private String text(String key) {
        return i18nConverter.convertConstant(key, locale());
    }

    private Locale locale() {
        Locale locale = UserLocaleContextHolder.getLocale();
        return locale == null ? Locale.SIMPLIFIED_CHINESE : locale;
    }

    private <T> Page<T> page(WmsCarrierStatisticsReqVo req) {
        Page<T> page = new Page<>(req.getPageNum(), req.getPageSize());
        // 派生表含费用和重量聚合，禁止分页插件移除 LEFT JOIN 后改变计数语义。
        page.setOptimizeCountSql(false);
        return page;
    }

    private void formatTotals(WmsCarrierStatisticsTotalsRespVo row, String baseCurrency) {
        row.setBaseCurrency(baseCurrency);
        row.setBaseAmount(amount(row.getBaseAmount()));
        row.setBaseSettlementAmount(amount(row.getBaseSettlementAmount()));
        row.setPaidAmount(amount(row.getPaidAmount()));
        // 展示层也遵循未付=结算-已付，避免分别舍入后合计不相等。
        row.setUnpaidAmount(row.getBaseSettlementAmount() == null || row.getPaidAmount() == null
                ? null : row.getBaseSettlementAmount().subtract(row.getPaidAmount()));
        row.setAveragePrice(amount(row.getAveragePrice()));
        row.setTransportWeight(weight(row.getTransportWeight()));
    }

    private BigDecimal amount(BigDecimal value) {
        return DecimalFormatUtil.settingAmountFormat(value);
    }

    private BigDecimal weight(BigDecimal value) {
        return value == null ? null : value.setScale(6, RoundingMode.HALF_UP);
    }

    private String currencyVersion() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return RedisUtil.strGet(SecCacheKey.ORG_BASE_CURRENCY_SESSION_VERSION
                + simpleUser.getTenantId() + ":" + simpleUser.getOrgId());
    }

    /**
     * 前后检查冻结和会话版本，阻止查询期间切换币别造成标题与金额混用。
     */
    private void verifyCurrency(WmsCarrierStatisticsReqVo req) {
        freezeService.checkNotFrozen(req.getOrgId());
        if (!Objects.equals(req.getCurrencySessionVersion(), currencyVersion())
                || !Objects.equals(req.getBaseCurrency(), OrgBaseCurrencyContext.currentBaseCurrency())) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN);
        }
    }
}
