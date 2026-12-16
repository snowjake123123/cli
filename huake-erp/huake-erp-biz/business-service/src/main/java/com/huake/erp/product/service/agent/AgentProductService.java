package com.huake.erp.product.service.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.agent.field.AgentFieldEngine;
import com.huake.erp.agent.field.AgentFieldResult;
import com.huake.erp.agent.field.AgentFieldSet;
import com.huake.erp.agent.field.AgentProductFieldSets;
import com.huake.erp.common.config.agent.AgentPageUtil;
import com.huake.erp.common.config.agent.AgentPermissionUtil;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.service.CommonCheckService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.agent.desens.AgentSensitiveValue;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import com.huake.erp.model.base.vo.agent.AgentPreviewData;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.ProductCategoryService;
import com.huake.erp.product.vo.agent.AgentProductCreateReqVo;
import com.huake.erp.product.vo.agent.AgentProductDetailRespVo;
import com.huake.erp.product.vo.agent.AgentProductListRespVo;
import com.huake.erp.product.vo.agent.AgentProductPageReqVo;
import com.huake.erp.product.vo.agent.AgentProductSupplierRespVo;
import com.huake.erp.product.vo.req.PdSupplierReqVo;
import com.huake.erp.product.vo.req.PdSupplierSelVo;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.product.vo.resp.ProductInfoDetailRespVo;
import com.huake.erp.product.vo.resp.ProductInfoRespVo;
import com.huake.erp.product.vo.resp.ProductInfoSpuRespVo;
import com.huake.erp.product.vo.resp.ProductPageRespVo;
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
 * AI Agent 产品域服务
 *
 * <p>当前产品模型中的 “SKU”（PdInfoSku）是产品 × 供货商的货源关系，对外统一称“货源”；
 * 产品多规格上线后新增规格 SKU 接口，不改动本服务已有契约。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Service
public class AgentProductService {

    /** 详情展示货源上限 */
    private static final int DETAIL_SUPPLIER_LIMIT = 10;

    /** 产品详情“货源”页签权限码 */
    private static final String PERM_PRODUCT_SKU = "product:base:sku";

    /** 长文本截断长度 */
    private static final int REMARK_LIMIT = 500;

    /** 同名产品提醒条数 */
    private static final int SIMILAR_LIMIT = 5;

    /** 货源启用 */
    private static final int SKU_ENABLED = 0;

    @Resource
    private PdInfoSpuService pdInfoSpuService;

    @Resource
    private PdInfoSkuService pdInfoSkuService;

    @Resource
    private ProductCategoryService productCategoryService;

    @Resource
    private CommonCheckService commonCheckService;

    @Resource
    private AgentFieldEngine fieldEngine;

    @Resource
    private AgentProductFieldSets productFieldSets;

    @Resource
    private AgentProductFieldMapper productFieldMapper;

    /**
     * 产品分页（沿用 ERP 产品列表的分类授权范围）
     *
     * @param reqVo 条件
     * @return 分页
     */
    public BaseResult<AgentPageRespVo<AgentProductListRespVo>> page(AgentProductPageReqVo reqVo) {
        AgentPageUtil.clamp(reqVo);
        ProductPageSelVo selVo = new ProductPageSelVo();
        selVo.setPageNum(reqVo.getPageNum());
        selVo.setPageSize(reqVo.getPageSize());
        selVo.setKeyword(reqVo.getKeyword());
        selVo.setCategoryId(reqVo.getCategoryId());
        BaseResult<Page<ProductPageRespVo>> result = pdInfoSpuService.pageProduct(selVo);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        Page<ProductPageRespVo> page = result.getData();
        List<AgentProductListRespVo> list = page.getRecords().stream().map(this::toListVo).collect(Collectors.toList());
        return BaseResult.ofSuccess(AgentPageRespVo.of(list, reqVo.getPageNum(), reqVo.getPageSize(), page.getTotal()));
    }

