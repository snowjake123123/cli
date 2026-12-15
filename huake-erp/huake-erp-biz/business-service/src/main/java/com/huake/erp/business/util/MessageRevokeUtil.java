package com.huake.erp.business.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.business.vo.resp.MessageBillResp;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.security.model.SimpleUserInfo;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 上游删除，下游单据消息提示
 *
 * @author heyangyang
 * @since 2026-06-01
 */

public class MessageRevokeUtil {

    /**
     * 上游订单变更，下游订单删除消息发送
     *
     * @param bizSourceBillTypeEnum 当前单据消息类型
     * @param billId                订单id
     * @param billCode              订单编号
     * @param userInfo              用户信息
     * @param messageBillRespList   下游单据信息
     */
    public static void pushRevokeMsg(BizSourceBillTypeEnum bizSourceBillTypeEnum, Long billId, String billCode, SimpleUserInfo userInfo, List<MessageBillResp> messageBillRespList) {
        if (ObjectUtil.hasNull(bizSourceBillTypeEnum, billId, billCode) || CollUtil.isEmpty(messageBillRespList)) {
            return;
        }
        List<MessageBillResp> list = messageBillRespList.stream().filter(msg -> !CommonConstants.SYSTEM_BY.equals(msg.getPreparedBy())).toList();
        // 没有制单人，不发送消息
        if (CollUtil.isEmpty(list)) {
            return;
        }
        Map<Integer, List<MessageBillResp>> billTypeMap = list.stream().collect(Collectors.groupingBy(MessageBillResp::getBillType));

        MessagePushParamVo pushParamVo = new MessagePushParamVo();
        pushParamVo.setMessageKeyEnum(MessageKeyEnum.ORDER_DELETE_REVOKE_MSG);
        for (Map.Entry<Integer, List<MessageBillResp>> entry : billTypeMap.entrySet()) {
            Map<Long, List<MessageBillResp>> preparedMap = entry.getValue().stream().collect(Collectors.groupingBy(MessageBillResp::getPreparedBy));
            for (Map.Entry<Long, List<MessageBillResp>> preparedEntry : preparedMap.entrySet()) {
                String code = preparedEntry.getValue().stream().map(MessageBillResp::getBillCode).collect(Collectors.joining(StrPool.COMMA));
                MessagePushParam pushParam = new MessagePushParam();
                pushParam.setToIds(Collections.singleton(preparedEntry.getKey()));
                pushParam.setTenantId(userInfo.getTenantId());
                pushParam.setOrgId(userInfo.getOrgId());
                pushParam.setIsPersistence(true);
                // 消息内容
                MessageBodyParam messageBodyParam = new MessageBodyParam();
                messageBodyParam.setContentParams(new Object[]{userInfo.getRealName(), CommonI18nParamUtil.getCurlyBracesParam(bizSourceBillTypeEnum.getValue()), billCode,
                        CommonI18nParamUtil.getCurlyBracesParam(entry.getKey()), code});
                pushParam.setBodyParam(messageBodyParam);
                // 跳转消息
                MessageJumpParamVo jumpParamVo = new MessageJumpParamVo();
                jumpParamVo.setBillId(billId);
                jumpParamVo.setBillType(bizSourceBillTypeEnum.getValue());
                jumpParamVo.setKeyword(billCode);
                jumpParamVo.setCreateBy(preparedEntry.getKey());
                pushParam.setMessageJumpParamVos(Collections.singletonList(jumpParamVo));
                // 发送消息
                MessagePushUtil.syncPushMessage(MessageKeyEnum.ORDER_DELETE_REVOKE_MSG, pushParam);
            }
        }
    }
}
