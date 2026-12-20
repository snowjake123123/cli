package com.huake.erp.crm.service.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.agent.field.AgentCrmFieldSets;
import com.huake.erp.agent.field.AgentFieldEngine;
import com.huake.erp.agent.field.AgentFieldInput;
import com.huake.erp.agent.field.AgentFieldResult;
import com.huake.erp.agent.field.AgentFieldSet;
import com.huake.erp.agent.field.AgentFieldValue;
import com.huake.erp.agent.field.AgentOption;
import com.huake.erp.agent.field.AgentOptionSource;
import com.huake.erp.agent.field.AgentOptionSources;
import com.huake.erp.business.vo.resp.BizSalePageExtVo;
import com.huake.erp.business.vo.resp.BizSalePageVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageExtVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageVo;
import com.huake.erp.common.config.agent.AgentPageUtil;
import com.huake.erp.common.config.agent.AgentPermissionUtil;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.config.agent.AgentTextUtil;
import com.huake.erp.crm.entity.CrmBaseIndustry;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmBaseIndustryService;
import com.huake.erp.crm.service.CrmContactRecordService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.crm.service.CrmFollowUpRecordService;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.service.CrmOrderRecordsService;
import com.huake.erp.crm.vo.agent.AgentContactCreateReqVo;
import com.huake.erp.crm.vo.agent.AgentContactRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerCreateReqVo;
import com.huake.erp.crm.vo.agent.AgentCustomerDetailRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerListRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerOverviewRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerPageReqVo;
import com.huake.erp.crm.vo.agent.AgentCustomerPoolListRespVo;
import com.huake.erp.crm.vo.agent.AgentCustomerSearchReqVo;
import com.huake.erp.crm.vo.agent.AgentFollowUpCreateReqVo;
import com.huake.erp.crm.vo.agent.AgentFollowUpPageReqVo;
import com.huake.erp.crm.vo.agent.AgentFollowUpRespVo;
import com.huake.erp.crm.vo.agent.AgentOptionRespVo;
import com.huake.erp.crm.vo.agent.AgentOrderBriefRespVo;
import com.huake.erp.crm.vo.req.CrmContactRecordUpsertVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerRecordSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerUpsertVo;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordPageSelVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDetailRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmCustomerRespBaseVo;
import com.huake.erp.crm.vo.resp.CrmCustomerVo;
import com.huake.erp.crm.vo.resp.CrmEditDataVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordRespVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolPageVo;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import com.huake.erp.model.base.agent.desens.AgentSensitiveValue;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import com.huake.erp.model.base.vo.agent.AgentPreviewData;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.product.service.ProductMainIndustryService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Resource;

