package com.huake.erp.crm.service.agent;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.agent.field.AgentContactFields;
import com.huake.erp.agent.field.AgentFieldInput;
import com.huake.erp.agent.field.AgentFieldResult;
import com.huake.erp.agent.field.AgentFieldValue;
import com.huake.erp.agent.field.AgentOption;
import com.huake.erp.agent.field.AgentOptionSources;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.crm.vo.agent.AgentContactCreateReqVo;
import com.huake.erp.crm.vo.agent.AgentCustomerCreateReqVo;
import com.huake.erp.crm.vo.req.CrmContactRecordUpsertVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseVo;
import com.huake.erp.crm.vo.req.CrmCustomerDetailReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerUpsertVo;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.system.vo.req.SysContactVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 客户、客户联系人、联系记录写操作：入参合并、网页联动校验、组装与网页提交一致的数据
 *
 * @author kian
 * @since 2026-10-30
 */
@Component
@RequiredArgsConstructor
public class AgentCustomerFieldMapper {

    private final AgentContactFields contactFields;

    /**
     * 新建客户的字段输入：fields 优先，旧版 CLI 的独立参数作为补充
     */
    public Map<String, String> customerInput(AgentCustomerCreateReqVo reqVo) {
        return new AgentFieldInput()
                .put("customerName", reqVo.getCustomerName())
                .put("customerShortName", reqVo.getCustomerShortName())
                .put("customerLevel", reqVo.getCustomerLevel())
                .put("dealStatus", reqVo.getDealStatus())
                .put("customerType", reqVo.getCustomerType())
                .put("country", reqVo.getCountryName())
                .put("website", reqVo.getWebsite())
                .put("telephone", reqVo.getTelephone())
                .put("businessAddress", reqVo.getBusinessAddress())
                .put("remarks", reqVo.getRemarks())
                .put("contactName", reqVo.getContactName())
                .put("contactEmail", reqVo.getContactEmail())
                .with(reqVo.getFields());
    }

    /**
     * 新增联系人的字段输入：fields 优先，旧版 CLI 的独立参数作为补充
     */
    public Map<String, String> contactInput(AgentContactCreateReqVo reqVo) {
        return new AgentFieldInput()
                .put("contactName", reqVo.getContactName())
                .put("contactEmail", reqVo.getCommonMail())
                .put("contactPhone", reqVo.getPhone())
                .put("contactWhatsapp", reqVo.getWhatsapp())
                .put("contactDuty", reqVo.getDuty())
                .put("contactRemarks", reqVo.getRemarks())
                .with(reqVo.getFields());
    }

    /**
     * 客户联系人至少填写一种联系方式（网页联系人弹窗对客户的规则，邮箱不计），未填写时追加问题
     */
    public void checkContactWay(AgentFieldResult r) {
        if (!AgentContactFields.hasAnyWay(r)) {
            r.missing(AgentContactFields.WAYS.get(0).key(),
                    "客户联系人至少填写一种联系方式（联系电话、WhatsApp、微信等，邮箱不算）",
                    AgentContactFields.wayHints());
        }
    }

    /**
     * 组装新建客户数据（与网页新增客户提交结构一致），首要联系人为默认联系人
     *
     * @param r 已通过校验的解析结果
     * @return 提交数据
     */
    public CrmCustomerUpsertVo toCustomer(AgentFieldResult r) {
        CrmCustomerUpsertVo upsertVo = new CrmCustomerUpsertVo();
        upsertVo.setCrmCustomerBase(toBase(r));
        upsertVo.setCrmCustomerDetail(toDetail(r));
        SysContactVo contact = toContact(r, null);
        contact.setIsDefault(DefaultStatusEnum.THE_DEFAULT.getKey());
        upsertVo.setContactList(List.of(contact));
        return upsertVo;
    }

    /**
     * 组装客户联系人
     *
     * @param r          已通过校验的解析结果
     * @param customerId 客户 ID；新建客户时为 null
     * @return 联系人
     */
    public SysContactVo toContact(AgentFieldResult r, Long customerId) {
        return contactFields.toContact(r, customerId, ModuleConstants.CUSTOMER);
    }

    /**
     * 组装与网页联系记录弹窗提交一致的联系记录
     *
     * @param r          已通过校验的解析结果
     * @param customerId 客户 ID
     * @return 联系记录
     */
    public CrmContactRecordUpsertVo toContactRecord(AgentFieldResult r, Long customerId) {
        CrmContactRecordUpsertVo record = new CrmContactRecordUpsertVo();
        record.setCustomerId(customerId);
        record.setCurrentCustomerId(customerId);
        record.setContactId(r.longValue("contact"));
        record.setContactName(r.label("contact"));
        record.setFollowUpModeId(r.longValue("followUpMode"));
        record.setFollowUpModeName(r.label("followUpMode"));
        record.setContactType(r.longValue("contactType"));
        record.setContactTypeName(r.label("contactType"));
        record.setContactNum(r.text("contactValue"));
        record.setIsInto(r.intValue("isInto"));
        record.setRecordTheme(r.text("recordTheme"));
        record.setContent(r.text("content"));
        record.setStartTime(DateUtil.parse(r.text("startTime")));
        String endTime = r.text("endTime");
        record.setEndTime(endTime == null ? null : DateUtil.parse(endTime));
        return record;
    }

