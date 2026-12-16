package com.huake.erp.agent.field;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import com.huake.erp.model.base.agent.desens.AgentSensitiveValue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 客户相关写操作的字段清单，与网页一致：
 * <ul>
 *   <li>新建客户：客户管理 → 新增客户页面（基础信息、客户详情、首要联系人）</li>
 *   <li>新增联系人：客户详情 → 联系信息 → 联系人弹窗</li>
 *   <li>新增联系记录：客户详情 → 跟进记录 → 联系记录弹窗</li>
 * </ul>
 * 字段配置单据为「客户档案」（CUSTOMER_PROFILES），模块 crmCustomerBase / crmCustomerDetail / contact。
 *
 * @author kian
 * @since 2026-10-30
 */
@Component
@RequiredArgsConstructor
public class AgentCrmFieldSets {

    public static final String BILL_CUSTOMER = "CUSTOMER_PROFILES";

    /** 联系人选项附加信息：联系方式代码 → 号码 */
    public static final String EXTRA_WAYS = "ways";

    /** 跟进方式：会面类（联系号码可不填） */
    public static final String FOLLOW_UP_MEETING = "1";

    /** 默认主题最多字数（与网页保存联系记录时一致） */
    private static final int THEME_LIMIT = 20;

    private final AgentOptionSources sources;

    private final AgentContactFields contactFields;

    /** 新建客户 */
    public AgentFieldSet customerCreate() {
        List<AgentFieldDef> f = new ArrayList<>();
        String b = "crmCustomerBase.";
        String d = "crmCustomerDetail.";
        f.add(AgentFieldDef.text("customerName", "客户名称", 200).required().config(b + "customerName"));
        f.add(AgentFieldDef.text("customerShortName", "客户简称", 100).config(b + "customerShortName"));
        f.add(AgentFieldDef.option("dealStatus", "成交状态", sources.sysDict("系统字典-成交状态", "crm_deal_status"))
                .required().config(b + "dealStatus").defaultValue("0"));
        f.add(AgentFieldDef.option("traceStatus", "跟进状态", sources.auxiliary("辅助资料-跟进状态", "CrmFollowUpStatus"))
                .required().config(b + "traceStatus").defaultValue("类别待定"));
        f.add(AgentFieldDef.option("chargeUsers", "分管人", sources.users("本组织员工")).multiple()
                .required().config(b + "chargeUsers").defaultValue(r -> SecurityUtil.getUser().getRealName()));
        f.add(AgentFieldDef.option("country", "国家", sources.country()).required().config(d + "countryId", d + "countryName")
                .hint("地理区域按国家自动带出"));
        f.add(AgentFieldDef.option("province", "省州", sources.province("country")).dependsOn("country").config(d + "provinceId", d + "provinceName"));
        f.add(AgentFieldDef.option("city", "城市", sources.city("province", "country")).dependsOn("province").config(d + "cityId", d + "cityName"));
        f.add(AgentFieldDef.text("businessAddress", "经营地址", 500).config(d + "businessAddress")
                .sensitive(AgentSensitiveType.ADDRESS));
        f.add(AgentFieldDef.text("postCode", "邮编", 50).config(d + "postCode")
                .sensitive(AgentSensitiveType.ADDRESS));
        f.add(AgentFieldDef.text("website", "公司网址", 500).config(d + "website").hint("多个网址用英文分号分隔")
                .sensitive(AgentSensitiveType.URL));
        f.add(AgentFieldDef.text("telephone", "公司总机", 100).config(d + "telephone").hint("公司总机，不是联系人电话；联系人电话用 contactPhone")
                .sensitive(AgentSensitiveType.PHONE));
        f.add(AgentFieldDef.option("certificatesType", "证件类型", sources.baseData("基础资料-证件类型", "IDType")).config(d + "certificatesType"));
        f.add(AgentFieldDef.text("certificatesNo", "证件号码", 100).config(d + "certificatesNo")
                .sensitive(AgentSensitiveType.ID_CARD));
        f.add(AgentFieldDef.option("taxType", "纳税人资质", sources.sysDict("系统字典-纳税人资质", "crm_tax_type")).config(d + "taxType"));
        f.add(AgentFieldDef.text("legalPerson", "法人代表", 100).config(d + "legalPerson"));
        f.add(AgentFieldDef.date("establishDate", "成立日期").config(d + "establishDate"));
        f.add(AgentFieldDef.option("harbours", "常用港口", sources.baseData("基础资料-港口", "Port")).config(d + "harbours"));
        f.add(AgentFieldDef.option("collectionTerms", "收款条件", sources.sysDict("系统字典-收款条件", "crm_terms_of_payment"))
                .config(d + "collectionTerms").defaultValue("0"));
        f.add(AgentFieldDef.option("collectionMonth", "收款日期（月）", sources.sysDict("系统字典-收款月份", "crm_customer_date_collection"))
                .config(d + "month"));
        f.add(AgentFieldDef.number("collectionDay", "收款日期（日）").config(d + "collectionDate"));
        f.add(AgentFieldDef.number("paymentDays", "账期（天）").config(d + "paymentDays"));
        f.add(AgentFieldDef.number("creditLine", "信用额度").config(d + "creditLine"));
        f.add(AgentFieldDef.option("customerSource", "客户来源", sources.customerSources())
                .config(b + "customerSource", b + "customerSourceName"));
        f.add(AgentFieldDef.option("customerLevel", "客户等级", sources.stars("客户等级 1～5 星"))
                .required().config(b + "customerLevel").defaultValue("1"));
        f.add(AgentFieldDef.option("customerType", "客户类型", sources.sysDict("系统字典-客户类型", "crm_customer_type")).config(b + "customerType"));
        f.add(AgentFieldDef.option("businessType", "业务类型", sources.auxiliary("辅助资料-业务类型", "BusinessType")).config(b + "businessType"));
        f.add(AgentFieldDef.option("customerTags", "客户标签", sources.auxiliary("辅助资料-客户标签", "customerTag")).multiple()
                .config(b + "customerTags", b + "customerTag", d + "customerTags"));
        f.add(AgentFieldDef.text("focusProducts", "关注产品", 1000).config(d + "focusProduct", b + "focusProduct").hint("多个产品用英文逗号分隔"));
        f.add(AgentFieldDef.option("industries", "主营行业", sources.industries()).multiple().config(d + "industryIds", d + "industry"));
        f.add(AgentFieldDef.text("companyProfile", "公司简介", 1000).config(d + "companyProfile")
                .sensitive(AgentSensitiveType.TEXT));
        f.add(AgentFieldDef.text("businessScope", "经营范围", 1000).config(d + "businessScope")
                .sensitive(AgentSensitiveType.TEXT));
        f.add(AgentFieldDef.text("remarks", "客户备注", 1000).config(d + "remarks")
                .sensitive(AgentSensitiveType.TEXT));
        f.addAll(contactFields.fields(true));
        return new AgentFieldSet("customer.create", BILL_CUSTOMER, f);
    }

