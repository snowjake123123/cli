package com.huake.erp.product.service.imports;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.util.ImportText;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysMeteringUnit;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.service.ProductCategoryService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBrandService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 产品导入用到的基础资料：品牌（没有的新建）、产品分类（找不到归「导入未分组」）、计量单位、原产国家、产品编码（DES-0005 6.9）。
 *
 * @author kian
 * @since 2026-11-30
 */
@Component
public class PdImportReferences {

    private static final String UNGROUPED = "导入未分组";
    private static final String CATEGORY_SPLIT = "[,，]";

    @Resource
    private SysBrandService sysBrandService;
    @Resource
    private ProductCategoryService productCategoryService;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;
    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    /**
     * 查齐并补建基础资料，须在写库事务里调用（新建品牌、导入未分组分类随导入一起回滚）
     *
     * @param products 要写库的产品
     * @param user     当前用户
     * @param issues   提醒
     * @return 查找表
     */
    public Lookup prepare(List<PdImportProduct> products, SecurityUserInfo user, PdImportIssues issues) {
        Map<String, Long> brands = brands(products, user, issues);
        Map<String, Long> categories = categories(products, user);
        Map<String, String> units = new HashMap<>();
        products.stream().map(p -> p.get(PdImportColumn.METER_UNIT)).filter(Objects::nonNull).forEach(u -> units.put(u, null));
        Map<String, SysMeteringUnit> unitMap = units.isEmpty() ? Map.of() : sysMeteringUnitService.resolveUnitEnNameMap(units);
        List<SysGeographicalCountry> countries = sysGeographicalAreaService.getBaseMapper().allCountry();
        return new Lookup(brands, categories, unitMap, countries, user);
    }

