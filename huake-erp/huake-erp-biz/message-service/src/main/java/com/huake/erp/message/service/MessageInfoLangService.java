package com.huake.erp.message.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.dao.MessageInfoLangMapper;
import com.huake.erp.message.entity.MessageInfo;
import com.huake.erp.message.entity.MessageInfoLang;
import com.huake.erp.message.entity.MessageTemplateLang;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.user.enums.LangEnum;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 消息内容多语言表 服务实现类
 *
 * @author heyangyang
 * @since 2025-09-22
 */
@Service
public class MessageInfoLangService extends ServiceImpl<MessageInfoLangMapper, MessageInfoLang> implements IService<MessageInfoLang> {

    private static final Pattern BILL_TYPE_PARAM = Pattern.compile("^\\{-?\\d+\\}$");
    private static final MessageSource BILL_TYPE_MESSAGE_SOURCE = createBillTypeMessageSource();

    @Resource
    private MessageTemplateLangService messageTemplateLangService;
    @Resource
    private MessageSource messageSource;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 保存多语言消息
     *
     * @param messageInfo 消息信息
     * @param pushParam   参数
     */
    public void saveBatchLang(MessageInfo messageInfo, MessagePushParam pushParam) {
        List<MessageTemplateLang> templateLangList = messageTemplateLangService.getTemplateLangByTemplateId(messageInfo.getTemplateId());
        if (CollUtil.isEmpty(templateLangList)) {
            return;
        }

        List<MessageInfoLang> insertBatch = CollUtil.newArrayList();
        for (MessageTemplateLang templateLang : templateLangList) {
            MessageInfoLang messageInfoLang = new MessageInfoLang();
            messageInfoLang.setMessageId(messageInfo.getMessageId());
            messageInfoLang.setLang(templateLang.getLang());
            messageInfoLang.setMsgTitle(templateLang.getMessageTitle());
            MessageBodyParam bodyParam = pushParam.getBodyParam();
            String msgContent = formatTemplate(templateLang.getMessageContent(), bodyParam.getContentParams(), templateLang.getLang());
            messageInfoLang.setMsgContent(msgContent);
            messageInfoLang.setMsgContent(msgContent);
            insertBatch.add(messageInfoLang);
        }
        baseMapper.insertBatchSomeColumn(insertBatch);
    }

    public Object[] getMessageBody(Object[] contentParams, String lang) {
        Object[] result = new Object[contentParams.length];
        for (int i = 0; i < contentParams.length; i++) {
            Object contentParam = contentParams[i];
            result[i] = contentParam;
            if (contentParam instanceof String param) {
                // 最终替换完成的字符串
                result[i] = convertContentParam(param, lang);
            }

            if (contentParam instanceof I18nParam param) {
                String i18nMessage = i18nConverter.convert(param, lang);
                if (StringUtils.isNotBlank(i18nMessage)) {
                    result[i] = i18nMessage;
                }
            }
        }

        return result;
    }

    /**
     * 消息正文参数转换：形如 {数字} 的占位符是单据类型，优先按 bill_type 资源解析，
     * 避免被 i18n/error-code 的数字错误码 key 抢先命中（200=success）。
     * <p>
     * 这里必须用单独的 bill_type 资源族，不能换成注入的全局 messageSource：
     * I18nConfig 把 error-code 各 bundle 排在 bill_type 之前注册，同一个 key 会先命中错误码文案。
     */
    private String convertContentParam(String param, String lang) {
        if (BILL_TYPE_PARAM.matcher(param).matches()) {
            String key = param.substring(1, param.length() - 1);
            String billName = BILL_TYPE_MESSAGE_SOURCE.getMessage(key, null, null, Locale.forLanguageTag(lang));
            if (billName != null) {
                return billName;
            }
        }
        return i18nConverter.convertStr(param, lang);
    }

    private static MessageSource createBillTypeMessageSource() {
        ReloadableResourceBundleMessageSource source = new ReloadableResourceBundleMessageSource();
        source.setBasename("classpath:i18n/bill_type");
        source.setDefaultEncoding("UTF-8");
        source.setCacheSeconds(3600);
        return source;
    }

    /**
     * 按模板占位符风格渲染消息内容（默认中文）。
     * <p>兼容两种占位符风格：
     * <ul>
     *   <li>索引占位符 <code>{0}、{1}、{2}</code>：使用 {@link CharSequenceUtil#indexedFormat} 渲染；</li>
     *   <li>顺序占位符 <code>{}</code>：使用 {@link CharSequenceUtil#format} 渲染；</li>
     * </ul>
     * 若模板包含索引占位符则优先按索引风格处理，否则按默认顺序风格处理。
     *
     * @param template      消息模板内容
     * @param contentParams 占位参数
     * @return 渲染后的消息文本
     */
    public String formatTemplate(String template, Object[] contentParams) {
        return formatTemplate(template, contentParams, LangEnum.ZH.getLang());
    }

    /**
     * 按模板占位符风格渲染消息内容。
     *
     * @param template      消息模板内容
     * @param contentParams 占位参数
     * @param lang          目标语言
     * @return 渲染后的消息文本
     */
    public String formatTemplate(String template, Object[] contentParams, String lang) {
        if (CharSequenceUtil.isBlank(template)) {
            return template;
        }
        Object[] args = getMessageBody(contentParams, lang);
        // 只要模板中出现 {数字} 即视为索引占位符风格（风控模板使用 {0}{1}…）
        if (template.matches(".*\\{\\d+\\}.*")) {
            return CharSequenceUtil.indexedFormat(template, args);
        }
        return CharSequenceUtil.format(template, args);
    }


    /**
     * 根据消息id查询多语言消息
     *
     * @param messageIdList 消息id集合
     * @param lang          语言
     */
    public List<MessageInfoLang> queryLangInfoByMessageIdList(List<Long> messageIdList, String lang) {
        if (CollUtil.isEmpty(messageIdList) || CharSequenceUtil.isBlank(lang)) {
            return Lists.newArrayList();
        }

        LambdaQueryWrapper<MessageInfoLang> queryWrapper = new LambdaQueryWrapper<MessageInfoLang>()
                .in(MessageInfoLang::getMessageId, messageIdList)
                .eq(MessageInfoLang::getLang, lang);
        return list(queryWrapper);
    }

    public void removeByMessageIds(List<Long> messageIds) {
        baseMapper.delete(new LambdaQueryWrapper<MessageInfoLang>().in(MessageInfoLang::getMessageId, messageIds));
    }
}
