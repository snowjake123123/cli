package com.huake.erp.business.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.google.common.collect.Sets;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import org.apache.commons.compress.utils.Lists;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * 销售变更单处理
 *
 * @author heyangyang
 * @since 2026-03-20
 */

public final class MessageChangeUtil {

    private MessageChangeUtil() {
    }

    // 发消息过滤掉无效的用户信息
    private static final Set<Long> INVALID_USER_IDS = Sets.newHashSet(
            NumberConstants.LONG_ZERO,
            NumberConstants.LONG_ONE,
            NumberConstants.LONG_MINUS_ONE);

    /**
     * 上游引发的下游单据变更
     *
     * @param changeParamVo         变更数据
     * @param paramMap              要变更的数据
     * @param codeFunc              变更的单据编号
     * @param bizSourceBillTypeEnum 单据类型
     * @param <T>                   泛型
     * @return 推送的消息
     */
    public static <T> List<MessagePushParamVo> getMessageChangePush(BizOrderChangeParamVo changeParamVo, Map<Long, List<T>> paramMap,
                                                                    Function<T, Long> idFunc, Function<T, String> codeFunc, Function<T, Long> createUserFunc,
                                                                    BizSourceBillTypeEnum bizSourceBillTypeEnum) {
        List<MessagePushParamVo> pushList = Lists.newArrayList();
        if (CollUtil.isEmpty(paramMap)) {
            return pushList;
        }

        // 组装信息
        for (Map.Entry<Long, List<T>> entry : paramMap.entrySet()) {
            if (Objects.isNull(entry.getKey()) || INVALID_USER_IDS.contains(entry.getKey())) {
                continue;
            }
            String codeStr = CollUtil.join(entry.getValue().stream().map(codeFunc).toList(), StrPool.COMMA);
            Object[] contentParams = {changeParamVo.getPreparedName(), CommonI18nParamUtil.getCurlyBracesParam(changeParamVo.getSourceOrderType()),
                    changeParamVo.getSourceOrderCode(), CommonI18nParamUtil.getCurlyBracesParam(bizSourceBillTypeEnum.getValue()), codeStr};
            MessagePushParam pushParam = new MessagePushParam(CollUtil.toList(entry.getKey()));
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            pushParam.setBodyParam(bodyParam);

            // 跳转数据
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();
            messageJumpParamVos.add(new MessageJumpParamVo(changeParamVo.getSourceOrderId(),
                    changeParamVo.getSourceOrderType(), changeParamVo.getSourceOrderCode(), changeParamVo.getPreparedBy()));
            for (T t : entry.getValue()) {
                messageJumpParamVos.add(new MessageJumpParamVo(idFunc.apply(t), bizSourceBillTypeEnum.getValue(), codeFunc.apply(t), createUserFunc.apply(t)));
            }
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(MessageKeyEnum.ORDER_CHANGE_MSG, pushParam));
        }
        return pushList;
    }

    /**
     * 上游引发的下游单据删除
     *
     * @param changeParamVo         变更数据
     * @param paramMap              要变更的数据
     * @param codeFunc              变更的单据编号
     * @param bizSourceBillTypeEnum 单据类型
     * @param <T>                   泛型
     * @return 推送的消息
     */
    public static <T> List<MessagePushParamVo> getMessageDelPush(BizOrderChangeParamVo changeParamVo, Map<Long, List<T>> paramMap,
                                                                 Function<T, String> codeFunc, BizSourceBillTypeEnum bizSourceBillTypeEnum) {
        List<MessagePushParamVo> pushList = Lists.newArrayList();
        if (CollUtil.isEmpty(paramMap)) {
            return pushList;
        }
        // 组装信息
        for (Map.Entry<Long, List<T>> entry : paramMap.entrySet()) {
            if (Objects.isNull(entry.getKey()) || INVALID_USER_IDS.contains(entry.getKey())) {
                continue;
            }
            String codeStr = CollUtil.join(entry.getValue().stream().map(codeFunc).toList(), StrPool.COMMA);
            Object[] contentParams = {changeParamVo.getPreparedName(), CommonI18nParamUtil.getCurlyBracesParam(changeParamVo.getSourceOrderType()),
                    changeParamVo.getSourceOrderCode(), CommonI18nParamUtil.getCurlyBracesParam(bizSourceBillTypeEnum.getValue()), codeStr};
            MessagePushParam pushParam = new MessagePushParam(CollUtil.toList(entry.getKey()));
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            pushParam.setBodyParam(bodyParam);

            // 跳转数据
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();
            messageJumpParamVos.add(new MessageJumpParamVo(changeParamVo.getSourceOrderId(),
                    changeParamVo.getSourceOrderType(), changeParamVo.getSourceOrderCode(), changeParamVo.getPreparedBy()));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(MessageKeyEnum.ORDER_DELETE_MSG, pushParam));
        }
        return pushList;
    }
}
