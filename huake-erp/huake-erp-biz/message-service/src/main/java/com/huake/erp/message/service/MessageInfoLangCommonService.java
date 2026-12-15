package com.huake.erp.message.service;

import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.message.entity.MessageInfoLang;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.user.enums.LangEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/**
 * 设置多语言消息
 *
 * @author heyangyang
 * @since 2025-09-22
 */

@Service
public class MessageInfoLangCommonService {

    @Resource
    private MessageInfoLangService messageInfoLangService;

    /**
     * 消息多语言设置
     *
     * @param messageInfoList    消息集合
     * @param messageIdFunc      消息id集合
     * @param messageTitleFunc   消息标题
     * @param messageContentFunc 消息内容
     * @return 集合
     */
    public <T> void setMessageLangInfo(List<T> messageInfoList, ToLongFunction<T> messageIdFunc,
                                       BiConsumer<T, String> messageTitleFunc,
                                       BiConsumer<T, String> messageContentFunc) {
        baseSetData(messageInfoList, messageIdFunc, messageTitleFunc, messageContentFunc, UserLocaleContextHolder.getLocale().getLanguage());
    }

    /**
     * 消息多语言设置
     *
     * @param messageInfoList    消息集合
     * @param messageIdFunc      消息id集合
     * @param messageTitleFunc   消息标题
     * @param messageContentFunc 消息内容
     * @return 集合
     */
    public <T> void setMessageLangInfo(List<T> messageInfoList, ToLongFunction<T> messageIdFunc,
                                       BiConsumer<T, String> messageTitleFunc,
                                       BiConsumer<T, String> messageContentFunc,
                                       HttpServletRequest request) {
        String lang = request.getHeader(CommonConstants.X_LANGUAGE);
        baseSetData(messageInfoList, messageIdFunc, messageTitleFunc, messageContentFunc, lang);
    }

    /**
     * 公共方法设置
     *
     * @param messageInfoList    消息集合
     * @param messageIdFunc      消息id集合
     * @param messageTitleFunc   消息标题
     * @param messageContentFunc 消息内容
     * @param lang               语言
     * @param <T>                泛型
     */
    private <T> void baseSetData(List<T> messageInfoList, ToLongFunction<T> messageIdFunc, BiConsumer<T, String> messageTitleFunc, BiConsumer<T, String> messageContentFunc, String lang) {
        if (LangEnum.localLanguage(lang)) {
            return;
        }

        // 过滤掉null元素
        List<T> validMessageInfoList = messageInfoList.stream()
                .filter(Objects::nonNull)
                .toList();

        if (validMessageInfoList.isEmpty()) {
            return;
        }

        List<Long> messageIdList = validMessageInfoList.stream()
                .map(t -> {
                    try {
                        return messageIdFunc.applyAsLong(t);
                    } catch (Exception e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .boxed()
                .toList();

        if (messageIdList.isEmpty()) {
            return;
        }

        List<MessageInfoLang> messageInfoLangList = messageInfoLangService.queryLangInfoByMessageIdList(messageIdList, lang);

        if (messageInfoLangList == null || messageInfoLangList.isEmpty()) {
            return;
        }

        Map<Long, MessageInfoLang> messageInfoLangMap = messageInfoLangList.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getMessageId() != null)
                .collect(Collectors.toMap(MessageInfoLang::getMessageId, Function.identity(), (oldVal, newVal) -> oldVal));

        for (T r : validMessageInfoList) {
            long messageId = messageIdFunc.applyAsLong(r);
            MessageInfoLang messageInfoLang = messageInfoLangMap.get(messageId);
            if (Objects.nonNull(messageInfoLang)) {
                messageTitleFunc.accept(r, messageInfoLang.getMsgTitle());
                messageContentFunc.accept(r, messageInfoLang.getMsgContent());
            }
        }
    }


}