/**
 * AI Agent 客户域服务：只做参数适配、行级可见性校验、输出精简，业务逻辑委托既有 Service
 *
 * <p>既有客户详情类接口只按主键查询，Agent 侧在详情、全景、联系人、跟进、写入前统一校验
 * 客户在当前用户团队客户（数据权限内）或公海中，否则按“数据不存在或无权查看”处理。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
@Service
public class AgentCustomerService {

    /** 成交状态字典 */
    public static final String DICT_DEAL_STATUS = "crm_deal_status";

    /** 客户类型字典 */
    public static final String DICT_CUSTOMER_TYPE = "crm_customer_type";

    /** 跟进方式字典 */
    public static final String DICT_FOLLOW_UP_TYPE = "follow_up_type";

    /** 字典启用状态 */
    private static final String DICT_ENABLED = "0";

    /** 团队客户：当前用户及数据权限内用户 */
    private static final int TYPE_TEAM = 2;

    /** 我的客户 */
    private static final int TYPE_MINE = 1;

    /** 私海“全部客户”页面权限码 */
    private static final String PERM_PRIVATE_ALL = "crm:private:all";

    /** 公海列表权限码 */
    private static final String PERM_OPEN_POOL_LIST = "crm:openPool:list";

    /** 详情页签：联系人 */
    private static final String TAB_CONTACT = ":contact:information";

    /** 详情页签：报价记录 */
    private static final String TAB_QUOTATION = ":quotationRecords";

    /** 详情页签：销售记录 */
    private static final String TAB_SALES = ":salesRecords";

    /** 全景接口响应体预算（字节） */
    private static final int OVERVIEW_BUDGET_BYTES = 8 * 1024;

    /** 详情联系人展示上限 */
    private static final int DETAIL_CONTACT_LIMIT = 5;

    /** 全景跟进条数 */
    private static final int OVERVIEW_FOLLOW_UP_LIMIT = 5;

    /** 全景报价/销售条数 */
    private static final int OVERVIEW_ORDER_LIMIT = 3;

    /** 长文本截断长度 */
    private static final int REMARK_LIMIT = 500;

    /** 跟进摘要截断长度 */
    private static final int SUBJECT_LIMIT = 200;

    /** 联系记录正文截断长度 */
    private static final int CONTENT_LIMIT = 500;

    /** 疑似重复提示条数 */
    private static final int SIMILAR_LIMIT = 5;

    /** ERP 客户建档的重复错误码：名称已存在、重复性校验失败 */
    private static final Set<Integer> DUPLICATE_ERROR_CODES = Set.of(
            CustomerErrorCode.CUSTOMER_CUSTOMER_NAME_EXISTS.getCode(), CustomerErrorCode.CUSTOMER_DUPLICATE_CHECK_ERROR.getCode());

    /** 联系记录类型 */
    private static final int RECORD_TYPE_CONTACT = 2;

    /** 私海 */
    private static final String POOL_PRIVATE = "私海";

    /** 公海 */
    private static final String POOL_PUBLIC = "公海";

    /** 联系人启用状态 */
    private static final int CONTACT_ENABLED = 0;

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Resource
    private CrmOpenPoolService crmOpenPoolService;

    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;

    @Resource
    private CrmBaseIndustryService crmBaseIndustryService;

    @Resource
    private ProductMainIndustryService productMainIndustryService;

    @Resource
    private SysContactService sysContactService;

    @Resource
    private CrmFollowUpRecordService crmFollowUpRecordService;

    @Resource
    private CrmOrderRecordsService crmOrderRecordsService;

    @Resource
    private CrmContactRecordService crmContactRecordService;

    @Resource
    private SysDictTypeService sysDictTypeService;

    @Resource
    private SysAuxiliaryService sysAuxiliaryService;

    @Resource
    private AgentFieldEngine fieldEngine;

    @Resource
    private AgentCrmFieldSets crmFieldSets;

    @Resource
    private AgentCustomerFieldMapper customerFieldMapper;

    // ==================== 列表与检索 ====================

    /**
     * 我的/团队客户分页
     *
     * @param reqVo 条件
     * @return 分页
     */
    public BaseResult<AgentPageRespVo<AgentCustomerListRespVo>> page(AgentCustomerPageReqVo reqVo) {
        AgentPageUtil.clamp(reqVo);
        CrmCustomerBaseDynamicDataPageSelVo selVo = new CrmCustomerBaseDynamicDataPageSelVo();
        selVo.setPageNum(reqVo.getPageNum());
        selVo.setPageSize(reqVo.getPageSize());
        selVo.setKeyword(reqVo.getKeyword());
        selVo.setType("team".equalsIgnoreCase(reqVo.getScope()) ? TYPE_TEAM : TYPE_MINE);
        if (CharSequenceUtil.isNotBlank(reqVo.getDealStatus())) {
            selVo.setDealStatusList(Collections.singletonList(reqVo.getDealStatus()));
        }
        if (reqVo.getCustomerLevel() != null) {
            selVo.setCustomerLevelList(Collections.singletonList(reqVo.getCustomerLevel()));
        }
        if (CharSequenceUtil.isNotBlank(reqVo.getCustomerType())) {
            selVo.setCustomerTypeList(Collections.singletonList(reqVo.getCustomerType()));
        }
        BaseResult<Page<CrmCustomerListVo>> result = crmCustomerBaseService.dynamicDataPage(selVo);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        Page<CrmCustomerListVo> page = result.getData();
        List<AgentCustomerListRespVo> list = page.getRecords().stream().map(this::toListVo).collect(Collectors.toList());
        return BaseResult.ofSuccess(AgentPageRespVo.of(list, reqVo.getPageNum(), reqVo.getPageSize(), page.getTotal()));
    }

    /**
     * 公海客户分页
     *
     * @param reqVo 条件
     * @return 分页
     */
    public BaseResult<AgentPageRespVo<AgentCustomerPoolListRespVo>> poolPage(AgentPageReqVo reqVo) {
        String problem = AgentCustomerPoolScope.keywordProblem(reqVo.getKeyword());
        if (problem != null) {
            // GGXM-7458 RQ-09：公海查询必须至少 2 个字符关键词，空/空白/1 个字符直接拒绝，不返回列表与总数
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, problem);
        }
        AgentPageUtil.clamp(reqVo);
        reqVo.setKeyword(reqVo.getKeyword().trim());
        Page<CrmOpenPoolPageVo> page = queryPool(reqVo.getKeyword(), null, reqVo.getPageNum(), reqVo.getPageSize());
        // GGXM-7458 RQ-09：公海列表只返回公开字段（公司名/国家/行业/官网），customerId 仅作定位键
        List<AgentCustomerPoolListRespVo> list = toPoolList(page.getRecords());
        return BaseResult.ofSuccess(AgentPageRespVo.of(list, reqVo.getPageNum(), reqVo.getPageSize(), page.getTotal()));
    }

    /**
     * 批量补充公海列表的公开字段：官网与主营行业。
     *
     * @param customerIds 本页客户 ID
     * @param websiteMap  官网：客户 ID → 官网
     * @param industryMap 主营行业：客户 ID → 行业名称
     */
    private void fillPoolPublicFields(List<Long> customerIds,
                                      Map<Long, String> websiteMap, Map<Long, List<String>> industryMap) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        for (CrmCustomerDetail detail : crmCustomerDetailService.getCustomerDetailByCustomerIds(customerIds)) {
            if (detail != null && detail.getCustomerId() != null) {
                websiteMap.put(detail.getCustomerId(), detail.getWebsite());
            }
        }
        List<CrmBaseIndustry> industries = crmBaseIndustryService.getIndustryIdByCustomerIds(customerIds);
        if (CollUtil.isEmpty(industries)) {
            return;
        }
        Set<Long> industryIds = industries.stream().map(CrmBaseIndustry::getIndustryId)
                .filter(id -> id != null && !Objects.equals(id, 0L)).collect(Collectors.toSet());
        Map<Long, String> nameMap = new LinkedHashMap<>();
        if (CollUtil.isNotEmpty(industryIds)) {
            productMainIndustryService.listByIds(industryIds).forEach(item ->
                    nameMap.put(item.getIndustryId(), item.getName()));
        }
        for (CrmBaseIndustry item : industries) {
            if (item.getCustomerId() == null || item.getIndustryId() == null
                    || Objects.equals(item.getIndustryId(), 0L)) {
                continue;
            }
            String name = nameMap.get(item.getIndustryId());
            if (CharSequenceUtil.isNotBlank(name)) {
                industryMap.computeIfAbsent(item.getCustomerId(), key -> new ArrayList<>()).add(name);
            }
        }
    }

    /**
     * 团队客户 + 公海合并检索：团队条目保持客户列表结构，公海条目只返回公开字段。
     *
     * <p>两类结果分开返回（{@code team} / {@code pool}），避免公海条目混入客户编号、成交状态等私海字段；
     * 两类条目都带 {@code customerId}，列表额度按 ID 去重计量。总条数受每页上限约束（各池平分）。</p>
     *
     * @param reqVo 关键字与范围
     * @return 合并结果（total 为各池总数之和）
     */
    public BaseResult<AgentCustomerSearchRespVo> search(AgentCustomerSearchReqVo reqVo) {
        if (CharSequenceUtil.isBlank(reqVo.getKeyword())) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, "keyword 不能为空");
        }
        AgentPageUtil.clamp(reqVo);
        // 与网页同口径：团队客户需要“全部客户”页面权限，公海需要公海列表权限
        List<String> requested = CollUtil.isEmpty(reqVo.getScopes()) ? List.of("team", "pool") : reqVo.getScopes();
        List<String> scopes = requested.stream()
                .filter(scope -> ("team".equals(scope) && AgentPermissionUtil.has(PERM_PRIVATE_ALL))
                        || ("pool".equals(scope) && AgentPermissionUtil.has(PERM_OPEN_POOL_LIST)))
                .toList();
        if (scopes.isEmpty()) {
            return BaseResult.ofFail(AgentErrorCode.FORBIDDEN);
        }
        if (scopes.contains("pool")) {
            String problem = AgentCustomerPoolScope.keywordProblem(reqVo.getKeyword());
            if (problem != null) {
                // 本次检索会查公海：关键词不足 2 个字符直接拒绝，不返回公海列表与总数
                return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, problem);
            }
        }
        int perScope = Math.max(1, reqVo.getPageSize() / scopes.size());
        AgentCustomerSearchRespVo result = new AgentCustomerSearchRespVo();
        if (scopes.contains("team")) {
            AgentCustomerPageReqVo teamReq = new AgentCustomerPageReqVo();
            teamReq.setScope("team");
            teamReq.setKeyword(reqVo.getKeyword());
            teamReq.setPageNum(reqVo.getPageNum());
            teamReq.setPageSize(perScope);
            BaseResult<AgentPageRespVo<AgentCustomerListRespVo>> team = page(teamReq);
            if (team.isSuccess()) {
                result.setTeam(team.getData().getList());
                result.setTeamTotal(team.getData().getTotal());
            }
        }
        if (scopes.contains("pool")) {
            Page<CrmOpenPoolPageVo> pool = queryPool(reqVo.getKeyword(), null, reqVo.getPageNum(), perScope);
            result.setPool(toPoolList(pool.getRecords()));
            result.setPoolTotal((int) Math.min(pool.getTotal(), Integer.MAX_VALUE));
        }
        result.setPageNum(reqVo.getPageNum());
        result.setPageSize(reqVo.getPageSize());
        result.setTotal(result.getTeamTotal() + result.getPoolTotal());
        result.setHasMore((long) reqVo.getPageNum() * reqVo.getPageSize() < result.getTotal());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 公海分页行 → 公开字段列表项（批量补齐官网与行业）。
     *
     * @param records 公海分页行
     * @return 公海列表项
     */
    private List<AgentCustomerPoolListRespVo> toPoolList(List<CrmOpenPoolPageVo> records) {
        if (CollUtil.isEmpty(records)) {
            return new ArrayList<>();
        }
        List<Long> customerIds = records.stream().map(CrmOpenPoolPageVo::getCustomerId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, String> websiteMap = new LinkedHashMap<>();
        Map<Long, List<String>> industryMap = new LinkedHashMap<>();
        fillPoolPublicFields(customerIds, websiteMap, industryMap);
        return records.stream()
                .map(item -> toPoolListVo(item, websiteMap.get(item.getCustomerId()),
                        industryMap.get(item.getCustomerId())))
                .collect(Collectors.toList());
    }

    // ==================== 详情、全景、联系人、跟进 ====================

    /**
     * 客户详情（联系人最多 5 个）
     *
     * @param customerId 客户 ID
     * @return 详情
     */
    public BaseResult<AgentCustomerDetailRespVo> detail(Long customerId) {
        CrmCustomerBase base = visibleCustomer(customerId);
        if (base == null) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        BaseResult<CrmCustomerVo> result = crmCustomerBaseService.getDetailById(customerId);
        if (!result.isSuccess() || result.getData() == null || result.getData().getCrmCustomerBase() == null) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        AgentCustomerDetailRespVo vo = AgentCustomerPoolScope.isOpenPool(base.getCustomerStatus())
                ? poolPublicDetail(result.getData()) : toDetailVo(result.getData());
        if (!AgentCustomerPoolScope.isOpenPool(base.getCustomerStatus())
                && AgentPermissionUtil.has(tabPermission(base, TAB_CONTACT))) {
            List<AgentContactRespVo> contacts = contacts(customerId);
            vo.setContactCount(contacts.size());
            vo.setContacts(contacts.stream().limit(DETAIL_CONTACT_LIMIT).collect(Collectors.toList()));
        }
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, vo.getCustomerName());
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 客户全景：详情 + 最近联系记录 + 最近报价 + 最近销售，响应控制在 8KB 内
     *
     * @param customerId 客户 ID
     * @return 全景
     */
    public BaseResult<AgentCustomerOverviewRespVo> overview(Long customerId) {
        CrmCustomerBase base = visibleCustomer(customerId);
        if (base == null) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        if (AgentCustomerPoolScope.isOpenPool(base.getCustomerStatus())) {
            // 公海客户不提供全景：联系人、跟进、报价、订单一律不返回
            return BaseResult.ofFail(AgentErrorCode.POOL_PUBLIC_ONLY);
        }
        BaseResult<AgentCustomerDetailRespVo> detail = detail(customerId);
        if (!detail.isSuccess()) {
            return BaseResult.ofFail(detail.getCode(), detail.getMsg());
        }
        AgentCustomerOverviewRespVo vo = new AgentCustomerOverviewRespVo();
        vo.setCustomer(detail.getData());
        if (detail.getData().getContactCount() != null) {
            vo.getCounters().put("contacts", detail.getData().getContactCount());
        }

        // 子查询任一失败不影响整体，只在 hints 中说明
        try {
            AgentFollowUpPageReqVo followReq = new AgentFollowUpPageReqVo();
            followReq.setCustomerId(customerId);
            followReq.setRecordType(RECORD_TYPE_CONTACT);
            followReq.setPageNum(1);
            followReq.setPageSize(OVERVIEW_FOLLOW_UP_LIMIT);
            AgentPageRespVo<AgentFollowUpRespVo> follow = followUpPage(followReq);
            vo.setRecentFollowUps(follow.getList());
            vo.getCounters().put("followUps", (int) follow.getTotal());
        } catch (Exception e) {
            log.warn("Agent客户全景-联系记录查询失败: customerId={}, error={}", customerId, e.getMessage());
            vo.getHints().add("联系记录查询失败，可单独查询该客户的联系记录");
        }
        // 报价、销售按详情页签权限返回，与网页一致
        if (AgentPermissionUtil.has(tabPermission(base, TAB_QUOTATION))) {
            fillRecentQuotations(vo, customerId);
        } else {
            vo.getHints().add("无报价记录查看权限，未返回报价记录");
        }
        if (AgentPermissionUtil.has(tabPermission(base, TAB_SALES))) {
            fillRecentOrders(vo, customerId);
        } else {
            vo.getHints().add("无销售记录查看权限，未返回销售记录");
        }
        trimToBudget(vo, customerId);
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 全景：最近报价（失败只记提示）
     */
    private void fillRecentQuotations(AgentCustomerOverviewRespVo vo, Long customerId) {
        try {
            BizSaleQuotationSheetPageExtVo quote = crmOrderRecordsService.getQuoteList(recordSelVo(customerId)).getData();
            if (quote != null) {
                vo.setRecentQuotations(CollUtil.emptyIfNull(quote.getRecords()).stream().map(this::toOrderVo).collect(Collectors.toList()));
                vo.getCounters().put("quotations", (int) quote.getTotal());
            }
        } catch (Exception e) {
            log.warn("Agent客户全景-报价查询失败: customerId={}, error={}", customerId, e.getMessage());
            vo.getHints().add("报价记录查询失败");
        }
    }

    /**
     * 全景：最近销售（失败只记提示）
     */
    private void fillRecentOrders(AgentCustomerOverviewRespVo vo, Long customerId) {
        try {
            BizSalePageExtVo sale = crmOrderRecordsService.getSaleList(recordSelVo(customerId)).getData();
            if (sale != null) {
                vo.setRecentOrders(CollUtil.emptyIfNull(sale.getRecords()).stream().map(this::toOrderVo).collect(Collectors.toList()));
                vo.getCounters().put("orders", (int) sale.getTotal());
            }
        } catch (Exception e) {
            log.warn("Agent客户全景-销售查询失败: customerId={}, error={}", customerId, e.getMessage());
            vo.getHints().add("销售记录查询失败");
        }
    }

    /**
     * 客户联系人
     *
     * @param customerId 客户 ID
     * @return 联系人
     */
    public BaseResult<List<AgentContactRespVo>> contactList(Long customerId) {
        CrmCustomerBase base = visibleCustomer(customerId);
        if (base == null) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        if (AgentCustomerPoolScope.isOpenPool(base.getCustomerStatus())) {
            // 公海客户不返回联系人（电话/邮箱/联系方式均属私海数据）
            return BaseResult.ofFail(AgentErrorCode.POOL_PUBLIC_ONLY);
        }
        if (!AgentPermissionUtil.has(tabPermission(base, TAB_CONTACT))) {
            return BaseResult.ofFail(AgentErrorCode.FORBIDDEN);
        }
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, base.getCustomerName());
        return BaseResult.ofSuccess(contacts(customerId));
    }

    /**
     * 跟进记录分页
     *
     * @param reqVo 条件
     * @return 分页
     */
    public BaseResult<AgentPageRespVo<AgentFollowUpRespVo>> followUps(AgentFollowUpPageReqVo reqVo) {
        CrmCustomerBase base = visibleCustomer(reqVo.getCustomerId());
        if (base == null) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        if (AgentCustomerPoolScope.isOpenPool(base.getCustomerStatus())) {
            // 公海客户不返回跟进记录（联系记录、邮件、报价等业务记录均属私海数据）
            return BaseResult.ofFail(AgentErrorCode.POOL_PUBLIC_ONLY);
        }
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, base.getCustomerName());
        return BaseResult.ofSuccess(followUpPage(reqVo));
    }

    /**
     * 联系记录选项：跟进方式，及（指定跟进方式时）其下的联系方式
     *
     * @param followUpModeId 跟进方式
     * @return 选项
     */
    public Map<String, List<AgentOptionRespVo>> followUpOptions(Long followUpModeId) {
        Map<String, List<AgentOptionRespVo>> result = new LinkedHashMap<>();
        result.put("followUpModes", enabledDict(DICT_FOLLOW_UP_TYPE).stream()
                .map(item -> option(item.getDictValue(), item.getDictLabel(), null))
                .collect(Collectors.toList()));
        result.put("contactTypes", contactTypes(followUpModeId == null ? null : String.valueOf(followUpModeId)).stream()
                .map(item -> option(String.valueOf(item.getId()), item.getCnName(), item.getFollowUp()))
                .collect(Collectors.toList()));
        return result;
    }

    // ==================== 写操作：新建客户 ====================

    /**
     * 新建客户预览：按网页新增客户页面校验必填（含本组织字段配置）、匹配字典、带出默认值，精确查重（失败）、疑似重复（提醒）
     *
     * @param reqVo 入参
     * @return 预览
     */
    public BaseResult<AgentPreviewData> previewCreate(AgentCustomerCreateReqVo reqVo) {
        AgentFieldSet set = crmFieldSets.customerCreate();
        AgentFieldResult fields = evaluateCustomer(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        BaseResult<AgentPreviewData> duplicate = duplicateOf(fields);
        if (duplicate != null) {
            return duplicate;
        }
        AgentPreviewData data = new AgentPreviewData();
        data.setTargetName(AgentSensitiveValue.cleanText(fields.text("customerName")));
        fields.fillPreview(data);
        // 疑似重复：按名称在团队客户与公海检索
        AgentCustomerSearchReqVo similarReq = new AgentCustomerSearchReqVo();
        similarReq.setKeyword(fields.text("customerName"));
        similarReq.setPageSize(SIMILAR_LIMIT * 2);
        BaseResult<AgentCustomerSearchRespVo> similar = search(similarReq);
        if (similar.isSuccess()) {
            // 疑似重复提示最多 SIMILAR_LIMIT 条：团队条目在前，公海条目在后
            int warned = 0;
            for (AgentCustomerListRespVo item : similar.getData().getTeam()) {
                if (warned++ >= SIMILAR_LIMIT) {
                    break;
                }
                data.warn(CharSequenceUtil.format("疑似重复：{}（ID {}，{}）",
                        AgentSensitiveValue.cleanText(item.getCustomerName()),
                        item.getCustomerId(), item.getPoolStatus()));
            }
            for (AgentCustomerPoolListRespVo item : similar.getData().getPool()) {
                if (warned++ >= SIMILAR_LIMIT) {
                    break;
                }
                data.warn(CharSequenceUtil.format("疑似重复：{}（ID {}，{}）",
                        AgentSensitiveValue.cleanText(item.getCustomerName()),
                        item.getCustomerId(), POOL_PUBLIC));
            }
        }
        return BaseResult.ofSuccess(data);
    }

    /**
     * 新建客户：执行前按同一口径复核字段，组装与网页一致的数据后调用 ERP 新建
     *
     * @param reqVo 入参
     * @return 新客户 ID、编号、名称
     */
    public BaseResult<Object> create(AgentCustomerCreateReqVo reqVo) {
        AgentFieldSet set = crmFieldSets.customerCreate();
        AgentFieldResult fields = evaluateCustomer(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        CrmCustomerUpsertVo upsertVo = customerFieldMapper.toCustomer(fields);
        BaseResult<Object> result = crmCustomerBaseService.insert(upsertVo);
        if (!result.isSuccess() && DUPLICATE_ERROR_CODES.contains(result.getCode())) {
            // 预览与确认之间被他人建档：返回与预览相同的重复说明
            BaseResult<Object> duplicate = duplicateOf(fields);
            if (duplicate != null) {
                return duplicate;
            }
        }
        String customerName = fields.text("customerName");
        markTarget(result, "customerId", customerName);
        Long customerId = idOf(result, "customerId");
        if (customerId == null) {
            return result;
        }
        CrmCustomerBase base = crmCustomerBaseService.getById(customerId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("customerId", customerId);
        data.put("customerCode", base == null ? null : base.getCustomerCode());
        // 成功结果中的名称可能混入电话/邮箱，按自由文本规则清洗
        data.put("customerName", AgentSensitiveValue.cleanText(customerName));
        return BaseResult.ofSuccess(data);
    }

    /**
     * 新建客户字段解析：字段引擎 + 客户联系人至少一种联系方式
     */
    private AgentFieldResult evaluateCustomer(AgentFieldSet set, AgentCustomerCreateReqVo reqVo) {
        AgentFieldResult fields = fieldEngine.evaluate(set, customerFieldMapper.customerInput(reqVo));
        customerFieldMapper.checkContactWay(fields);
        return fields;
    }

    /**
     * 逐项精确查重，说明撞上的是哪一项；可见范围内的已有客户给出 ID，范围外的只说明重复不暴露档案
     *
     * @param fields 已解析的新建字段
     * @param <T>    返回数据类型
     * @return 重复时的失败结果；不重复返回 null
     */
    private <T> BaseResult<T> duplicateOf(AgentFieldResult fields) {
        String name = fields.text("customerName");
        CrmEditDataVo nameCheck = new CrmEditDataVo();
        nameCheck.setCustomerName(name);
        if (crmCustomerBaseService.duplicateCheck(nameCheck) != null) {
            AgentCustomerSearchReqVo searchReq = new AgentCustomerSearchReqVo();
            searchReq.setKeyword(name);
            searchReq.setPageSize(SIMILAR_LIMIT * 2);
            BaseResult<AgentCustomerSearchRespVo> found = search(searchReq);
            // 公海条目只有公开字段，撞车提示只可能来自团队条目（含编号）
            AgentCustomerListRespVo existing = !found.isSuccess() ? null : found.getData().getTeam().stream()
                    .filter(item -> name.equals(item.getCustomerName()))
                    .findFirst()
                    .orElse(null);
            if (existing != null) {
                return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, CharSequenceUtil.format(
                        "客户已存在：{}（编号 {}，ID {}，{}），不要重复建档，可直接查看该客户",
                        AgentSensitiveValue.cleanText(existing.getCustomerName()),
                        existing.getCustomerCode(), existing.getCustomerId(), existing.getPoolStatus()));
            }
            // 公海条目只有公开字段：只说明 ID 与在公海，不拼电话/邮箱等联系方式
            AgentCustomerPoolListRespVo poolExisting = !found.isSuccess() ? null
                    : found.getData().getPool().stream()
                    .filter(item -> name.equals(item.getCustomerName())).findFirst().orElse(null);
            if (poolExisting != null) {
                return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, CharSequenceUtil.format(
                        "客户已存在：{}（ID {}，公海），不要重复建档；如需查看联系方式，请先在 ERP 认领该客户",
                        AgentSensitiveValue.cleanText(poolExisting.getCustomerName()), poolExisting.getCustomerId()));
            }
            return duplicateInvisible("客户名称", name, null);
        }
        String shortName = fields.text("customerShortName");
        if (CharSequenceUtil.isNotBlank(shortName)) {
            CrmEditDataVo shortCheck = new CrmEditDataVo();
            shortCheck.setCustomerShortName(shortName);
            if (crmCustomerBaseService.duplicateCheck(shortCheck) != null) {
                return duplicateInvisible("客户简称", shortName, null);
            }
        }
        String website = fields.text("website");
        if (CharSequenceUtil.isNotBlank(website)) {
            CrmEditDataVo websiteCheck = new CrmEditDataVo();
            websiteCheck.setWebsite(website);
            if (crmCustomerBaseService.duplicateCheck(websiteCheck) != null) {
                return duplicateInvisible("公司网址", website, AgentSensitiveType.URL);
            }
        }
        String telephone = fields.text("telephone");
        if (CharSequenceUtil.isNotBlank(telephone)) {
            CrmEditDataVo phoneCheck = new CrmEditDataVo();
            phoneCheck.setTelephone(telephone);
            if (crmCustomerBaseService.duplicateCheck(phoneCheck) != null) {
                return duplicateInvisible("公司总机", telephone, AgentSensitiveType.PHONE);
            }
        }
        String certificatesNo = fields.text("certificatesNo");
        if (CharSequenceUtil.isNotBlank(certificatesNo)) {
            CrmEditDataVo certCheck = new CrmEditDataVo();
            certCheck.setCertificatesNo(certificatesNo);
            if (crmCustomerBaseService.duplicateCheck(certCheck) != null) {
                return duplicateInvisible("证件号码", certificatesNo, AgentSensitiveType.ID_CARD);
            }
        }
        return null;
    }

    /**
     * 与已有客户重复，但无法在当前用户可见范围内定位到该客户
     *
     * @param field 字段名称
     * @param value 撞重的值；返回前按敏感类型脱敏，错误信息不拼回真实值（GGXM-7458 DES-01）
     * @param type  敏感类型；为 null 时按自由文本规则清洗
     * @param <T>   返回数据类型
     * @return 失败结果
     */
    private <T> BaseResult<T> duplicateInvisible(String field, String value, AgentSensitiveType type) {
        return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, CharSequenceUtil.format(
                "{}「{}」与 ERP 中已有客户重复；可能不在你的可见范围（由其他同事负责）；请先检索确认或向管理员确认，不要换个写法重复建档",
                field, AgentSensitiveValue.clean(value, type)));
    }

    // ==================== 写操作：联系人 ====================

    /**
     * 新增联系人预览：按网页联系人弹窗校验必填（含本组织字段配置）、匹配字典、带出默认值
     *
     * @param reqVo 入参
     * @return 预览
     */
    public BaseResult<AgentPreviewData> previewContact(AgentContactCreateReqVo reqVo) {
        BaseResult<CrmCustomerBase> check = checkWritable(reqVo.getCustomerId());
        if (!check.isSuccess()) {
            return BaseResult.ofFail(check.getCode(), check.getMsg(), null, check.getArgs());
        }
        AgentFieldSet set = crmFieldSets.contactCreate();
        AgentFieldResult fields = evaluateContact(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        String customerName = check.getData().getCustomerName();
        String contactName = fields.text("contactName");
        String email = fields.text("contactEmail");
        AgentPreviewData data = new AgentPreviewData();
        data.setTargetName(AgentSensitiveValue.cleanText(customerName));
        data.put("客户", AgentSensitiveValue.cleanText(customerName) + "（ID " + reqVo.getCustomerId() + "）");
        fields.fillPreview(data);
        contacts(reqVo.getCustomerId()).stream()
                .filter(item -> CharSequenceUtil.equalsIgnoreCase(item.getContactName(), contactName)
                        || (CharSequenceUtil.isNotBlank(email) && CharSequenceUtil.equalsIgnoreCase(item.getCommonMail(), email)))
                .forEach(item -> data.warn(CharSequenceUtil.format("该客户已有同名或同邮箱联系人：{}（ID {}）",
                        AgentSensitiveValue.cleanText(item.getContactName()), item.getContactId())));
        return BaseResult.ofSuccess(data);
    }

    /**
     * 新增联系人：执行前复核客户可写与字段，组装与网页一致的联系人（含全部联系方式）
     *
     * @param reqVo 入参
     * @return 结果
     */
    public BaseResult<Object> createContact(AgentContactCreateReqVo reqVo) {
        // 确认执行时复核：预览后客户可能已被释放或交接
        BaseResult<CrmCustomerBase> check = checkWritable(reqVo.getCustomerId());
        if (!check.isSuccess()) {
            return BaseResult.ofFail(check.getCode(), check.getMsg(), null, check.getArgs());
        }
        AgentFieldSet set = crmFieldSets.contactCreate();
        AgentFieldResult fields = evaluateContact(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        SysContactVo contactVo = customerFieldMapper.toContact(fields, reqVo.getCustomerId());
        // 追加联系人不抢占默认联系人
        contactVo.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
        BaseResult<Object> result = sysContactService.insert(contactVo);
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_ID, reqVo.getCustomerId());
        Long contactId = idOf(result, "contactId");
        if (contactId == null) {
            return result;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("contactId", contactId);
        data.put("contactName", AgentSensitiveValue.cleanText(fields.text("contactName")));
        data.put("customerId", reqVo.getCustomerId());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 新增联系人字段解析：字段引擎 + 至少一种联系方式
     */
    private AgentFieldResult evaluateContact(AgentFieldSet set, AgentContactCreateReqVo reqVo) {
        AgentFieldResult fields = fieldEngine.evaluate(set, customerFieldMapper.contactInput(reqVo));
        customerFieldMapper.checkContactWay(fields);
        return fields;
    }

    // ==================== 写操作：联系记录 ====================

    /**
     * 新增联系记录预览：校验联系人属于该客户且启用、跟进方式与联系方式在租户内有效
     *
     * @param reqVo 入参
     * @return 预览
     */
    public BaseResult<AgentPreviewData> previewFollowUp(AgentFollowUpCreateReqVo reqVo) {
        BaseResult<CrmCustomerBase> check = checkWritable(reqVo.getCustomerId());
        if (!check.isSuccess()) {
            return BaseResult.ofFail(check.getCode(), check.getMsg(), null, check.getArgs());
        }
        AgentFieldSet set = followUpFieldSet(reqVo.getCustomerId());
        AgentFieldResult fields = evaluateFollowUp(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        String customerName = check.getData().getCustomerName();
        AgentPreviewData data = new AgentPreviewData();
        data.setTargetName(AgentSensitiveValue.cleanText(customerName));
        data.put("客户", AgentSensitiveValue.cleanText(customerName) + "（ID " + reqVo.getCustomerId() + "）");
        fields.fillPreview(data);
        return BaseResult.ofSuccess(data);
    }

    /**
     * 新增联系记录：执行前按同一口径复核
     *
     * @param reqVo 入参
     * @return 结果
     */
    public BaseResult<Object> createFollowUp(AgentFollowUpCreateReqVo reqVo) {
        BaseResult<CrmCustomerBase> check = checkWritable(reqVo.getCustomerId());
        if (!check.isSuccess()) {
            return BaseResult.ofFail(check.getCode(), check.getMsg(), null, check.getArgs());
        }
        AgentFieldSet set = followUpFieldSet(reqVo.getCustomerId());
        AgentFieldResult fields = evaluateFollowUp(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        CrmContactRecordUpsertVo record = customerFieldMapper.toContactRecord(fields, reqVo.getCustomerId());
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_ID, reqVo.getCustomerId());
        BaseResult<Object> result = crmContactRecordService.insert(record);
        if (result == null || !result.isSuccess()) {
            return result;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("customerId", reqVo.getCustomerId());
        data.put("contactId", record.getContactId());
        data.put("followUpModeName", record.getFollowUpModeName());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 联系记录字段清单（字段查询用）：先校验客户可见且在私海，避免借选项查询看到无权客户的联系人
     *
     * @param customerId 客户 ID
     * @return 字段清单
     */
    public BaseResult<AgentFieldSet> followUpFieldSetChecked(Long customerId) {
        BaseResult<CrmCustomerBase> check = checkWritable(customerId);
        if (!check.isSuccess()) {
            return BaseResult.ofFail(check.getCode(), check.getMsg(), null, check.getArgs());
        }
        return BaseResult.ofSuccess(followUpFieldSet(customerId));
    }

    /**
     * 联系记录字段清单：联系人取该客户启用的联系人，联系方式按所选跟进方式筛选（与网页弹窗一致）
     */
    public AgentFieldSet followUpFieldSet(Long customerId) {
        AgentOptionSource contactSource = AgentOptionSources.of("该客户的联系人", resolved -> customerId == null ? List.of()
                : CollUtil.emptyIfNull(sysContactService.getContactsByModuleIds(Collections.singletonList(customerId))).stream()
                .filter(c -> Objects.equals(c.getContactStatus(), CONTACT_ENABLED))
                .map(c -> {
                    Map<String, String> ways = new LinkedHashMap<>();
                    CollUtil.emptyIfNull(c.getContactTypeList()).stream()
                            .filter(w -> CharSequenceUtil.isNotBlank(w.getContactTypeCode()) && CharSequenceUtil.isNotBlank(w.getValue()))
                            .forEach(w -> ways.putIfAbsent(w.getContactTypeCode(), w.getValue()));
                    return new AgentOption(c.getContactId(), c.getContactName(), null).extra(AgentCrmFieldSets.EXTRA_WAYS, ways);
                }).toList());
        AgentOptionSource typeSource = AgentOptionSources.of("辅助资料-联系方式（按跟进方式）", resolved -> {
            AgentFieldValue mode = resolved.get("followUpMode");
            if (mode == null) {
                return List.of();
            }
            return contactTypes(mode.value()).stream()
                    .map(t -> new AgentOption(t.getId(), t.getCnName(), t.getEnName()).extra(AgentOptionSources.EXTRA_CODE, t.getContactTypeCode()))
                    .toList();
        });
        return crmFieldSets.followUpCreate(contactSource, typeSource);
    }

    /**
     * 新增联系记录字段解析：字段引擎 + 联系号码按跟进方式联动必填
     */
    private AgentFieldResult evaluateFollowUp(AgentFieldSet set, AgentFollowUpCreateReqVo reqVo) {
        Map<String, String> input = new AgentFieldInput()
                .put("contact", reqVo.getContactId())
                .put("followUpMode", reqVo.getFollowUpModeId())
                .put("contactType", reqVo.getContactTypeId())
                .put("contactValue", reqVo.getContactNum())
                .put("content", reqVo.getContent())
                .put("recordTheme", reqVo.getRecordTheme())
                .with(reqVo.getFields());
        AgentFieldResult fields = fieldEngine.evaluate(set, input);
        // 网页：跟进方式为会面类时联系号码不必填，其他必填
        String mode = fields.value("followUpMode");
        if (mode != null && !AgentCrmFieldSets.FOLLOW_UP_MEETING.equals(mode) && fields.has("contactType") && !fields.has("contactValue")) {
            fields.missing("contactValue", "必填（页面固定必填）：该联系人在所选联系方式下没有号码，请向用户确认");
        }
        return fields;
    }

    // ==================== 内部方法 ====================

    /**
     * 客户是否可查看（与网页打开客户详情同一校验）
     *
     * @param customerId 客户 ID
     * @return 是否可见
     */
    public boolean isVisible(Long customerId) {
        return visibleCustomer(customerId) != null;
    }

    /**
     * 按网页客户详情口径校验可见性：回收站、客户池、黑名单、公海各需对应列表权限，私海按页面与数据权限，
     * 总经理不受限（{@link CrmCustomerBaseService#detailPermissionCheck}）
     *
     * @param customerId 客户 ID
     * @return 可见时返回客户，否则 null
     */
    private CrmCustomerBase visibleCustomer(Long customerId) {
        if (customerId == null || customerId <= 0) {
            return null;
        }
        BaseResult<CrmCustomerVo> check = crmCustomerBaseService.detailPermissionCheck(customerId, null, null);
        if (check == null || !check.isSuccess()) {
            return null;
        }
        return crmCustomerBaseService.getById(customerId);
    }

    /**
     * 新增联系人/联系记录前校验：可见且为私海客户（网页只在私海客户详情提供这两个入口）
     */
    private BaseResult<CrmCustomerBase> checkWritable(Long customerId) {
        CrmCustomerBase base = visibleCustomer(customerId);
        if (base == null) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        if (!Objects.equals(base.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue())) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, "只能为私海客户新增联系人或联系记录");
        }
        // 客户已确定：之后字段校验不通过时，指令记录的目标也显示客户名称
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, base.getCustomerName());
        return BaseResult.ofSuccess(base);
    }

    /**
     * 客户详情页签权限码：前缀按客户所在位置（私海/公海/客户池/黑名单），与网页详情页一致
     *
     * <p>GGXM-7458 RQ-02：报价（{@code :quotationRecords}）与销售（{@code :salesRecords}）页签
     * 均以本方法生成的权限码经 {@link AgentPermissionUtil#has(String)} 判断后才填充金额；
     * 返回 null 表示位置无法识别，视为无权限，金额字段不会返回。</p>
     *
     * @param base 客户
     * @param tab  页签后缀
     * @return 权限码；位置无法识别时返回 null（视为无权限）
     */
    static String tabPermission(CrmCustomerBase base, String tab) {
        if (base == null) {
            return null;
        }
        Integer status = base.getCustomerStatus();
        String prefix;
        if (Objects.equals(status, CustomerStatusEnum.NORMAL.getValue())) {
            prefix = PERM_PRIVATE_ALL;
        } else if (Objects.equals(status, CustomerStatusEnum.PUBLIC.getValue())) {
            prefix = "crm:openPool";
        } else if (Objects.equals(status, CustomerStatusEnum.CUSTOMER_POOL.getValue())) {
            prefix = "crm:customerPool";
        } else if (Objects.equals(status, CustomerStatusEnum.BLACK_LIST.getValue())) {
            prefix = "crm:blackList";
        } else {
            return null;
        }
        return prefix + tab;
    }

    private Page<CrmOpenPoolPageVo> queryPool(String keyword, Long customerId, int pageNum, int pageSize) {
        CrmOpenPoolQueryReqVo queryReqVo = new CrmOpenPoolQueryReqVo();
        queryReqVo.setPageNum(pageNum);
        queryReqVo.setPageSize(pageSize);
        queryReqVo.setKeyword(keyword);
        if (customerId != null) {
            queryReqVo.setCustomerIds(Collections.singletonList(customerId));
        }
        Page<CrmOpenPoolPageVo> page = crmOpenPoolService.getOpenPoolList(queryReqVo);
        return page == null ? new Page<>(pageNum, pageSize) : page;
    }

    private List<AgentContactRespVo> contacts(Long customerId) {
        List<SysContactVo> contacts = sysContactService.getContactsByModuleIds(Collections.singletonList(customerId));
        return CollUtil.emptyIfNull(contacts).stream().map(item -> {
            AgentContactRespVo vo = new AgentContactRespVo();
            vo.setContactId(item.getContactId());
            vo.setContactName(item.getContactName());
            vo.setDuty(item.getDuty());
            vo.setCommonMail(item.getCommonMail());
            vo.setIsDefault(Objects.equals(item.getIsDefault(), 0));
            vo.setEnabled(Objects.equals(item.getContactStatus(), CONTACT_ENABLED));
            vo.setContactWays(CollUtil.emptyIfNull(item.getContactTypeList()).stream()
                    .filter(way -> CharSequenceUtil.isNotBlank(way.getValue()))
                    .map(way -> CharSequenceUtil.blankToDefault(way.getContactTypeCode(), way.getAuxName()) + ":" + way.getValue())
                    .collect(Collectors.joining("; ")));
            return vo;
        }).collect(Collectors.toList());
    }

    private AgentPageRespVo<AgentFollowUpRespVo> followUpPage(AgentFollowUpPageReqVo reqVo) {
        AgentPageUtil.clamp(reqVo);
        CrmFollowUpRecordPageSelVo selVo = new CrmFollowUpRecordPageSelVo();
        selVo.setCustomerId(reqVo.getCustomerId());
        selVo.setRecordType(reqVo.getRecordType() == null ? RECORD_TYPE_CONTACT : reqVo.getRecordType());
        selVo.setPageNum(reqVo.getPageNum());
        selVo.setPageSize(reqVo.getPageSize());
        BaseResult<Page<CrmFollowUpRecordRespVo>> result = crmFollowUpRecordService.page(selVo);
        Page<CrmFollowUpRecordRespVo> page = result == null || result.getData() == null
                ? new Page<>(reqVo.getPageNum(), reqVo.getPageSize()) : result.getData();
        List<AgentFollowUpRespVo> list = page.getRecords().stream().map(this::toFollowUpVo).collect(Collectors.toList());
        fillContactRecordContent(list);
        return AgentPageRespVo.of(list, reqVo.getPageNum(), reqVo.getPageSize(), page.getTotal());
    }

    /**
     * 联系记录列表接口不返回正文，按 ID 批量补充内容、跟进方式与联系方式
     *
     * @param list 跟进记录
     */
    private void fillContactRecordContent(List<AgentFollowUpRespVo> list) {
        List<Long> recordIds = list.stream()
                .filter(item -> Objects.equals(item.getRecordType(), RECORD_TYPE_CONTACT))
                .map(AgentFollowUpRespVo::getId).filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(recordIds)) {
            return;
        }
        Map<Long, CrmContactRecord> recordMap = crmContactRecordService.listByIds(recordIds).stream()
                .collect(Collectors.toMap(CrmContactRecord::getRecordId, item -> item, (a, b) -> a));
        for (AgentFollowUpRespVo vo : list) {
            CrmContactRecord record = recordMap.get(vo.getId());
            if (record == null) {
                continue;
            }
            // GGXM-7458 D-04：先脱敏再截断，避免截断把电话/邮箱切成无法识别的残留片段
            vo.setContent(CharSequenceUtil.subPre(AgentSensitiveValue.cleanText(record.getContent()), CONTENT_LIMIT));
            vo.setFollowUpModeName(record.getFollowUpModeName());
            vo.setContactTypeName(record.getContactTypeName());
            if (CharSequenceUtil.isBlank(vo.getSubject())) {
                vo.setSubject(CharSequenceUtil.subPre(AgentSensitiveValue.cleanText(record.getContent()), SUBJECT_LIMIT));
            }
        }
    }

    private List<SysDictData> enabledDict(String dictType) {
        BaseResult<List<SysDictData>> result = sysDictTypeService.selectDictDataByType(dictType);
        if (result == null || !result.isSuccess() || CollUtil.isEmpty(result.getData())) {
            return new ArrayList<>();
        }
        return result.getData().stream().filter(item -> Objects.equals(DICT_ENABLED, item.getStatus())).collect(Collectors.toList());
    }

    private Map<String, String> dictMap(String dictType) {
        Map<String, String> map = new LinkedHashMap<>();
        enabledDict(dictType).forEach(item -> map.putIfAbsent(item.getDictValue(), item.getDictLabel()));
        return map;
    }

    private List<SysAuxiliaryPageVo> contactTypes(String followUpValue) {
        SysAuxiliaryReqVo reqVo = new SysAuxiliaryReqVo();
        reqVo.setAuxiliaryType(AuxiliaryConstants.CONTACT_TYPE);
        reqVo.setStatus(0);
        if (CharSequenceUtil.isNotBlank(followUpValue)) {
            reqVo.setFollowUp(Collections.singletonList(Integer.valueOf(followUpValue)));
        }
        return CollUtil.emptyIfNull(sysAuxiliaryService.getAuxiliaryList(reqVo));
    }

    private CrmCustomerRecordSelVo recordSelVo(Long customerId) {
        CrmCustomerRecordSelVo selVo = new CrmCustomerRecordSelVo();
        selVo.setCustomerId(customerId);
        selVo.setPageNum(1);
        selVo.setPageSize(OVERVIEW_ORDER_LIMIT);
        return selVo;
    }

    /**
     * 全景超出预算时按 跟进 → 报价 → 销售 逐级减半
     */
    private void trimToBudget(AgentCustomerOverviewRespVo vo, Long customerId) {
        int guard = 0;
        while (JSON.toJSONString(vo).getBytes(StandardCharsets.UTF_8).length > OVERVIEW_BUDGET_BYTES && guard++ < 10) {
            if (halve(vo.getRecentFollowUps())) {
                vo.getHints().add("联系记录已截断，完整列表需单独查询该客户的联系记录");
            } else if (halve(vo.getRecentQuotations()) || halve(vo.getRecentOrders())) {
                vo.getHints().add("报价/销售记录已截断");
            } else if (vo.getCustomer() != null && CollUtil.isNotEmpty(vo.getCustomer().getContacts())) {
                vo.getCustomer().setContacts(new ArrayList<>());
                vo.getHints().add("联系人已省略，完整列表需单独查询该客户的联系人");
            } else {
                break;
            }
        }
    }

    private boolean halve(List<?> list) {
        if (list == null || list.isEmpty()) {
            return false;
        }
        int keep = list.size() / 2;
        while (list.size() > keep) {
            list.remove(list.size() - 1);
        }
        return true;
    }

    private void markTarget(BaseResult<Object> result, String idField, String name) {
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, name);
        Long id = idOf(result, idField);
        if (id != null) {
            AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_ID, id);
        }
    }

    /**
     * 从 ERP 写接口的返回体中取 ID 字段（返回体类型不统一）
     *
     * @param result  返回
     * @param idField 字段名
     * @return ID；失败或缺失时为 null
     */
    private Long idOf(BaseResult<Object> result, String idField) {
        if (result == null || !result.isSuccess() || result.getData() == null) {
            return null;
        }
        Object json = JSON.toJSON(result.getData());
        if (json instanceof JSONObject jsonObject && jsonObject.get(idField) != null) {
            return jsonObject.getLong(idField);
        }
        return null;
    }

    private AgentOptionRespVo option(String value, String name, String parentValue) {
        AgentOptionRespVo vo = new AgentOptionRespVo();
        vo.setValue(value);
        vo.setName(name);
        vo.setParentValue(parentValue);
        return vo;
    }

    private AgentCustomerListRespVo toListVo(CrmCustomerListVo source) {
        AgentCustomerListRespVo vo = new AgentCustomerListRespVo();
        vo.setCustomerId(source.getCustomerId());
        vo.setCustomerCode(source.getCustomerCode());
        vo.setCustomerName(source.getCustomerName());
        vo.setCustomerShortName(source.getCustomerShortName());
        vo.setDealStatus(source.getDealStatus());
        vo.setDealStatusName(source.getDealStatusName());
        vo.setTraceStatusName(source.getTraceStatusName());
        vo.setCustomerLevel(source.getCustomerLevel());
        vo.setCustomerTypeName(source.getCustomerTypeName());
        vo.setCountryName(source.getCountryName());
        vo.setChargeUserNames(chargeNames(source.getChargeUsers()));
        vo.setPoolStatus(Objects.equals(source.getCustomerStatus(), CustomerStatusEnum.PUBLIC.getValue()) ? POOL_PUBLIC : POOL_PRIVATE);
        vo.setContactTime(format(source.getContactTime()));
        return vo;
    }

    /**
     * 公海列表项：只组装公开字段，其余字段保持为空（GGXM-7458 RQ-09）。
     *
     * @param source     公海分页行
     * @param website    官网（清洗由序列化器的 URL 规则完成）
     * @param industries 主营行业
     * @return 公海列表项
     */
    private AgentCustomerPoolListRespVo toPoolListVo(CrmOpenPoolPageVo source, String website, List<String> industries) {
        AgentCustomerPoolListRespVo vo = new AgentCustomerPoolListRespVo();
        vo.setCustomerId(source.getCustomerId());
        vo.setCustomerName(source.getCustomerName());
        vo.setCountryName(source.getCountryName());
        vo.setIndustries(industries);
        vo.setWebsite(website);
        return vo;
    }

    /**
     * 最近联系时间：网页详情接口不返回该字段，按客户主表补齐，与列表口径一致
     */
    private Date lastContactTime(Long customerId) {
        if (customerId == null) {
            return null;
        }
        CrmCustomerBase row = crmCustomerBaseService.getOne(new LambdaQueryWrapper<CrmCustomerBase>()
                .select(CrmCustomerBase::getCustomerId, CrmCustomerBase::getContactTime)
                .eq(CrmCustomerBase::getCustomerId, customerId), false);
        return row == null ? null : row.getContactTime();
    }

    /**
     * 公海客户详情：只回填公开字段白名单（客户 ID、公司名、国家/地区、主营行业、官网），
     * 不返回联系方式、地址、备注、跟进、报价与订单（GGXM-7458 RQ-09）。
     *
     * @param source 客户详情原始数据
     * @return 仅含公开字段的详情
     */
    static AgentCustomerDetailRespVo poolPublicDetail(CrmCustomerVo source) {
        AgentCustomerDetailRespVo vo = new AgentCustomerDetailRespVo();
        if (source == null || source.getCrmCustomerBase() == null) {
            return vo;
        }
        CrmCustomerRespBaseVo base = source.getCrmCustomerBase();
        vo.setCustomerId(base.getCustomerId());
        vo.setCustomerName(base.getCustomerName());
        CrmCustomerDetailRespVo detail = source.getCrmCustomerDetail();
        if (detail != null) {
            vo.setCountryName(detail.getCountryName());
            vo.setIndustries(detail.getIndustryNames());
            vo.setWebsite(detail.getWebsite());
        }
        return vo;
    }

    private AgentCustomerDetailRespVo toDetailVo(CrmCustomerVo source) {
        AgentCustomerDetailRespVo vo = new AgentCustomerDetailRespVo();
        CrmCustomerRespBaseVo base = source.getCrmCustomerBase();
        vo.setCustomerId(base.getCustomerId());
        vo.setCustomerCode(base.getCustomerCode());
        vo.setCustomerName(base.getCustomerName());
        vo.setCustomerShortName(base.getCustomerShortName());
        vo.setDealStatus(base.getDealStatus());
        vo.setDealStatusName(dictMap(DICT_DEAL_STATUS).get(base.getDealStatus()));
        vo.setTraceStatusName(base.getTraceStatusName());
        vo.setCustomerLevel(base.getCustomerLevel());
        vo.setCustomerType(base.getCustomerType());
        vo.setCustomerTypeName(base.getCustomerTypeName());
        vo.setBusinessTypeName(base.getBusinessTypeName());
        vo.setContactTime(format(base.getContactTime() != null ? base.getContactTime() : lastContactTime(base.getCustomerId())));
        vo.setCreateTime(format(base.getCreateTime()));
        CrmCustomerDetailRespVo detail = source.getCrmCustomerDetail();
        if (detail != null) {
            vo.setCountryName(detail.getCountryName());
            vo.setWebsite(detail.getWebsite());
            vo.setTelephone(detail.getTelephone());
            vo.setBusinessAddress(detail.getBusinessAddress());
            vo.setFocusProduct(AgentTextUtil.joinNonBlank(detail.getFocusProduct()));
            // GGXM-7458 D-04：备注先脱敏再截断
            vo.setRemarks(CharSequenceUtil.subPre(AgentSensitiveValue.cleanText(detail.getRemarks()), REMARK_LIMIT));
        }
        vo.setChargeUserNames(chargeNames(source.getCrmChargeUsers()));
        return vo;
    }

    private AgentFollowUpRespVo toFollowUpVo(CrmFollowUpRecordRespVo source) {
        AgentFollowUpRespVo vo = new AgentFollowUpRespVo();
        vo.setId(source.getId());
        vo.setRecordType(source.getRecordType());
        vo.setRecordTypeName(recordTypeName(source.getRecordType()));
        // GGXM-7458 D-04：摘要先脱敏再截断
        vo.setSubject(CharSequenceUtil.subPre(AgentSensitiveValue.cleanText(
                CharSequenceUtil.blankToDefault(source.getSubject(), source.getRemarks())), SUBJECT_LIMIT));
        vo.setContactName(source.getContactName());
        vo.setFollowUpName(source.getFollowUpName());
        vo.setDirection(source.getIsInto() == null ? null : (source.getIsInto() == 1 ? "进" : "出"));
        vo.setCreateTime(format(source.getCreateTime()));
        return vo;
    }

    private AgentOrderBriefRespVo toOrderVo(BizSaleQuotationSheetPageVo source) {
        AgentOrderBriefRespVo vo = new AgentOrderBriefRespVo();
        vo.setId(source.getQuotationId());
        vo.setCode(source.getSheetCode());
        vo.setAmount(source.getTotalOrderAmount());
        vo.setCurrency(source.getCurrencyName());
        vo.setStatus(source.getSheetStatus());
        vo.setDate(format(source.getSheetTime()));
        return vo;
    }

    private AgentOrderBriefRespVo toOrderVo(BizSalePageVo source) {
        AgentOrderBriefRespVo vo = new AgentOrderBriefRespVo();
        vo.setId(source.getOrderId());
        vo.setCode(source.getOrderCode());
        vo.setAmount(source.getTotalOrderAmount());
        vo.setCurrency(source.getCurrency());
        vo.setStatus(source.getOrderStatus());
        vo.setDate(format(source.getOrderDate()));
        return vo;
    }

    private String recordTypeName(Integer recordType) {
        if (recordType == null) {
            return null;
        }
        return switch (recordType) {
            case 1 -> "邮件";
            case 2 -> "联系记录";
            case 3 -> "指导建议";
            case 4 -> "线索跟进";
            default -> String.valueOf(recordType);
        };
    }

    private String chargeNames(List<CrmChargeUserVo> chargeUsers) {
        if (CollUtil.isEmpty(chargeUsers)) {
            return null;
        }
        return chargeUsers.stream().map(CrmChargeUserVo::getRealName).filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.joining(","));
    }

    private String format(Date date) {
        return date == null ? null : DateUtil.formatDateTime(date);
    }
}
