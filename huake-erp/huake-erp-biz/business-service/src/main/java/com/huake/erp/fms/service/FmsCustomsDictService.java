package com.huake.erp.fms.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 海关字典服务——海关总署公共参数字典（DictDataEnum.CUSTOMS_*：监管方式/运输方式/征免方式/成交方式/征免性质）
 * 的通用翻译与入库归一能力。
 *
 * <p>独立于业务单据模块：货物报关单（导入归一 + 漏斗/展示翻译）与电子报关单（展示翻译）
 * 共同消费,底层为系统字典服务 SysDictTypeService（字典数据 sys_dict_data + 英文翻译 i18n/dict_en.json）。
 * 业务模块按需注入本服务,不互相依赖。</p>
 *
 * <p>两类能力：</p>
 * <ul>
 *   <li>入库归一 {@link #dictCodeOrNull} 系列方法：导入时输入 code（单一）或中文简称（批量）,
 *       命中字典统一返回标准 code,未命中返回 null——库内代码类字段只存字典标准代码;</li>
 *   <li>展示翻译 {@link #dictLabelMap}：code → 当前用户语言名称（英文环境经 dict_en.json 翻译）,
 *       漏斗选项/列表展示用;字典缺项不在映射中,调用方保留原值展示（兼容存量数据）。</li>
 * </ul>
 *
 * @author jiangzhongcheng
 * @since 2026-11-11
 */
@Slf4j
@Service
public class FmsCustomsDictService {

    @Resource
    private SysDictTypeService dictTypeService;

    /**
     * 海关字典入库口径归一（通用方法）：输入 code 或当前语言名称,命中字典统一返回<b>标准 code</b>,
     * 未命中返回 <b>null</b>——库内代码类字段只存字典标准代码,不混存名称:
     * <ul>
     *   <li>单一导入输入即 code（如 0110）:code 在字典中存在 → 原样返回(trim);</li>
     *   <li>批量导入输入为模板中文简称（如 一般贸易）:按名称反查字典 → 命中返回对应 code;</li>
     *   <li>两路均未命中（字典缺项/非法值）→ null,宁可置空不落脏值;
     *       展示/漏斗由查询侧按 code 翻译（对齐电子报关单列表 tradeModeCode/tradeMode 先例）。</li>
     * </ul>
     * 名称反查基准固定为中文（Locale.CHINA）:字典 dict_label 的基准语言是中文,归一与操作者语言无关——
     * 若走 currentLocale(),英文用户批量导入时映射的 value 已译成英文,模板中文简称反查会 miss 导致误存 null。
     * 名称反查在映射上线性遍历:海关字典量级最多百余条,单票导入逐字段一次调用无性能问题;
     * 同名多 code 时取遍历到的首个（字典数据本身无同名,防御口径）。
     *
     * @param dictType   海关字典类型（DictDataEnum.CUSTOMS_*）
     * @param codeOrName 字典代码或中文简称,可为 null/空白
     * @return 字典标准 code;入参空白或字典未命中返回 null
     */
    private String dictCodeOrNull(DictDataEnum dictType, String codeOrName) {
        if (CharSequenceUtil.isBlank(codeOrName)) {
            return null;
        }
        String input = codeOrName.trim();
        Map<String, String> dictMap = dictTypeService.dictDataI18nKeyMap(dictType.getDictType(), java.util.Locale.CHINA);
        // code 正向命中（key 即 code）
        if (dictMap.containsKey(input)) {
            return input;
        }
        // 名称反查（value=中文简称 → code）
        for (Map.Entry<String, String> entry : dictMap.entrySet()) {
            if (input.equals(entry.getValue())) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** 监管方式（customs_trade）入库归一,详见 {@link #dictCodeOrNull} */
    public String customsTradeCodeOrNull(String codeOrName) {
        return dictCodeOrNull(DictDataEnum.CUSTOMS_TRADE, codeOrName);
    }

    /** 运输方式（customs_transport）入库归一,详见 {@link #dictCodeOrNull} */
    public String customsTransportCodeOrNull(String codeOrName) {
        return dictCodeOrNull(DictDataEnum.CUSTOMS_TRANSPORT, codeOrName);
    }

    /** 征免方式（customs_levy_mode）入库归一,详见 {@link #dictCodeOrNull} */
    public String customsLevyModeCodeOrNull(String codeOrName) {
        return dictCodeOrNull(DictDataEnum.CUSTOMS_LEVY_MODE, codeOrName);
    }

    /** 成交方式（customs_deal_mode）入库归一,详见 {@link #dictCodeOrNull} */
    public String customsDealModeCodeOrNull(String codeOrName) {
        return dictCodeOrNull(DictDataEnum.CUSTOMS_DEAL_MODE, codeOrName);
    }

    /** 包装种类入库归一，仅接受海关两位代码。 */
    public String customsPackagingTypeCodeOrNull(String codeOrName) {
        String code = dictCodeOrNull(DictDataEnum.CUSTOMS_PACKAGING_TYPE, codeOrName);
        return code != null && code.matches("[0-9]{2}") ? code : null;
    }

    /** 征免性质（customs_levy_type）入库归一,详见 {@link #dictCodeOrNull} */
    public String customsLevyTypeCodeOrNull(String codeOrName) {
        return dictCodeOrNull(DictDataEnum.CUSTOMS_LEVY_TYPE, codeOrName);
    }

    /**
     * 海关字典 code → 展示名称映射（漏斗选项/列表翻译用）：
     * 按当前用户语言返回（中文环境 label 原样、英文环境经 dict_en.json 翻译,对齐电子报关单
     * tradeModeFunnel 先例）;字典缺项的 code 不在映射中,调用方应保留原值展示（兼容存量数据）。
     *
     * @param dictType 海关字典类型（DictDataEnum.CUSTOMS_*）
     * @return code → 当前语言名称 的映射
     */
    public Map<String, String> dictLabelMap(DictDataEnum dictType) {
        return dictTypeService.dictDataI18nKeyMap(dictType.getDictType(), UserLocaleContextHolder.getLocale());
    }
}