    private static CrmCustomerBaseVo toBase(AgentFieldResult r) {
        CrmCustomerBaseVo base = new CrmCustomerBaseVo();
        base.setCustomerName(r.text("customerName"));
        base.setCustomerShortName(r.text("customerShortName"));
        base.setDealStatus(r.value("dealStatus"));
        AgentFieldValue trace = r.get("traceStatus");
        base.setTraceStatus(trace.longValue());
        base.setTraceStatusName(trace.label());
        base.setChargeUsers(r.get("chargeUsers").getOptions().stream().map(o -> {
            CrmChargeUser u = new CrmChargeUser();
            u.setUserId(o.longValue());
            u.setUserName(o.getLabel());
            return u;
        }).collect(Collectors.toList()));
        base.setCustomerLevel(r.intValue("customerLevel"));
        AgentFieldValue type = r.get("customerType");
        if (type != null) {
            base.setCustomerType(type.value());
            base.setCustomerTypeName(type.label());
        }
        AgentFieldValue businessType = r.get("businessType");
        if (businessType != null) {
            base.setBusinessType(businessType.longValue());
            base.setBusinessTypeName(businessType.label());
        }
        AgentFieldValue source = r.get("customerSource");
        if (source != null) {
            base.setCustomerSourceName(source.label());
            base.setCustomerSourceType(source.option().extraText(AgentOptionSources.EXTRA_SOURCE_CATEGORY));
        }
        AgentFieldValue tags = r.get("customerTags");
        if (tags != null) {
            base.setCustomerTags(tags.getOptions().stream().map(o -> {
                CrmCustomerTag tag = new CrmCustomerTag();
                tag.setCustomerTag(o.longValue());
                tag.setCustomerTagName(o.getLabel());
                return tag;
            }).collect(Collectors.toList()));
        }
        return base;
    }

    private static CrmCustomerDetailReqVo toDetail(AgentFieldResult r) {
        CrmCustomerDetailReqVo detail = new CrmCustomerDetailReqVo();
        AgentOption country = r.get("country").option();
        detail.setCountryId(country.longValue());
        detail.setCountryName(country.getLabel());
        detail.setCountryNameEn(country.getLabelEn());
        String regionId = country.extraText(AgentOptionSources.EXTRA_REGION_ID);
        if (regionId != null) {
            detail.setRegion(Integer.valueOf(regionId));
            detail.setRegionName(country.extraText(AgentOptionSources.EXTRA_REGION_NAME));
            detail.setRegionNameEn(country.extraText(AgentOptionSources.EXTRA_REGION_NAME_EN));
        }
        AgentFieldValue province = r.get("province");
        if (province != null) {
            detail.setProvinceId(province.intValue());
            detail.setProvinceName(province.label());
            detail.setProvinceNameEn(province.labelEn());
        }
        AgentFieldValue city = r.get("city");
        if (city != null) {
            detail.setCityId(city.intValue());
            detail.setCityName(city.label());
            detail.setCityNameEn(city.labelEn());
        }
        detail.setBusinessAddress(r.text("businessAddress"));
        detail.setPostCode(r.text("postCode"));
        detail.setWebsite(r.text("website"));
        detail.setTelephone(r.text("telephone"));
        detail.setCertificatesType(r.longValue("certificatesType"));
        detail.setCertificatesNo(r.text("certificatesNo"));
        detail.setTaxType(r.value("taxType"));
        detail.setLegalPerson(r.text("legalPerson"));
        String establish = r.text("establishDate");
        detail.setEstablishDate(establish == null ? null : DateUtil.parseDate(establish));
        detail.setHarbours(r.longValue("harbours"));
        detail.setCollectionTerms(r.value("collectionTerms"));
        detail.setMonth(r.intValue("collectionMonth"));
        detail.setCollectionDate(r.intValue("collectionDay"));
        detail.setPaymentDays(r.intValue("paymentDays"));
        detail.setCreditLine(r.decimal("creditLine"));
        String focus = r.text("focusProducts");
        detail.setFocusProduct(focus == null ? null : Arrays.stream(focus.split("[,，]")).map(String::trim)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining(",")));
        detail.setIndustryIds(r.longValues("industries"));
        detail.setCompanyProfile(r.text("companyProfile"));
        detail.setBusinessScope(r.text("businessScope"));
        detail.setRemarks(r.text("remarks"));
        return detail;
    }

}
