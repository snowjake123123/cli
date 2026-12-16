package com.huake.erp.bp.service.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.agent.field.AgentBpFieldSets;
import com.huake.erp.agent.field.AgentFieldEngine;
import com.huake.erp.agent.field.AgentFieldResult;
import com.huake.erp.agent.field.AgentFieldSet;
import com.huake.erp.bp.dao.BpSupplierArchivesDetailsMapper;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.bp.service.BpCategoryService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.agent.AgentSupplierContactRespVo;
import com.huake.erp.bp.vo.agent.AgentSupplierCreateReqVo;
import com.huake.erp.bp.vo.agent.AgentSupplierDetailRespVo;
import com.huake.erp.bp.vo.agent.AgentSupplierListRespVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesExtRespVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BusinessPartnerInsertRespVo;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.common.config.agent.AgentPageUtil;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.config.agent.AgentTextUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import com.huake.erp.model.base.agent.desens.AgentSensitiveValue;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import com.huake.erp.model.base.vo.agent.AgentPreviewData;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.system.service.SysContactService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.annotation.Resource;

/**
 * AI Agent 供货商服务
 *
 * <p>既有供货商详情接口只按主键查询，Agent 侧先按供货商列表（数据权限内）校验可见性。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Service
public class AgentSupplierService {

    /** 详情联系人展示上限 */
    private static final int DETAIL_CONTACT_LIMIT = 5;

    /** 供货商分类根节点 */
    private static final Long ROOT_CATEGORY_ID = 0L;

    @Resource
    private BpSupplierArchivesService supplierArchivesService;

    @Resource
    private SysContactService sysContactService;

    @Resource
    private BpCategoryService categoryService;

    @Resource
    private BpSupplierArchivesDetailsMapper supplierArchivesDetailsMapper;

    @Resource
    private AgentFieldEngine fieldEngine;

    @Resource
    private AgentBpFieldSets bpFieldSets;

    @Resource
    private AgentSupplierFieldMapper supplierFieldMapper;

    /**
     * 供货商分页（数据权限内）
     *
     * @param reqVo 条件
     * @return 分页
     */
    public BaseResult<AgentPageRespVo<AgentSupplierListRespVo>> page(AgentPageReqVo reqVo) {
        AgentPageUtil.clamp(reqVo);
        BpSupplierArchivesReqVo selVo = newListReqVo();
        selVo.setPageNum(reqVo.getPageNum());
        selVo.setPageSize(reqVo.getPageSize());
        selVo.setKeyword(reqVo.getKeyword());
        BaseResult<Page<BpSupplierArchivesListPageVo>> result = supplierArchivesService.findList(selVo);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        Page<BpSupplierArchivesListPageVo> page = result.getData();
        List<AgentSupplierListRespVo> list = page.getRecords().stream().map(this::toListVo).collect(Collectors.toList());
        return BaseResult.ofSuccess(AgentPageRespVo.of(list, reqVo.getPageNum(), reqVo.getPageSize(), page.getTotal()));
    }

    /**
     * 供货商详情（联系人最多 5 个）
     *
     * @param supplierId 供货商 ID
     * @return 详情
     */
    public BaseResult<AgentSupplierDetailRespVo> detail(Long supplierId) {
        if (!isVisible(supplierId)) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        BaseResult<BpSupplierArchivesExtRespVo> result = supplierArchivesService.getById(supplierId);
        if (!result.isSuccess() || result.getData() == null) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        AgentSupplierDetailRespVo vo = toDetailVo(result.getData());
        vo.setContacts(contacts(supplierId).stream().limit(DETAIL_CONTACT_LIMIT).collect(Collectors.toList()));
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, vo.getSupplierName());
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 新建供货商预览：按网页新增供货商页面校验必填（含本组织字段配置）、匹配字典、带出默认值；
     * 同名、统一社会信用代码重复直接失败（与 ERP 建档同口径），名称相近的给出提醒
     *
     * @param reqVo 入参
     * @return 预览
     */
    public BaseResult<AgentPreviewData> previewCreate(AgentSupplierCreateReqVo reqVo) {
        AgentFieldSet set = supplierFieldSet();
        AgentFieldResult fields = evaluate(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        BaseResult<AgentPreviewData> duplicate = duplicateOf(fields);
        if (duplicate != null) {
            return duplicate;
        }
        String name = fields.text("supplierName");
        AgentPreviewData data = new AgentPreviewData();
        data.setTargetName(AgentSensitiveValue.cleanText(name));
        fields.fillPreview(data);
        // 疑似重复：名称模糊检索
        AgentPageReqVo similarReq = new AgentPageReqVo();
        similarReq.setKeyword(name);
        similarReq.setPageSize(DETAIL_CONTACT_LIMIT);
        BaseResult<AgentPageRespVo<AgentSupplierListRespVo>> similar = page(similarReq);
        if (similar.isSuccess()) {
            similar.getData().getList().forEach(item -> data.warn(CharSequenceUtil.format("疑似重复：{}（ID {}）",
                    AgentSensitiveValue.cleanText(item.getSupplierName()), item.getSupplierId())));
        }
        return BaseResult.ofSuccess(data);
    }

    /**
     * 新建供货商字段解析：字段引擎 + 网页保存时的联动校验
     */
    private AgentFieldResult evaluate(AgentFieldSet set, AgentSupplierCreateReqVo reqVo) {
        AgentFieldResult fields = fieldEngine.evaluate(set, supplierFieldMapper.input(reqVo));
        supplierFieldMapper.check(fields);
        return fields;
    }

    /**
     * 新建供货商字段清单，默认分类为本组织系统初始化的分类
     */
    public AgentFieldSet supplierFieldSet() {
        return bpFieldSets.supplierCreate(() -> defaultCategoryName(SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 同名、统一社会信用代码精确查重
     *
     * @return 重复时的失败结果；不重复返回 null
     */
    private <T> BaseResult<T> duplicateOf(AgentFieldResult fields) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        String name = fields.text("supplierName");
        long sameName = supplierArchivesService.count(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                .eq(BpSupplierArchivesBase::getSupplierName, name)
                .eq(BpSupplierArchivesBase::getOrgId, orgId));
        if (sameName > 0) {
            return duplicateByName(name);
        }
        String certificatesNo = fields.text("certificatesNo");
        if (CharSequenceUtil.isNotBlank(certificatesNo)) {
            long sameCode = supplierArchivesDetailsMapper.selectCount(new LambdaQueryWrapper<BpSupplierArchivesDetails>()
                    .eq(BpSupplierArchivesDetails::getCertificatesNo, certificatesNo)
                    .eq(BpSupplierArchivesDetails::getOrgId, orgId));
            if (sameCode > 0) {
                return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, CharSequenceUtil.format(
                        "统一社会信用代码「{}」与已有供货商重复；请先检索确认或向管理员确认，不要重复建档",
                        AgentSensitiveValue.clean(certificatesNo, AgentSensitiveType.TAX_NO)));
            }
        }
        return null;
    }

    /**
     * 同名供货商已存在：可见范围内给出 ID，范围外只说明重复不暴露档案
     */
    private <T> BaseResult<T> duplicateByName(String name) {
        AgentPageReqVo searchReq = new AgentPageReqVo();
        searchReq.setKeyword(name);
        searchReq.setPageSize(DETAIL_CONTACT_LIMIT);
        BaseResult<AgentPageRespVo<AgentSupplierListRespVo>> found = page(searchReq);
        AgentSupplierListRespVo existing = !found.isSuccess() ? null : found.getData().getList().stream()
                .filter(item -> name.equals(item.getSupplierName()))
                .findFirst()
                .orElse(null);
        if (existing != null) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, CharSequenceUtil.format(
                    "供货商已存在：{}（编号 {}，ID {}），不要重复建档，可直接查看该供货商",
                    AgentSensitiveValue.cleanText(existing.getSupplierName()),
                    existing.getSupplierCode(), existing.getSupplierId()));
        }
        return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, CharSequenceUtil.format(
                "供货商名称「{}」已存在，但不在你的可见范围（可能由其他同事负责）；请向管理员确认，不要换个写法重复建档",
                AgentSensitiveValue.cleanText(name)));
    }

    /**
     * 新建供货商：执行前按同一口径复核字段，组装与网页一致的数据后调用 ERP 新建
     *
     * @param reqVo 入参
     * @return 新供货商 ID、编号
     */
    public BaseResult<Object> create(AgentSupplierCreateReqVo reqVo) {
        AgentFieldSet set = supplierFieldSet();
        AgentFieldResult fields = evaluate(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        BaseResult<Object> duplicate = duplicateOf(fields);
        if (duplicate != null) {
            return duplicate;
        }
        String name = fields.text("supplierName");
        BaseResult<BusinessPartnerInsertRespVo> result = supplierArchivesService.save(supplierFieldMapper.toInfo(fields));
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, AgentSensitiveValue.cleanText(name));
        if (!result.isSuccess() || result.getData() == null) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_ID, result.getData().getBpId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("supplierId", result.getData().getBpId());
        data.put("supplierCode", result.getData().getBpCode());
        data.put("supplierName", AgentSensitiveValue.cleanText(name));
        return BaseResult.ofSuccess(data);
    }

    /**
     * 供货商是否在当前用户数据权限内
     */
    private boolean isVisible(Long supplierId) {
        if (supplierId == null || supplierId <= 0) {
            return false;
        }
        BpSupplierArchivesReqVo selVo = newListReqVo();
        selVo.setPageNum(1);
        selVo.setPageSize(1);
        selVo.setSupplierIds(Collections.singletonList(supplierId));
        BaseResult<Page<BpSupplierArchivesListPageVo>> result = supplierArchivesService.findList(selVo);
        return result.isSuccess() && result.getData() != null && result.getData().getRecords().stream()
                .anyMatch(item -> Objects.equals(item.getSupplierId(), supplierId));
    }

    private List<AgentSupplierContactRespVo> contacts(Long supplierId) {
        List<SysContactVo> contacts = sysContactService.getContactsByModuleIds(Collections.singletonList(supplierId));
        return CollUtil.emptyIfNull(contacts).stream().map(item -> {
            AgentSupplierContactRespVo vo = new AgentSupplierContactRespVo();
            vo.setContactId(item.getContactId());
            vo.setContactName(item.getContactName());
            vo.setDuty(item.getDuty());
            vo.setCommonMail(item.getCommonMail());
            vo.setContactWays(CollUtil.emptyIfNull(item.getContactTypeList()).stream()
                    .filter(way -> CharSequenceUtil.isNotBlank(way.getValue()))
                    .map(way -> CharSequenceUtil.blankToDefault(way.getContactTypeCode(), way.getAuxName()) + ":" + way.getValue())
                    .collect(Collectors.joining("; ")));
            return vo;
        }).collect(Collectors.toList());
    }

    private AgentSupplierListRespVo toListVo(BpSupplierArchivesListPageVo source) {
        AgentSupplierListRespVo vo = new AgentSupplierListRespVo();
        vo.setSupplierId(source.getSupplierId());
        vo.setSupplierCode(source.getSupplierCode());
        vo.setSupplierName(source.getSupplierName());
        vo.setSupplierShortName(source.getSupplierShortName());
        vo.setSupplierLevel(source.getSupplierLevel());
        vo.setCategoryName(source.getCategoryName());
        vo.setChargeUserName(source.getChargeUserName());
        vo.setMainProduct(AgentTextUtil.joinNonBlank(source.getMainProduct()));
        vo.setSupplierWebsite(source.getSupplierWebsite());
        return vo;
    }

    private AgentSupplierDetailRespVo toDetailVo(BpSupplierArchivesExtRespVo source) {
        AgentSupplierDetailRespVo vo = new AgentSupplierDetailRespVo();
        vo.setSupplierId(source.getSupplierId());
        vo.setSupplierCode(source.getSupplierCode());
        vo.setSupplierName(source.getSupplierName());
        vo.setSupplierShortName(source.getSupplierShortName());
        vo.setSupplierLevel(source.getSupplierLevel());
        vo.setSupplierWebsite(source.getSupplierWebsite());
        vo.setCompanyTypeName(source.getCompanyTypeName());
        vo.setOperateTypeName(source.getOperateTypeName());
        vo.setMainProduct(AgentTextUtil.joinNonBlank(source.getMainProduct()));
        vo.setPaymentTerms(source.getPaymentTerms());
        vo.setCreateName(source.getCreateName());
        vo.setCreateTime(format(source.getCreateTime()));
        vo.setChargeUserNames(CollUtil.emptyIfNull(source.getChargeUserList()).stream().map(BpChargeUserRespVo::getChargeUserName)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining(",")));
        BpSupplierArchivesDetails details = source.getBpSupplierArchivesDetails();
        if (details != null) {
            vo.setCountryName(details.getCountryName());
            vo.setProvinceName(details.getProvinceName());
            vo.setCityName(details.getCityName());
            vo.setBusinessAddress(details.getBusinessAddress());
            vo.setTelephone(details.getTelephone());
            vo.setCertificatesNo(details.getCertificatesNo());
        }
        return vo;
    }

    private String format(Date date) {
        return date == null ? null : DateUtil.formatDateTime(date);
    }

    /**
     * 当前组织系统初始化的供货商分类名称（如「未分组」），作为新建默认分类
     *
     * @param orgId 组织 ID
     * @return 分类名称；未初始化时为 null
     */
    private String defaultCategoryName(Long orgId) {
        return categoryService.list(new LambdaQueryWrapper<BpCategory>()
                        .eq(BpCategory::getOrgId, orgId)
                        .eq(BpCategory::getObjType, BusinessPartnerEnum.SUPPLIER.getValue())
                        .eq(BpCategory::getInitData, Boolean.TRUE))
                .stream().map(BpCategory::getCategoryName).findFirst().orElse(null);
    }

    /**
     * 与 ERP 供货商列表「全部分类」一致的查询条件：根分类 0 且包含子分类
     *
     * @return 查询条件
     */
    private BpSupplierArchivesReqVo newListReqVo() {
        BpSupplierArchivesReqVo selVo = new BpSupplierArchivesReqVo();
        selVo.setCategoryId(ROOT_CATEGORY_ID);
        selVo.setOnlyMySelf(false);
        return selVo;
    }
}
