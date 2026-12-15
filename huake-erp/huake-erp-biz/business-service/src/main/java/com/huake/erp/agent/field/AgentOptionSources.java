package com.huake.erp.agent.field;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpCategoryService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.req.BpCategoryVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.CategoryVisibleStateEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownInfoListVo;
import com.huake.erp.model.system.dto.SysGeographicalMatchDto;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.req.SysBrandReqVo;
import com.huake.erp.model.system.vo.req.SysHsCodeReqVo;
import com.huake.erp.model.system.vo.req.SysMeteringUnitReqVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.service.ProductCategoryService;
import com.huake.erp.product.service.ProductMainIndustryService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysBrandService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.system.service.SysHsCodeService;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.req.SysUserReqVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 字段取值来源：与网页下拉框同源（系统字典、辅助资料、基础资料、国家地区、业务资料、档案）
 *
 * <p>每次调用实时查询（各服务自带缓存），不在本类缓存，避免跨组织串数据。</p>
 *
 * @author kian
 * @since 2026-10-30
 */
@Component
@RequiredArgsConstructor
public class AgentOptionSources {

    /** 附加信息键：编码（基础资料编码、联系方式代码、员工工号、仓库/供货商编号），可用于匹配 */
    public static final String EXTRA_CODE = "code";

    /** 附加信息键：分类完整路径（如 灯具/LED），可用于匹配同名分类 */
    public static final String EXTRA_PATH = "path";

    /** 附加信息键：国家所属地理区域 */
    public static final String EXTRA_REGION_ID = "regionId";
    public static final String EXTRA_REGION_NAME = "regionName";
    public static final String EXTRA_REGION_NAME_EN = "regionNameEn";

    /** 附加信息键：客户来源类别 */
    public static final String EXTRA_SOURCE_CATEGORY = "sourceCategory";

    /** 附加信息键：计量单位符号 */
    public static final String EXTRA_SYMBOL = "symbol";

    /** 附加信息键：海关编码带出的海关名称、计量单位、税率 */
    public static final String EXTRA_HS_CN_NAME = "hsCnName";
    public static final String EXTRA_HS_EN_NAME = "hsEnName";
    public static final String EXTRA_HS_UNIT = "customsUnitName";
    public static final String EXTRA_HS_TAX_REFUND = "taxRefundRate";
    public static final String EXTRA_HS_VAT = "valueAddedTax";

    /** 可参与匹配的附加信息 */
    private static final List<String> MATCH_EXTRAS = List.of(EXTRA_CODE, EXTRA_PATH);

    /** 启用状态：字典为字符串，其他资料为数字 */
    private static final String DICT_ENABLED = "0";
    private static final int ENABLED = 0;

    private static final String AUX_CUSTOMER_SOURCE = "CustomerSource";

    private static final int SUPPLIER_OPTION_LIMIT = 200;

    private static final int PATH_DEPTH_LIMIT = 10;

    private final SysDictTypeService sysDictTypeService;
    private final SysAuxiliaryService sysAuxiliaryService;
    private final SysBaseDataService sysBaseDataService;
    private final SysGeographicalAreaService areaService;
    private final SysUserService sysUserService;
    private final ProductCategoryService productCategoryService;
    private final BpCategoryService bpCategoryService;
    private final ProductMainIndustryService industryService;
    private final SysMeteringUnitService meteringUnitService;
    private final SysBrandService brandService;
    private final SysHsCodeService hsCodeService;
    private final SysWarehouseService warehouseService;
    private final BpSupplierArchivesService supplierArchivesService;

    /** 固定选项（网页写死的下拉，如性别），参数为 取值, 名称, 取值, 名称... */
    public AgentOptionSource fixed(String name, String... valueLabelPairs) {
        List<AgentOption> list = pairs(valueLabelPairs);
        return simple(name, () -> list);
    }

    /** 星级 1～5 */
    public AgentOptionSource stars(String name) {
        return fixed(name, "1", "1星", "2", "2星", "3", "3星", "4", "4星", "5", "5星");
    }

