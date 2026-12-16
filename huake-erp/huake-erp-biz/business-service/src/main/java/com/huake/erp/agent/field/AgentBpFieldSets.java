package com.huake.erp.agent.field;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 供货商写操作字段清单，与网页「业务伙伴 → 供货商 → 新增」页面一致；字段配置单据为「供货商」（SUPPLIERS）
 *
 * @author kian
 * @since 2026-10-30
 */
@Component
@RequiredArgsConstructor
public class AgentBpFieldSets {

    public static final String BILL_SUPPLIER = "SUPPLIERS";

    /** 付款条件：指定日期收款（需填每月几日付上月/本月） */
    public static final String PAYMENT_BY_DATE = "1";

    /** 付款条件：按账期收款（需填账期天数） */
    public static final String PAYMENT_BY_DAYS = "2";

    /** 付款条件：自定义（网页在字典后追加的选项） */
    public static final String PAYMENT_CUSTOM = "3";

    /** 主营产品最多个数（网页 10 个输入框） */
    public static final int MAIN_PRODUCT_LIMIT = 10;

    /** 主营产品单个最多字数 */
    public static final int MAIN_PRODUCT_LENGTH = 30;

    /** 主营行业最多个数（网页 5 个选择框） */
    public static final int INDUSTRY_LIMIT = 5;

    /** 业务伙伴分类类型：供货商（BusinessPartnerEnum.SUPPLIER） */
    private static final int OBJ_TYPE_SUPPLIER = 0;

    private final AgentOptionSources sources;

    private final AgentContactFields contactFields;

