package com.huake.erp.agent.field;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.system.service.SysAuxiliaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 联系人字段与组装：客户、供货商共用网页同一个联系人弹窗（字段配置模块 contact），字段键统一以 contact 开头
 *
 * @author kian
 * @since 2026-10-30
 */
@Component
@RequiredArgsConstructor
public class AgentContactFields {

    /** 联系人字段键前缀 */
    public static final String PREFIX = "contact";

    /** 联系方式字段，顺序同网页 */
    public static final List<ContactWay> WAYS = List.of(
            new ContactWay("contactPhone", "PHONE", "联系电话"),
            new ContactWay("contactLandline", "LANDLINE_PHONE", "固定座机"),
            new ContactWay("contactWorkPhone", "WORK_PHONE", "工作电话"),
            new ContactWay("contactWhatsapp", "WHATSAPP", "WhatsApp"),
            new ContactWay("contactWechat", "WECHAT", "微信"),
            new ContactWay("contactTradeManager", "TRADE_MANAGER", "TradeManager"),
            new ContactWay("contactSkype", "SKYPE", "Skype"),
            new ContactWay("contactQq", "QQ", "QQ"),
            new ContactWay("contactDingTalk", "DING_TALK", "钉钉"),
            new ContactWay("contactAliQianniu", "ALI_THOUSANDS_OF_COWS", "阿里千牛"),
            new ContactWay("contactFacebook", "FACEBOOK", "Facebook"),
            new ContactWay("contactLinkedin", "LINKEDIN", "LinkedIn"),
            new ContactWay("contactTwitter", "TWITTER", "Twitter"),
            new ContactWay("contactInstagram", "INSTAGRAM", "Instagram"),
            new ContactWay("contactPinterest", "PINTEREST", "Pinterest"),
            new ContactWay("contactTiktok", "TIK_TOK", "TikTok"),
            new ContactWay("contactDouyin", "DOU_YIN", "抖音"),
            new ContactWay("contactYoutube", "YOU_TOBE", "YouTube"));

    /** 启用状态（联系人、辅助资料同值） */
    private static final int ENABLED = 0;

    /** 历法：阳历（填写出生日期未选历法时，同网页默认） */
    private static final int CALENDAR_SOLAR = 1;

    private final AgentOptionSources sources;

    private final SysAuxiliaryService sysAuxiliaryService;

    /**
     * 一种联系方式
     *
     * @param key   字段键
     * @param code  辅助资料「联系方式」代码
     * @param label 名称
     */
    public record ContactWay(String key, String code, String label) {
    }

    /**
     * 联系人字段
     *
     * @param nameRequired 联系人是否必须填写（客户必须；供货商可不填联系人，填写时由调用方校验姓名）
     * @return 字段
     */
    public List<AgentFieldDef> fields(boolean nameRequired) {
        List<AgentFieldDef> f = new ArrayList<>();
        String c = "contact.";
        AgentFieldDef name = AgentFieldDef.text("contactName", "联系人姓名", 100).config(c + "contactName");
        f.add(nameRequired ? name.required() : name);
        f.add(AgentFieldDef.option("contactSex", "联系人性别", sources.fixed("性别", "0", "男", "1", "女", "2", "未知"))
                .required().config(c + "sex").defaultValue("2"));
        f.add(AgentFieldDef.text("contactDuty", "联系人职务", 100).config(c + "duty"));
        f.add(AgentFieldDef.date("contactBirthDate", "出生日期").config(c + "birthDate")
                .sensitive(AgentSensitiveType.BIRTH_DATE));
        f.add(AgentFieldDef.option("contactCalendarType", "出生日期历法", sources.fixed("历法", "1", "阳历", "2", "阴历"))
                .config(c + "calendarType"));
        f.add(AgentFieldDef.option("contactSource", "联系人来源", sources.customerSources()).config(c + "customerSourceName"));
        f.add(AgentFieldDef.option("contactStarLevel", "星级标签", sources.fixed("星级标签", "5", "L5", "4", "L4", "3", "L3", "2", "L2", "1", "L1", "0", "L0"))
                .config(c + "starLevel"));
        f.add(AgentFieldDef.text("contactEmail", "联系邮箱", 200).config(c + "commonMail")
                .sensitive(AgentSensitiveType.EMAIL));
        f.add(AgentFieldDef.text("contactBackupEmail", "备用邮箱", 200).config(c + "alternativeMail")
                .sensitive(AgentSensitiveType.EMAIL));
        for (ContactWay way : WAYS) {
            f.add(AgentFieldDef.text(way.key(), way.label(), 100).config(c + way.code())
                    .sensitive(sensitiveOf(way.code())));
        }
        f.add(AgentFieldDef.text("contactRemarks", "联系人备注", 500).config(c + "remarks")
                .sensitive(AgentSensitiveType.TEXT));
        return f;
    }