    /**
     * 系统字典（网页 useDict）
     *
     * @param name                 来源名称
     * @param dictType             字典类型
     * @param extraValueLabelPairs 网页在字典之后追加的固定选项（如付款条件的「自定义」）
     * @return 来源
     */
    public AgentOptionSource sysDict(String name, String dictType, String... extraValueLabelPairs) {
        return simple(name, () -> {
            List<AgentOption> list = new ArrayList<>();
            BaseResult<List<SysDictData>> result = sysDictTypeService.selectDictDataByType(dictType);
            if (result != null && result.isSuccess()) {
                CollUtil.emptyIfNull(result.getData()).stream().filter(d -> Objects.equals(DICT_ENABLED, d.getStatus()))
                        .map(d -> new AgentOption(d.getDictValue(), d.getDictLabel(), null)).forEach(list::add);
            }
            list.addAll(pairs(extraValueLabelPairs));
            return list;
        });
    }

    /** 辅助资料（网页 getAssistTypeAPI，/auxiliary/list） */
    public AgentOptionSource auxiliary(String name, String auxiliaryType) {
        return simple(name, () -> auxiliaryList(auxiliaryType).stream()
                .map(a -> new AgentOption(a.getId(), a.getCnName(), a.getEnName()).extra(EXTRA_CODE, a.getContactTypeCode()))
                .toList());
    }

    /** 客户来源（辅助资料 CustomerSource），名称与网页一致为「来源名称-来源方式」 */
    public AgentOptionSource customerSources() {
        return simple("辅助资料-客户来源", () -> auxiliaryList(AUX_CUSTOMER_SOURCE).stream()
                .map(a -> new AgentOption(a.getId(), a.getSourceName() + "-" + a.getSourceWay(), null)
                        .extra(EXTRA_SOURCE_CATEGORY, a.getSourceCategory()))
                .toList());
    }

    /** 基础资料（网页 getAuxiliaryTypeAPI，/baseData/list） */
    public AgentOptionSource baseData(String name, String baseDataType) {
        return simple(name, () -> {
            SysBaseDataReqVo reqVo = new SysBaseDataReqVo();
            reqVo.setBaseDataType(baseDataType);
            reqVo.setStatus(ENABLED);
            return dataOf(sysBaseDataService.getBaseDataList(reqVo)).stream()
                    .map(b -> new AgentOption(b.getBaseDataId(), b.getCnName(), b.getEnName()).extra(EXTRA_CODE, b.getBaseDataCode()))
                    .toList();
        });
    }

    /** 国家：按中文名、全称、英文名、代码匹配（同网页国家匹配），同时带出地理区域 */
    public AgentOptionSource country() {
        return new AgentOptionSource() {
            @Override
            public String name() {
                return "国家地区";
            }

            @Override
            public List<AgentOption> options(Map<String, AgentFieldValue> resolved) {
                Map<Long, DownInfoListVo> continents = areaService.getAllContinents().stream()
                        .collect(Collectors.toMap(DownInfoListVo::getId, Function.identity(), (a, b) -> a));
                return areaService.allCountry().stream()
                        .map(c -> withRegion(new AgentOption(c.getId(), c.getCname(), c.getName()),
                                c.getContinentId() == null ? null : continents.get(c.getContinentId().longValue())))
                        .toList();
            }

            @Override
            public AgentOption match(String raw, Map<String, AgentFieldValue> resolved) {
                if (NumberUtil.isLong(raw)) {
                    return AgentOptionMatcher.exact(raw, options(resolved));
                }
                SysGeographicalMatchDto dto = areaService.matchCountryByName(raw);
                if (dto == null || dto.getCountryId() == null) {
                    return null;
                }
                return AgentOptionMatcher.exact(String.valueOf(dto.getCountryId()), options(resolved));
            }
        };
    }

