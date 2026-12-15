package com.huake.erp.bp.service.agent;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.agent.field.AgentBpFieldSets;
import com.huake.erp.agent.field.AgentContactFields;
import com.huake.erp.agent.field.AgentFieldInput;
import com.huake.erp.agent.field.AgentFieldResult;
import com.huake.erp.agent.field.AgentFieldValue;
import com.huake.erp.agent.field.AgentOption;
import com.huake.erp.agent.field.AgentOptionSources;
import com.huake.erp.bp.vo.agent.AgentSupplierCreateReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesBaseVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesDetailsVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesInfoVo;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.system.vo.req.SysContactVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 新建供货商：网页保存时的联动校验（联系人、注册资本币别、付款条件、主营产品）与提交数据组装
 *
 * @author kian
 * @since 2026-10-30
 */
@Component
@RequiredArgsConstructor
public class AgentSupplierFieldMapper {

    /** 供货商启用状态 */
    private static final int SUPPLIER_ENABLED = 0;

    private static final BigDecimal MAX_DAY = new BigDecimal("31");

    private static final BigDecimal MAX_PAYMENT_DAYS = new BigDecimal("9999");

    private final AgentContactFields contactFields;

    /**
     * 字段输入：fields 优先，旧版 CLI 的独立参数作为补充
     */
    public Map<String, String> input(AgentSupplierCreateReqVo reqVo) {
        return new AgentFieldInput()
                .put("supplierName", reqVo.getSupplierName())
                .put("supplierShortName", reqVo.getSupplierShortName())
                .put("supplierLevel", reqVo.getSupplierLevel())
                .put("supplierWebsite", reqVo.getSupplierWebsite())
                .put("mainProducts", reqVo.getMainProduct())
                .put("country", reqVo.getCountryName())
                .put("businessAddress", reqVo.getBusinessAddress())
                .put("telephone", reqVo.getTelephone())
                .put("certificatesNo", reqVo.getCertificatesNo())
                .put("contactName", reqVo.getContactName())
                .put("contactEmail", reqVo.getContactEmail())
                .with(reqVo.getFields());
    }

    /**
     * 网页保存时的联动校验，问题追加到解析结果
     */
    public void check(AgentFieldResult r) {
        checkContact(r);
        if (r.has("registeredCapital") && !r.has("currency")) {
            r.missing("currency", "填写注册资本时须选择币别（如人民币、美元）");
        }
        String establish = r.text("establishDate");
        if (establish != null && LocalDate.parse(establish).isAfter(LocalDate.now())) {
            r.invalid("establishDate", "成立日期不能晚于今天");
        }
        checkPayment(r);
        String products = r.text("mainProducts");
        if (products != null) {
            List<String> list = splitProducts(products);
            if (list.size() > AgentBpFieldSets.MAIN_PRODUCT_LIMIT) {
                r.invalid("mainProducts", "主营产品最多 " + AgentBpFieldSets.MAIN_PRODUCT_LIMIT + " 个");
            } else if (list.stream().anyMatch(p -> p.length() > AgentBpFieldSets.MAIN_PRODUCT_LENGTH)) {
                r.invalid("mainProducts", "每个主营产品不超过 " + AgentBpFieldSets.MAIN_PRODUCT_LENGTH + " 字");
            }
        }
        if (r.longValues("industries").size() > AgentBpFieldSets.INDUSTRY_LIMIT) {
            r.invalid("industries", "主营行业最多 " + AgentBpFieldSets.INDUSTRY_LIMIT + " 个");
        }
    }

    /** 联系人可不填；填写时姓名与联系电话必填（网页 is-required-phone），不填时不校验联系人字段 */
    private static void checkContact(AgentFieldResult r) {
        if (!r.provided(AgentContactFields.PREFIX)) {
            r.drop(AgentContactFields.PREFIX);
            return;
        }
        if (!r.has("contactName")) {
            r.missing("contactName", "填写了联系人信息时联系人姓名必填；不建联系人就不要填联系人信息");
        }
        if (!r.has("contactPhone")) {
            r.missing("contactPhone", "供货商联系人的联系电话必填");
        }
    }