    /**
     * 产品详情（含货源前 10 条）
     *
     * @param pdId 产品 ID
     * @return 详情
     */
    public BaseResult<AgentProductDetailRespVo> detail(Long pdId) {
        if (!isVisible(pdId)) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        BaseResult<ProductInfoRespVo> result = pdInfoSpuService.getProductById(pdId);
        if (!result.isSuccess() || result.getData() == null || result.getData().getBase() == null) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        AgentProductDetailRespVo vo = toDetailVo(result.getData());
        // 货源页签需要 product:base:sku，与网页产品详情一致
        if (AgentPermissionUtil.has(PERM_PRODUCT_SKU)) {
            List<AgentProductSupplierRespVo> suppliers = suppliers(pdId);
            vo.setSupplierCount(suppliers.size());
            vo.setSuppliers(suppliers.stream().limit(DETAIL_SUPPLIER_LIMIT).collect(Collectors.toList()));
        }
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, vo.getPdCnName());
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 产品货源
     *
     * @param pdId 产品 ID
     * @return 货源
     */
    public BaseResult<List<AgentProductSupplierRespVo>> supplierList(Long pdId) {
        ProductPageRespVo product = visibleProduct(pdId);
        if (product == null) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, product.getPdCnName());
        return BaseResult.ofSuccess(suppliers(pdId));
    }

    /**
     * 新建产品预览：按网页产品档案新增页面校验必填（含本组织字段配置）、匹配字典与档案、带出默认值；
     * 中文名、型号、中英文规格都相同视为重复（同网页保存时的重复判定），名称相同的给出提醒
     *
     * @param reqVo 入参
     * @return 预览
     */
    public BaseResult<AgentPreviewData> previewCreate(AgentProductCreateReqVo reqVo) {
        AgentFieldSet set = productFieldSet();
        AgentFieldResult fields = evaluate(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        BaseResult<AgentPreviewData> duplicate = duplicateOf(fields);
        if (duplicate != null) {
            return duplicate;
        }
        String name = fields.text("pdCnName");
        AgentPreviewData data = new AgentPreviewData();
        // GGXM-7458 RQ-09：预览目标名与警告先清洗，避免名称/规格混入的电话、邮箱、地址外泄
        data.setTargetName(AgentSensitiveValue.cleanText(name));
        fields.fillPreview(data);
        AgentProductPageReqVo similarReq = new AgentProductPageReqVo();
        similarReq.setKeyword(name);
        similarReq.setPageSize(SIMILAR_LIMIT);
        BaseResult<AgentPageRespVo<AgentProductListRespVo>> similar = page(similarReq);
        if (similar.isSuccess()) {
            similar.getData().getList().stream().filter(item -> name.equals(item.getPdCnName())).forEach(item -> data.warn(CharSequenceUtil.format(
                    "已有同名产品：{}（编号 {}，规格 {}，型号 {}）",
                    AgentSensitiveValue.cleanText(item.getPdCnName()), AgentSensitiveValue.cleanText(item.getPdCode()),
                    AgentSensitiveValue.cleanText(item.getSpecsCnName()), AgentSensitiveValue.cleanText(item.getPdCnModel()))));
        }
        return BaseResult.ofSuccess(data);
    }

    /**
     * 新建产品：执行前按同一口径复核字段，组装与网页一致的数据后调用 ERP 产品新增
     *
     * @param reqVo 入参
     * @return 新产品 ID、编号、名称
     */
    public BaseResult<Object> create(AgentProductCreateReqVo reqVo) {
        AgentFieldSet set = productFieldSet();
        AgentFieldResult fields = evaluate(set, reqVo);
        if (!fields.ok()) {
            return fieldEngine.fail(set, fields);
        }
        BaseResult<Object> duplicate = duplicateOf(fields);
        if (duplicate != null) {
            return duplicate;
        }
        BaseResult<Object> result = pdInfoSpuService.insert(productFieldMapper.toProduct(fields));
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, AgentSensitiveValue.cleanText(fields.text("pdCnName")));
        if (!result.isSuccess() || !(result.getData() instanceof PdInfoSpu spu)) {
            // 预览与确认之间被他人建档时，返回与预览相同的重复说明
            BaseResult<Object> again = duplicateOf(fields);
            return again != null ? again : BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_ID, spu.getPdId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pdId", spu.getPdId());
        data.put("pdCode", spu.getPdCode());
        // GGXM-7458 RQ-09：创建成功结果中的产品名称同样先清洗再返回
        data.put("pdCnName", AgentSensitiveValue.cleanText(spu.getPdCnName()));
        return BaseResult.ofSuccess(data);
    }

    /**
     * 新建产品字段清单：按系统参数「产品档案引用必填校验」决定字段配置必录是否生效，默认分类为本组织「未分组」
     */
    public AgentFieldSet productFieldSet() {
        BaseResult<Boolean> setting = commonCheckService.getPdReferenceSetting();
        boolean referenceCheck = setting != null && Boolean.TRUE.equals(setting.getData());
        return productFieldSets.productCreate(referenceCheck, this::defaultCategoryName);
    }

    private AgentFieldResult evaluate(AgentFieldSet set, AgentProductCreateReqVo reqVo) {
        AgentFieldResult fields = fieldEngine.evaluate(set, productFieldMapper.input(reqVo));
        productFieldMapper.check(fields);
        return fields;
    }

    /**
     * 中文名、型号、中英文规格都相同即为重复（任一为空不判定，同 ERP）
     *
     * @return 重复时的失败结果；不重复返回 null
     */
    private <T> BaseResult<T> duplicateOf(AgentFieldResult fields) {
        PdSupplierSelVo selVo = new PdSupplierSelVo();
        selVo.setPdCnName(fields.text("pdCnName"));
        selVo.setPdCnModel(fields.text("pdCnModel"));
        selVo.setSpecsCnName(fields.text("specsCnName"));
        selVo.setSpecsEnName(fields.text("specsEnName"));
        if (CharSequenceUtil.hasBlank(selVo.getPdCnName(), selVo.getPdCnModel(), selVo.getSpecsCnName(), selVo.getSpecsEnName())) {
            return null;
        }
        List<PdInfoSpu> exists = pdInfoSpuService.getBaseMapper().selectProductByPdSupplierSelVo(selVo);
        if (CollUtil.isEmpty(exists)) {
            return null;
        }
        PdInfoSpu exist = exists.get(0);
        return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, CharSequenceUtil.format(
                "产品已存在（中文名、型号、中英文规格都相同）：{}（编号 {}，ID {}），不要重复建档，可直接查看该产品",
                AgentSensitiveValue.cleanText(exist.getPdCnName()),
                AgentSensitiveValue.cleanText(exist.getPdCode()), exist.getPdId()));
    }

    /**
     * 本组织产品分类中系统初始化的「未分组」
     */
    private String defaultCategoryName() {
        return productCategoryService.list(new LambdaQueryWrapper<ProductCategory>()
                        .eq(ProductCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                        .eq(ProductCategory::getInitData, Boolean.TRUE))
                .stream().map(ProductCategory::getCategoryCnName).findFirst().orElse(null);
    }

    /**
     * 产品是否在当前用户的产品列表授权范围内
     *
     * @param pdId 产品 ID
     * @return 是否可见
     */
    private boolean isVisible(Long pdId) {
        return visibleProduct(pdId) != null;
    }

    private ProductPageRespVo visibleProduct(Long pdId) {
        if (pdId == null || pdId <= 0) {
            return null;
        }
        ProductPageSelVo selVo = new ProductPageSelVo();
        selVo.setPageNum(1);
        selVo.setPageSize(1);
        selVo.setPdIds(Collections.singletonList(pdId));
        selVo.setProductIds(Collections.singletonList(pdId));
        BaseResult<Page<ProductPageRespVo>> result = pdInfoSpuService.pageProduct(selVo);
        if (!result.isSuccess() || result.getData() == null) {
            return null;
        }
        return result.getData().getRecords().stream().filter(item -> Objects.equals(item.getPdId(), pdId)).findFirst().orElse(null);
    }

    private List<AgentProductSupplierRespVo> suppliers(Long pdId) {
        PdSupplierReqVo reqVo = new PdSupplierReqVo();
        reqVo.setPdId(pdId);
        // 只取货源对应关系，不走 getPdSkuList（其会远程查询 WMS 库存引用，Agent 不需要）
        List<PdSkuPageVo> skuList = pdInfoSkuService.listPdSupplierList(reqVo);
        return CollUtil.emptyIfNull(skuList).stream().map(item -> {
            AgentProductSupplierRespVo vo = new AgentProductSupplierRespVo();
            vo.setSkuPdId(item.getSkuPdId());
            vo.setSkuPdCode(item.getSkuPdCode());
            vo.setSupplierId(item.getSupplierId());
            vo.setSupplierName(item.getSupplierName());
            vo.setSupplierTypeName(item.getSupplierTypeName());
            vo.setManufacturerNo(item.getManufacturerNo());
            vo.setProductionCycle(item.getProductionCycle());
            vo.setSupplyGrade(item.getSupplyGrade());
            vo.setReplenishSpecs(item.getReplenishSpecs());
            vo.setEnabled(Objects.equals(item.getIsEnabled(), SKU_ENABLED));
            return vo;
        }).collect(Collectors.toList());
    }

    private AgentProductListRespVo toListVo(ProductPageRespVo source) {
        AgentProductListRespVo vo = new AgentProductListRespVo();
        vo.setPdId(source.getPdId());
        vo.setPdCode(source.getPdCode());
        vo.setPdCnName(source.getPdCnName());
        vo.setPdEnName(source.getPdEnName());
        vo.setSpecsCnName(source.getSpecsCnName());
        vo.setPdCnModel(source.getPdCnModel());
        vo.setMeterUnitName(source.getMeterUnitName());
        vo.setCategoryNames(CollUtil.emptyIfNull(source.getCategorys()).stream().map(ProductCategory::getCategoryCnName)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining(",")));
        vo.setCreateTime(format(source.getCreateTime()));
        return vo;
    }

    private AgentProductDetailRespVo toDetailVo(ProductInfoRespVo source) {
        AgentProductDetailRespVo vo = new AgentProductDetailRespVo();
        ProductInfoSpuRespVo base = source.getBase();
        vo.setPdId(base.getPdId());
        vo.setPdCode(base.getPdCode());
        vo.setPdCnName(base.getPdCnName());
        vo.setPdEnName(base.getPdEnName());
        vo.setSpecsCnName(base.getSpecsCnName());
        vo.setSpecsEnName(base.getSpecsEnName());
        vo.setPdCnModel(base.getPdCnModel());
        vo.setPdEnModel(base.getPdEnModel());
        vo.setCategoryName(base.getCategoryName());
        vo.setBrandName(base.getBrandNameCn());
        vo.setMeterUnitName(base.getMeterUnitName());
        // GGXM-7458 D-04：备注先脱敏再截断
        vo.setRemarks(CharSequenceUtil.subPre(AgentSensitiveValue.cleanText(base.getRemarks()), REMARK_LIMIT));
        vo.setCreateName(base.getCreateName());
        vo.setCreateTime(format(base.getCreateTime()));
        ProductInfoDetailRespVo detail = source.getDetail();
        if (detail != null) {
            vo.setCustomsCode(detail.getCustomsCode());
            vo.setCustomsCnName(detail.getCustomsCnName());
            vo.setPlaceOrigin(CharSequenceUtil.blankToDefault(detail.getCountryName(), detail.getPlaceOrigin()));
            if (CharSequenceUtil.isNotBlank(detail.getMeterUnitName())) {
                vo.setMeterUnitName(detail.getMeterUnitName());
            }
        }
        return vo;
    }

    private String format(Date date) {
        return date == null ? null : DateUtil.formatDateTime(date);
    }
}
