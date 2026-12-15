package com.huake.erp.user.util;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.message.enums.MessagePushEnum;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.user.entity.SysLoginLog;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.Collections;
import java.util.Date;

/**
 * 排序服务类
 *
 * @author heyangyang
 * @since 2023-10-07
 */
@Slf4j
public final class UserMessagePushUtil {

    private UserMessagePushUtil() {
    }

    /**
     * 用户资料刷新消息推送
     */
    public static void userRefreshPushMessage(Collection<Long> userIds, Long orgId, Long tenantId) {
        try {
            Object[] contentParams = {DateUtil.format(new Date(), "yyyy/MM/dd HH:mm:ss")};
            MessagePushParam pushParam = new MessagePushParam(userIds, tenantId, orgId);
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setIsPersistence(Boolean.FALSE);
            pushParam.setPushType(MessagePushEnum.AUTH_PUSH.getKey());
            //用户资料刷新提示
            MessagePushUtil.asyncPushNoTemplateMessage(MessageKeyEnum.USER_REFRESH_MSG, pushParam);
        } catch (Exception e) {
            log.error("=======================用户资料刷新消息推送异常=======================", e);
        }
    }

    /**
     * 风险登录预警消息推送
     */
    public static void riskLoginWarningPushMessage(SysLoginLog loginLog) {
        try {
            // 模板为 %s%s，省市相同（如「北京市北京市」）时只保留一个
            String region = formatRegion(loginLog.getProvince(), loginLog.getCity());
            Object[] contentParams = {DateUtil.format(loginLog.getLoginDate(), "yyyy/MM/dd HH:mm:ss"),
                    loginLog.getIp(), region, ""};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(loginLog.getUserId()), loginLog.getTenantId(), loginLog.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            //您的登录IP已经发生变化!上次登录时间为%s登录IP为%s(%s%s)。
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.RISK_LOGIN_MSG, pushParam);
        } catch (Exception e) {
            log.error("=======================风险登录预警消息推送异常=======================", e);
        }
    }

    /**
     * 拼接登录告警中的归属地文案，省市相同（如「北京市北京市」）时只保留一个，null 安全。
     *
     * @param province 省份
     * @param city     城市
     * @return 归属地文案
     */
    public static String formatRegion(String province, String city) {
        String p = CharSequenceUtil.blankToDefault(province, "");
        String c = CharSequenceUtil.blankToDefault(city, "");
        return p.equals(c) ? p : p + c;
    }

}