    /** 付款条件联动：指定日期收款需填付款日期，按账期收款需填天数，自定义需填条件 */
    private static void checkPayment(AgentFieldResult r) {
        String clause = r.value("paymentClause");
        String condition = "付款条件为「" + CharSequenceUtil.blankToDefault(r.label("paymentClause"), "未选择") + "」";
        boolean byDate = AgentBpFieldSets.PAYMENT_BY_DATE.equals(clause);
        r.requireWhen("paymentDateDay", byDate, condition);
        r.requireWhen("paymentDateMonth", byDate, condition);
        r.requireWhen("paymentDays", AgentBpFieldSets.PAYMENT_BY_DAYS.equals(clause), condition);
        r.requireWhen("customizeCondition", AgentBpFieldSets.PAYMENT_CUSTOM.equals(clause), condition);
        if (byDate) {
            r.range("paymentDateDay", BigDecimal.ONE, MAX_DAY, true);
        }
        if (AgentBpFieldSets.PAYMENT_BY_DAYS.equals(clause)) {
            r.range("paymentDays", BigDecimal.ZERO, MAX_PAYMENT_DAYS, true);
        }
    }

    /**
     * 组装与网页「保存」一致的供货商数据
     *
     * @param r 已通过校验的解析结果
     * @return 提交数据
     */
    public BpSupplierArchivesInfoVo toInfo(AgentFieldResult r) {
        BpSupplierArchivesInfoVo info = new BpSupplierArchivesInfoVo();
        info.setSupplierArchivesBaseVo(toBase(r));
        info.setSupplierArchivesDetailsVo(toDetail(r));
        if (r.provided(AgentContactFields.PREFIX)) {
            SysContactVo contact = contactFields.toContact(r, null, ModuleConstants.BP);
            contact.setIsDefault(DefaultStatusEnum.THE_DEFAULT.getKey());
            info.setSysContactVo(List.of(contact));
        }
        return info;
    }

    private static BpSupplierArchivesBaseVo toBase(AgentFieldResult r) {
        BpSupplierArchivesBaseVo base = new BpSupplierArchivesBaseVo();
        base.setSupplierName(r.text("supplierName"));
        base.setSupplierShortName(r.text("supplierShortName"));
        base.setChargeUserIds(r.longValues("chargeUsers"));
        base.setCategoryIds(r.longValues("categories"));
        base.setSupplierLevel(r.intValue("supplierLevel"));
        base.setSupplierWebsite(r.text("supplierWebsite"));
        base.setStaffSize(r.intValue("staffSize"));
        base.setCompanyType(r.intValue("companyType"));
        base.setOperateType(r.intValue("operateType"));
        base.setTaxpayerCertification(r.intValue("taxpayerCertification"));
        String products = r.text("mainProducts");
        base.setMainProduct(products == null ? "" : String.join(",", splitProducts(products)));
        base.setStatus(SUPPLIER_ENABLED);
        return base;
    }

    private static BpSupplierArchivesDetailsVo toDetail(AgentFieldResult r) {
        BpSupplierArchivesDetailsVo detail = new BpSupplierArchivesDetailsVo();
        AgentOption country = r.get("country").option();
        detail.setCountryId(r.intValue("country"));
        detail.setCountryName(country.getLabel());
        detail.setRegion(country.extraText(AgentOptionSources.EXTRA_REGION_ID));
        detail.setProvinceId(r.intValue("province"));
        detail.setProvinceName(r.label("province"));
        detail.setCityId(r.intValue("city"));
        detail.setCityName(r.label("city"));
        detail.setBusinessAddress(r.text("businessAddress"));
        detail.setProductionAddress(r.text("productionAddress"));
        detail.setPostCode(r.text("postCode"));
        detail.setTelephone(r.text("telephone"));
        detail.setSubBrand(r.text("subBrand"));
        detail.setCertificatesNo(r.text("certificatesNo"));
        detail.setLegalPerson(r.text("legalPerson"));
        detail.setEstablishDate(DateUtil.parseDate(r.text("establishDate")));
        detail.setRegisteredCapital(r.text("registeredCapital"));
        AgentFieldValue currency = r.get("currency");
        if (currency != null) {
            detail.setCurrencyId(currency.longValue());
            // 网页币别显示与提交的是英文名（如 CNY）
            detail.setCurrencyName(CharSequenceUtil.blankToDefault(currency.labelEn(), currency.label()));
        }
        detail.setPaymentClause(r.intValue("paymentClause"));
        detail.setPaymentDateDay(r.intValue("paymentDateDay"));
        detail.setPaymentDateMonth(r.intValue("paymentDateMonth"));
        detail.setPaymentDays(r.intValue("paymentDays"));
        detail.setCustomizeCondition(r.text("customizeCondition"));
        detail.setBusinessScope(r.text("businessScope"));
        detail.setCompanyProfile(r.text("companyProfile"));
        detail.setIndustryIds(r.longValues("industries"));
        return detail;
    }

    private static List<String> splitProducts(String text) {
        return Arrays.stream(text.split("[,，;；、]")).map(String::trim).filter(CharSequenceUtil::isNotBlank).toList();
    }
}