    /**
     * 新建供货商
     *
     * @param defaultCategory 默认分类名称（本组织系统初始化的分类）
     * @return 字段清单
     */
    public AgentFieldSet supplierCreate(Supplier<String> defaultCategory) {
        List<AgentFieldDef> f = new ArrayList<>();
        String b = "base.";
        String d = "bpSupplierArchivesDetails.";
        f.add(AgentFieldDef.text("supplierName", "供货商名称", 50).required().config(b + "supplierName"));
        f.add(AgentFieldDef.text("supplierShortName", "供货商简称", 50).config(b + "supplierShortName"));
        f.add(AgentFieldDef.option("chargeUsers", "分管人", sources.users("本组织员工")).multiple()
                .required().config(b + "chargeUserIds", b + "chargeUserName").defaultValue(r -> SecurityUtil.getUser().getRealName()));
        f.add(AgentFieldDef.option("categories", "供货商分类", sources.bpCategories("供货商分类", OBJ_TYPE_SUPPLIER)).multiple()
                .required().config(b + "categoryIds", b + "categoryName").defaultValue(r -> defaultCategory.get()));
        f.add(AgentFieldDef.option("supplierLevel", "供货商等级", sources.stars("供货商等级 1～5 星"))
                .required().config(b + "supplierLevel").defaultValue("1"));
        f.add(AgentFieldDef.option("country", "国家", sources.country()).required().config(d + "countryId", d + "countryName")
                .hint("地理区域按国家自动带出"));
        f.add(AgentFieldDef.option("province", "省州", sources.province("country")).required().dependsOn("country")
                .config(d + "provinceId", d + "provinceName"));
        f.add(AgentFieldDef.option("city", "城市", sources.city("province", "country")).dependsOn("province").config(d + "cityId", d + "cityName"));
        f.add(AgentFieldDef.text("businessAddress", "经营地址", 50).config(d + "businessAddress")
                .sensitive(AgentSensitiveType.ADDRESS));
        f.add(AgentFieldDef.text("productionAddress", "生产地址", 50).config(d + "productionAddress")
                .sensitive(AgentSensitiveType.ADDRESS));
        f.add(AgentFieldDef.text("postCode", "邮编", 10).config(d + "postCode")
                .sensitive(AgentSensitiveType.ADDRESS));
        f.add(AgentFieldDef.text("supplierWebsite", "公司网址", 100).config(b + "supplierWebsite")
                .sensitive(AgentSensitiveType.URL));
        f.add(AgentFieldDef.text("telephone", "公司总机", 100).config(d + "telephone").hint("公司总机，不是联系人电话；联系人电话用 contactPhone")
                .sensitive(AgentSensitiveType.PHONE));
        f.add(AgentFieldDef.option("staffSize", "人员规模", sources.sysDict("系统字典-人员规模", "sys_staff_size")).config(b + "staffSize"));
        f.add(AgentFieldDef.text("subBrand", "旗下品牌", 50).config(d + "subBrand"));
        f.add(AgentFieldDef.text("certificatesNo", "统一社会信用代码", 20).config(d + "certificatesNo")
                .sensitive(AgentSensitiveType.TAX_NO));
        f.add(AgentFieldDef.text("legalPerson", "法人代表", 20).config(d + "legalPerson"));
        f.add(AgentFieldDef.date("establishDate", "成立日期").required().config(d + "establishDate").hint("不能晚于今天"));
        f.add(AgentFieldDef.number("registeredCapital", "注册资本").config(d + "registeredCapital").hint("填写时须同时填 currency"));
        f.add(AgentFieldDef.option("currency", "注册资本币别", sources.baseData("基础资料-币别", "Currency")));
        f.add(AgentFieldDef.option("companyType", "企业类型", sources.sysDict("系统字典-企业类型", "sys_company_type")).config(b + "companyType"));
        f.add(AgentFieldDef.option("operateType", "经营类型", sources.sysDict("系统字典-经营类型", "sys_operate_type")).config(b + "operateType"));
        f.add(AgentFieldDef.option("taxpayerCertification", "纳税人资质", sources.sysDict("系统字典-纳税人资质", "sys_taxpayer_certification"))
                .config(b + "taxpayerCertification"));
        f.add(AgentFieldDef.option("paymentClause", "付款条件", sources.sysDict("系统字典-付款条件", "crm_terms_of_payment", PAYMENT_CUSTOM, "自定义"))
                .config(d + "paymentClause").defaultValue("0"));
        f.add(AgentFieldDef.number("paymentDateDay", "付款日期（每月几日）").dependsOn("paymentClause")
                .hint("付款条件为指定日期收款（" + PAYMENT_BY_DATE + "）时必填，1～31"));
        f.add(AgentFieldDef.option("paymentDateMonth", "付款日期（付哪个月）", sources.fixed("付款月份", "0", "上月", "1", "本月"))
                .dependsOn("paymentClause").hint("付款条件为指定日期收款（" + PAYMENT_BY_DATE + "）时必填"));
        f.add(AgentFieldDef.number("paymentDays", "账期（天）").dependsOn("paymentClause").hint("付款条件为按账期收款（" + PAYMENT_BY_DAYS + "）时必填"));
        f.add(AgentFieldDef.text("customizeCondition", "自定义付款条件", 100).dependsOn("paymentClause")
                .hint("付款条件为「自定义」（" + PAYMENT_CUSTOM + "）时必填"));
        f.add(AgentFieldDef.text("businessScope", "经营范围", 500).config(d + "businessScope")
                .sensitive(AgentSensitiveType.TEXT));
        f.add(AgentFieldDef.text("companyProfile", "公司简介", 500).config(d + "companyProfile")
                .sensitive(AgentSensitiveType.TEXT));
        f.add(AgentFieldDef.text("mainProducts", "主营产品", MAIN_PRODUCT_LIMIT * (MAIN_PRODUCT_LENGTH + 1)).config(b + "mainProduct")
                .hint("多个产品用英文逗号分隔，最多 " + MAIN_PRODUCT_LIMIT + " 个，每个不超过 " + MAIN_PRODUCT_LENGTH + " 字"));
        f.add(AgentFieldDef.option("industries", "主营行业", sources.industries()).multiple().config(d + "supplierIndustryList")
                .hint("最多 " + INDUSTRY_LIMIT + " 个"));
        f.addAll(contactFields.fields(false));
        return new AgentFieldSet("supplier.create", BILL_SUPPLIER, f);
    }
}