    /** 省州：依赖国家 */
    public AgentOptionSource province(String countryKey) {
        return new AgentOptionSource() {
            @Override
            public String name() {
                return "国家地区-省州";
            }

            @Override
            public List<AgentOption> options(Map<String, AgentFieldValue> resolved) {
                Long countryId = longOf(resolved, countryKey);
                if (countryId == null) {
                    return List.of();
                }
                return areaService.allProvince().stream().filter(p -> Objects.equals(p.getCountryId(), countryId))
                        .map(p -> new AgentOption(p.getId(), p.getCname(), p.getName())).toList();
            }

            @Override
            public AgentOption match(String raw, Map<String, AgentFieldValue> resolved) {
                Long countryId = longOf(resolved, countryKey);
                if (countryId == null || NumberUtil.isLong(raw)) {
                    return AgentOptionMatcher.exact(raw, options(resolved));
                }
                SysGeographicalMatchDto dto = areaService.matchProvinceByName(raw, countryId);
                return dto == null || dto.getProvinceId() == null ? null
                        : AgentOptionMatcher.exact(String.valueOf(dto.getProvinceId()), options(resolved));
            }
        };
    }

    /** 城市：依赖省州 */
    public AgentOptionSource city(String provinceKey, String countryKey) {
        return new AgentOptionSource() {
            @Override
            public String name() {
                return "国家地区-城市";
            }

            @Override
            public List<AgentOption> options(Map<String, AgentFieldValue> resolved) {
                Long provinceId = longOf(resolved, provinceKey);
                if (provinceId == null) {
                    return List.of();
                }
                return areaService.allCity().stream().filter(c -> Objects.equals(c.getStateId(), provinceId))
                        .map(c -> new AgentOption(c.getId(), c.getCname(), c.getName())).toList();
            }

            @Override
            public AgentOption match(String raw, Map<String, AgentFieldValue> resolved) {
                Long provinceId = longOf(resolved, provinceKey);
                if (provinceId == null || NumberUtil.isLong(raw)) {
                    return AgentOptionMatcher.exact(raw, options(resolved));
                }
                SysGeographicalMatchDto dto = areaService.matchCityByName(raw, provinceId, longOf(resolved, countryKey));
                return dto == null || dto.getCityId() == null ? null
                        : AgentOptionMatcher.exact(String.valueOf(dto.getCityId()), options(resolved));
            }
        };
    }

    /** 本组织启用的员工（分管人等），可按姓名、英文名、工号匹配 */
    public AgentOptionSource users(String name) {
        return simple(name, () -> {
            SysUserReqVo reqVo = new SysUserReqVo();
            reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            reqVo.setUserStatus(ENABLED);
            return dataOf(sysUserService.getUserList(reqVo)).stream()
                    .map(u -> new AgentOption(u.getUserId(), u.getRealName(), u.getUserEnName()).extra(EXTRA_CODE, u.getUserNo()))
                    .toList();
        });
    }

    /** 产品分类（本人有权限的分类，口径同网页产品档案：含「未分组」），同名分类可按完整路径区分 */
    public AgentOptionSource productCategories() {
        return simple("产品分类", () -> {
            List<ProductCategory> all = dataOf(productCategoryService.getProductCategoryTree(CategoryVisibleStateEnum.OTHER_CONDITIONS.getCode()));
            Map<Long, ProductCategory> byId = all.stream().collect(Collectors.toMap(ProductCategory::getCategoryId, Function.identity(), (a, b) -> a));
            return all.stream().map(c -> new AgentOption(c.getCategoryId(), c.getCategoryCnName(), c.getCategoryEnName())
                    .extra(EXTRA_PATH, categoryPath(c, byId))).toList();
        });
    }

    /**
     * 业务伙伴分类（树形展开）
     *
     * @param name    来源名称
     * @param objType 伙伴类型（BusinessPartnerEnum：0 供货商）
     * @return 来源
     */
    public AgentOptionSource bpCategories(String name, Integer objType) {
        return simple(name, () -> {
            BpCategoryVo vo = new BpCategoryVo();
            vo.setObjType(objType);
            List<AgentOption> list = new ArrayList<>();
            flattenBp(dataOf(bpCategoryService.findAll(vo)), list);
            return list;
        });
    }

    /** 主营行业（产品管理 → 主营行业） */
    public AgentOptionSource industries() {
        return simple("主营行业", () -> dataOf(industryService.industries()).stream()
                .map(i -> new AgentOption(i.getIndustryId(), i.getName(), null)).toList());
    }