    /** 新增客户联系人 */
    public AgentFieldSet contactCreate() {
        return new AgentFieldSet("customer.contact.create", BILL_CUSTOMER, contactFields.fields(true));
    }

    /**
     * 新增联系记录
     *
     * @param contacts     该客户启用的联系人（选项附加 EXTRA_WAYS：联系方式代码 → 号码）
     * @param contactTypes 按跟进方式取值筛选的联系方式（选项附加 EXTRA_CODE：联系方式代码）
     * @return 字段清单
     */
    public AgentFieldSet followUpCreate(AgentOptionSource contacts, AgentOptionSource contactTypes) {
        List<AgentFieldDef> f = new ArrayList<>();
        f.add(AgentFieldDef.option("contact", "联系人", contacts).required().hint("可选值为该客户的联系人"));
        f.add(AgentFieldDef.option("followUpMode", "跟进方式", sources.sysDict("系统字典-跟进方式", "follow_up_type")).required());
        f.add(AgentFieldDef.option("contactType", "联系方式", contactTypes).required().dependsOn("followUpMode"));
        f.add(AgentFieldDef.text("contactValue", "联系号码/账号", 100).dependsOn("contactType")
                .defaultValue(AgentCrmFieldSets::contactWayOfContact)
                .sensitive(AgentSensitiveType.CONTACT_WAYS)
                .hint("不填时取该联系人在所选联系方式下的号码；跟进方式为会面类时可不填"));
        f.add(AgentFieldDef.option("isInto", "打入/打出", sources.fixed("打入打出", "1", "打入", "2", "打出")).required().defaultValue("2"));
        f.add(AgentFieldDef.text("content", "跟进内容", 10000).sensitive(AgentSensitiveType.TEXT));
        f.add(AgentFieldDef.text("recordTheme", "主题", 500).required().defaultValue(AgentCrmFieldSets::themeFromContent)
                .hint("不填时与网页一样取跟进内容第一行的前 20 字"));
        f.add(AgentFieldDef.datetime("startTime", "开始时间").defaultValue(r -> DateUtil.now()));
        f.add(AgentFieldDef.datetime("endTime", "结束时间"));
        return new AgentFieldSet("customer.followup.create", null, f);
    }

    /** 默认联系号码：所选联系人在所选联系方式下的号码 */
    private static String contactWayOfContact(Map<String, AgentFieldValue> resolved) {
        AgentFieldValue contact = resolved.get("contact");
        AgentFieldValue type = resolved.get("contactType");
        if (contact == null || type == null || contact.option() == null || type.option() == null) {
            return null;
        }
        Object ways = contact.option().getExtra().get(EXTRA_WAYS);
        String code = type.option().extraText(AgentOptionSources.EXTRA_CODE);
        if (!(ways instanceof Map<?, ?> map) || code == null) {
            return null;
        }
        Object number = map.get(code);
        return number == null ? null : String.valueOf(number);
    }

    /** 默认主题：与网页一致，取跟进内容第一行（去掉 HTML 标签）的前 20 字 */
    private static String themeFromContent(Map<String, AgentFieldValue> resolved) {
        AgentFieldValue content = resolved.get("content");
        if (content == null || content.getText() == null) {
            return null;
        }
        String line = content.getText().replaceAll("(?i)&nbsp;", " ").replaceAll("<[^>]+>", " ").trim().split("\\R", 2)[0].trim();
        // GGXM-7458 D-04：默认主题先脱敏再截断
        String masked = AgentSensitiveValue.cleanText(line);
        return masked.length() > THEME_LIMIT ? masked.substring(0, THEME_LIMIT) : masked;
    }
}