    /**
     * 联系方式字段的敏感类型：电话类保留末两位，社交账号整体隐藏。
     *
     * @param code 联系方式代码
     * @return 敏感类型
     */
    private static AgentSensitiveType sensitiveOf(String code) {
        return switch (code) {
            case "PHONE", "LANDLINE_PHONE", "WORK_PHONE", "WHATSAPP" -> AgentSensitiveType.PHONE;
            default -> AgentSensitiveType.SOCIAL;
        };
    }

    /**
     * 是否填写了至少一种联系方式（邮箱不算，同网页客户联系人规则）
     */
    public static boolean hasAnyWay(AgentFieldResult r) {
        return WAYS.stream().anyMatch(w -> CharSequenceUtil.isNotBlank(r.text(w.key())));
    }

    /** 联系方式字段提示，如 contactPhone（联系电话） */
    public static List<String> wayHints() {
        return WAYS.stream().map(w -> w.key() + "（" + w.label() + "）").toList();
    }

    /**
     * 组装与网页联系人弹窗提交一致的联系人
     *
     * @param r          已通过校验的解析结果
     * @param moduleId   所属档案 ID；新建档案时为 null
     * @param moduleName 所属模块（ModuleConstants.CUSTOMER、ModuleConstants.BP）
     * @return 联系人
     */
    public SysContactVo toContact(AgentFieldResult r, Long moduleId, String moduleName) {
        SysContactVo contact = new SysContactVo();
        contact.setModuleId(moduleId);
        contact.setModuleName(moduleName);
        contact.setContactName(r.text("contactName"));
        AgentFieldValue sex = r.get("contactSex");
        contact.setSex(sex == null ? null : sex.intValue());
        contact.setDuty(r.text("contactDuty"));
        String birth = r.text("contactBirthDate");
        contact.setBirthDate(birth == null ? null : DateUtil.parseDate(birth));
        AgentFieldValue calendar = r.get("contactCalendarType");
        if (calendar != null) {
            contact.setCalendarType(calendar.intValue());
        } else if (birth != null) {
            contact.setCalendarType(CALENDAR_SOLAR);
        }
        AgentFieldValue source = r.get("contactSource");
        if (source != null) {
            contact.setCustomerSourceName(source.label());
            contact.setCustomerSourceType((String) source.option().getExtra().get(AgentOptionSources.EXTRA_SOURCE_CATEGORY));
        }
        AgentFieldValue star = r.get("contactStarLevel");
        if (star != null) {
            contact.setStarLevel(star.intValue());
            contact.setStarLevelName(star.label());
        }
        contact.setCommonMail(r.text("contactEmail"));
        contact.setAlternativeMail(r.text("contactBackupEmail"));
        contact.setRemarks(r.text("contactRemarks"));
        contact.setContactStatus(ENABLED);
        contact.setContactTypeList(ways(r, moduleName));
        return contact;
    }

    /** 已填写的联系方式，带出辅助资料 ID 与名称 */
    private List<ContactTypeFiledValue> ways(AgentFieldResult r, String moduleName) {
        Map<String, SysAuxiliaryPageVo> auxByCode = contactTypes();
        List<ContactTypeFiledValue> ways = new ArrayList<>();
        for (ContactWay w : WAYS) {
            String value = r.text(w.key());
            if (CharSequenceUtil.isBlank(value)) {
                continue;
            }
            ContactTypeFiledValue way = new ContactTypeFiledValue();
            way.setModuleName(moduleName);
            way.setContactTypeCode(w.code());
            way.setValue(value);
            SysAuxiliaryPageVo aux = auxByCode.get(w.code());
            if (aux != null) {
                way.setAuxId(aux.getId());
                way.setAuxName(aux.getCnName());
            }
            ways.add(way);
        }
        return ways;
    }

    /** 启用的联系方式辅助资料：代码 → 资料 */
    private Map<String, SysAuxiliaryPageVo> contactTypes() {
        SysAuxiliaryReqVo reqVo = new SysAuxiliaryReqVo();
        reqVo.setAuxiliaryType(AuxiliaryConstants.CONTACT_TYPE);
        reqVo.setStatus(ENABLED);
        Map<String, SysAuxiliaryPageVo> map = new LinkedHashMap<>();
        CollUtil.emptyIfNull(sysAuxiliaryService.getAuxiliaryList(reqVo)).stream()
                .filter(a -> CharSequenceUtil.isNotBlank(a.getContactTypeCode()))
                .forEach(a -> map.putIfAbsent(a.getContactTypeCode(), a));
        return map;
    }
}