    /**
     * 按编码规则生成产品编码（文件里没填编码的新产品）
     *
     * @param pdId 产品 id
     * @param user 当前用户
     * @return 产品编码
     */
    public String newProductCode(Long pdId, SecurityUserInfo user) {
        return codeRuleBillService.getCodeAndValidRepeatSimple(new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCT_ARCHIVES,
                BizSourceBillTypeEnum.PRODUCT_ARCHIVES, pdId, null, user.getOrgId(), user.getTenantId()));
    }

    /**
     * 品牌按中文名对上本组织已有的品牌，没有的新建（中英文名都用该名称、启用），新建的在结果里列出
     */
    private Map<String, Long> brands(List<PdImportProduct> products, SecurityUserInfo user, PdImportIssues issues) {
        Map<String, Long> byName = new HashMap<>();
        sysBrandService.list(new LambdaQueryWrapper<SysBrand>().eq(SysBrand::getOrgId, user.getOrgId()))
                .forEach(b -> byName.putIfAbsent(ImportText.matchKey(b.getBrandNameCn()), b.getBrandId()));
        Map<String, String> missing = new LinkedHashMap<>();
        products.stream().map(p -> p.get(PdImportColumn.BRAND)).filter(Objects::nonNull)
                .filter(name -> !byName.containsKey(ImportText.matchKey(name)))
                .forEach(name -> missing.putIfAbsent(ImportText.matchKey(name), name));
        if (missing.isEmpty()) {
            return byName;
        }
        List<SysBrand> created = new ArrayList<>();
        missing.forEach((key, name) -> {
            SysBrand brand = new SysBrand();
            brand.setBrandId(IdWorker.getId());
            brand.setOrgId(user.getOrgId());
            brand.setBrandNameCn(name);
            brand.setBrandNameEn(name);
            brand.setIsEnabled(EnableDisableEnum.ENABLE.getValue());
            created.add(brand);
            byName.put(key, brand.getBrandId());
        });
        sysBrandService.saveBatch(created);
        issues.warnGeneral(ImportConstants.PD_IMPORT_BRAND_CREATED, String.join("、", missing.values()));
        return byName;
    }

    /**
     * 文件里出现的分类名 → 分类 id（按名称规范化后对上）
     */
    private Map<String, Long> categories(List<PdImportProduct> products, SecurityUserInfo user) {
        Set<String> names = products.stream().map(p -> p.get(PdImportColumn.CATEGORY)).filter(Objects::nonNull)
                .flatMap(text -> splitCategories(text).stream()).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, Long> result = new HashMap<>();
        if (!names.isEmpty()) {
            productCategoryService.list(new LambdaQueryWrapper<ProductCategory>().in(ProductCategory::getCategoryCnName, names)
                            .eq(ProductCategory::getOrgId, user.getOrgId()))
                    .forEach(c -> result.putIfAbsent(ImportText.matchKey(c.getCategoryCnName()), c.getCategoryId()));
        }
        return result;
    }

    private static List<String> splitCategories(String text) {
        return Arrays.stream(text.split(CATEGORY_SPLIT)).map(String::strip).filter(s -> !s.isEmpty()).toList();
    }

    /**
     * 「导入未分组」分类：没有就建一个
     */
    private Long ungroupedCategoryId(SecurityUserInfo user) {
        ProductCategory ungrouped = productCategoryService.getOne(new LambdaQueryWrapper<ProductCategory>()
                .eq(ProductCategory::getCategoryCnName, UNGROUPED)
                .eq(ProductCategory::getParentId, 0L)
                .eq(ProductCategory::getInitData, Boolean.FALSE)
                .eq(ProductCategory::getOrgId, user.getOrgId())
                .eq(ProductCategory::getTenantId, user.getTenantId()), false);
        if (ungrouped != null) {
            return ungrouped.getCategoryId();
        }
        ungrouped = new ProductCategory();
        ungrouped.setCategoryId(IdWorker.getId());
        ungrouped.setCategoryCnName(UNGROUPED);
        ungrouped.setParentId(0L);
        ungrouped.setInitData(Boolean.FALSE);
        ungrouped.setOrgId(user.getOrgId());
        ungrouped.setTenantId(user.getTenantId());
        productCategoryService.save(ungrouped);
        return ungrouped.getCategoryId();
    }

    /**
     * 基础资料查找表
     */
    public final class Lookup {
        private final Map<String, Long> brands;
        private final Map<String, Long> categories;
        private final Map<String, SysMeteringUnit> units;
        private final List<SysGeographicalCountry> countries;
        private final SecurityUserInfo user;
        private Long ungroupedId;

        private Lookup(Map<String, Long> brands, Map<String, Long> categories, Map<String, SysMeteringUnit> units,
                       List<SysGeographicalCountry> countries, SecurityUserInfo user) {
            this.brands = brands;
            this.categories = categories;
            this.units = units;
            this.countries = countries;
            this.user = user;
        }

        /**
         * 品牌 id
         *
         * @param name 品牌名，空返回 null
         * @return 品牌 id
         */
        public Long brandId(String name) {
            return name == null ? null : brands.get(ImportText.matchKey(name));
        }

        /**
         * 计量单位（自建优先、内置兜底，与页面新增一致）
         *
         * @param name 中文名
         * @return 单位，系统里没有为空
         */
        public Optional<SysMeteringUnit> unit(String name) {
            return Optional.ofNullable(units.get(name));
        }

        /**
         * 原产国家：中文名开头匹配（沿用原导入规则）
         *
         * @param name 国家名，空返回 null
         * @return 国家 id
         */
        public Long countryId(String name) {
            if (name == null) {
                return null;
            }
            return countries.stream().filter(c -> CharSequenceUtil.isNotBlank(c.getCname()) && c.getCname().startsWith(name))
                    .findFirst().map(SysGeographicalCountry::getId).orElse(null);
        }

        /**
         * 产品分类：逗号分隔，找得到的用找到的；不填或一个都找不到归「导入未分组」并提醒。已有产品只在填了分类时调用
         *
         * @param product 产品
         * @param issues  提醒
         * @return 分类 id
         */
        public List<Long> categoryIds(PdImportProduct product, PdImportIssues issues) {
            String text = product.get(PdImportColumn.CATEGORY);
            if (text == null) {
                issues.warn(product.getFirstRow(), ImportConstants.PRODUCT_CATEGORY_EMPTY_UNGROUPED);
                return List.of(ungrouped());
            }
            List<Long> ids = splitCategories(text).stream().map(n -> categories.get(ImportText.matchKey(n)))
                    .filter(Objects::nonNull).distinct().toList();
            if (ids.isEmpty()) {
                issues.warn(product.getFirstRow(), ImportConstants.PRODUCT_CATEGORY_NOT_EXIST_UNGROUPED, text);
                return List.of(ungrouped());
            }
            return ids;
        }

        private Long ungrouped() {
            if (ungroupedId == null) {
                ungroupedId = ungroupedCategoryId(user);
            }
            return ungroupedId;
        }
    }
}