    /**
     * 计量单位（业务资料 → 计量单位）
     *
     * @param name      来源名称
     * @param unitTypes 单位类型（0 尺寸、1 重量、5 体积、7 包装等），不传为全部
     * @return 来源
     */
    public AgentOptionSource meteringUnits(String name, Integer... unitTypes) {
        return simple(name, () -> {
            SysMeteringUnitReqVo reqVo = new SysMeteringUnitReqVo();
            reqVo.setUnitStatus(ENABLED);
            reqVo.setUnitTypeValues(unitTypes.length == 0 ? null : Arrays.asList(unitTypes));
            return dataOf(meteringUnitService.listPullDown(reqVo)).stream()
                    .map(u -> new AgentOption(u.getUnitId(), u.getUnitNameCn(), u.getUnitNameEn()).extra(EXTRA_SYMBOL, u.getUnitSymbol()))
                    .toList();
        });
    }

    /** 品牌（业务资料 → 品牌信息） */
    public AgentOptionSource brands() {
        return simple("品牌信息", () -> {
            SysBrandReqVo reqVo = new SysBrandReqVo();
            reqVo.setIsEnabled(ENABLED);
            return dataOf(brandService.getBrandList(reqVo)).stream()
                    .map(b -> new AgentOption(b.getBrandId(), b.getBrandNameCn(), b.getBrandNameEn())).toList();
        });
    }

    /** 海关编码（公共资料 → 海关编码），按编码精确匹配，附带海关名称、计量单位与税率 */
    public AgentOptionSource hsCodes() {
        return simple("海关编码", () -> {
            SysHsCodeReqVo reqVo = new SysHsCodeReqVo();
            reqVo.setHsStatus(ENABLED);
            return CollUtil.emptyIfNull(hsCodeService.queryNormalList(reqVo)).stream()
                    .map(h -> new AgentOption(h.getHsId(), h.getHsCode(), h.getHsCnName())
                            .extra(EXTRA_HS_CN_NAME, h.getHsCnName()).extra(EXTRA_HS_EN_NAME, h.getHsEnName())
                            .extra(EXTRA_HS_UNIT, h.getCustomsUnitName())
                            .extra(EXTRA_HS_TAX_REFUND, h.getExportTaxRebateRate()).extra(EXTRA_HS_VAT, h.getHsValueAddedTax()))
                    .toList();
        });
    }

    /** 仓库（启用仓位管理且启用的仓库，不含工厂直发，同网页产品档案默认仓库下拉） */
    public AgentOptionSource warehouses() {
        return simple("仓库", () -> dataOf(warehouseService.externalOrderAll(null, Boolean.TRUE)).stream()
                .map(w -> new AgentOption(w.getWarehouseId(), w.getWarehouseName(), null).extra(EXTRA_CODE, w.getWarehouseCode()))
                .toList());
    }

    /** 本组织启用的供货商档案，按名称或编号精确匹配（可选值只列最近的若干个） */
    public AgentOptionSource suppliers() {
        return new AgentOptionSource() {
            @Override
            public String name() {
                return "供货商档案";
            }

            @Override
            public List<AgentOption> options(Map<String, AgentFieldValue> resolved) {
                return supplierArchivesService.list(supplierQuery().orderByDesc(BpSupplierArchivesBase::getSupplierId)
                        .last("limit " + SUPPLIER_OPTION_LIMIT)).stream().map(AgentOptionSources::supplierOption).toList();
            }

            @Override
            public AgentOption match(String raw, Map<String, AgentFieldValue> resolved) {
                List<AgentOption> hits = supplierArchivesService.list(supplierQuery().and(w -> w.eq(BpSupplierArchivesBase::getSupplierName, raw)
                        .or().eq(BpSupplierArchivesBase::getSupplierCode, raw))).stream().map(AgentOptionSources::supplierOption).toList();
                return hits.size() == 1 ? hits.get(0) : null;
            }
        };
    }

    /**
     * 自定义加载的来源（如某客户的联系人），按取值、名称精确匹配
     *
     * @param name   来源名称
     * @param loader 已解析字段 → 可选值
     * @return 来源
     */
    public static AgentOptionSource of(String name, Function<Map<String, AgentFieldValue>, List<AgentOption>> loader) {
        return new AgentOptionSource() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public List<AgentOption> options(Map<String, AgentFieldValue> resolved) {
                return loader.apply(resolved);
            }
        };
    }

    private List<SysAuxiliaryPageVo> auxiliaryList(String auxiliaryType) {
        SysAuxiliaryReqVo reqVo = new SysAuxiliaryReqVo();
        reqVo.setAuxiliaryType(auxiliaryType);
        reqVo.setStatus(ENABLED);
        return CollUtil.emptyIfNull(sysAuxiliaryService.getAuxiliaryList(reqVo));
    }

    private LambdaQueryWrapper<BpSupplierArchivesBase> supplierQuery() {
        return new LambdaQueryWrapper<BpSupplierArchivesBase>()
                .eq(BpSupplierArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(BpSupplierArchivesBase::getStatus, ENABLED);
    }

    private static AgentOption supplierOption(BpSupplierArchivesBase s) {
        return new AgentOption(s.getSupplierId(), s.getSupplierName(), null).extra(EXTRA_CODE, s.getSupplierCode());
    }

    private static void flattenBp(List<BpCategory> categories, List<AgentOption> list) {
        for (BpCategory c : categories) {
            list.add(new AgentOption(c.getCategoryId(), c.getCategoryName(), null));
            if (CollUtil.isNotEmpty(c.getChildren())) {
                flattenBp(c.getChildren(), list);
            }
        }
    }

    /** 分类完整路径：上级/…/本级 */
    private static String categoryPath(ProductCategory category, Map<Long, ProductCategory> byId) {
        LinkedList<String> parts = new LinkedList<>();
        ProductCategory current = category;
        for (int depth = 0; current != null && depth < PATH_DEPTH_LIMIT; depth++) {
            parts.addFirst(current.getCategoryCnName());
            current = byId.get(current.getParentId());
        }
        return String.join("/", parts);
    }

    /** 国家附带所属地理区域（大洲），网页选国家后自动带出 */
    private static AgentOption withRegion(AgentOption option, DownInfoListVo continent) {
        if (continent == null) {
            return option;
        }
        return option.extra(EXTRA_REGION_ID, continent.getId()).extra(EXTRA_REGION_NAME, continent.getValue())
                .extra(EXTRA_REGION_NAME_EN, continent.getEnName());
    }

    private static Long longOf(Map<String, AgentFieldValue> resolved, String key) {
        AgentFieldValue v = resolved.get(key);
        return v == null ? null : v.longValue();
    }

    private static <T> List<T> dataOf(BaseResult<List<T>> result) {
        return result == null || !result.isSuccess() ? List.of() : CollUtil.emptyIfNull(result.getData());
    }

    private static List<AgentOption> pairs(String... valueLabelPairs) {
        List<AgentOption> list = new ArrayList<>();
        for (int i = 0; i + 1 < valueLabelPairs.length; i += 2) {
            list.add(new AgentOption(valueLabelPairs[i], valueLabelPairs[i + 1], null));
        }
        return list;
    }

    /** 列表型来源：按取值、名称精确匹配，再按编码或路径精确匹配 */
    private static AgentOptionSource simple(String name, Supplier<List<AgentOption>> loader) {
        return new AgentOptionSource() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public List<AgentOption> options(Map<String, AgentFieldValue> resolved) {
                return loader.get();
            }

            @Override
            public AgentOption match(String raw, Map<String, AgentFieldValue> resolved) {
                List<AgentOption> all = loader.get();
                AgentOption hit = AgentOptionMatcher.exact(raw, all);
                if (hit != null) {
                    return hit;
                }
                String key = AgentOptionMatcher.normalize(raw);
                List<AgentOption> byExtra = all.stream().filter(o -> MATCH_EXTRAS.stream()
                        .anyMatch(k -> key.equals(AgentOptionMatcher.normalize(o.extraText(k))))).toList();
                return byExtra.size() == 1 ? byExtra.get(0) : null;
            }
        };
    }
}
