package com.huake.erp.message.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.ClientTypeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.config.MessageConfig;
import com.huake.erp.message.vo.PopupMessage;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.async.DeferredResult;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Set;

import static com.huake.erp.model.base.enums.RedisDataKeyEnum.ONLINE_USERS;
import static com.huake.erp.model.base.enums.RedisDataKeyEnum.getRealKey;

/**
 * @author wangkai
 * @since 2023-07-13
 */
@Slf4j
@Service
public class MessageService {

    @Resource(name = "messageTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Resource
    private MessageInfoLangCommonService messageInfoLangCommonService;

    @Resource
    private MessageConfig messageConfig;

    private static final Long DEFERRED_TIMEOUT = 30L * 1000L;

    private static final Long REDIS_TIMEOUT = 20L;

    private static final Long FAULT_TOLERANCE_INTERVAL = 10L;

    @Value("${spring.redis.redisScanCount:3000}")
    private Long redisScanCount;

    /**
     * 消息轮询
     *
     * @return DeferredResult
     */
    public DeferredResult<BaseResult<List<PopupMessage>>> polling(HttpServletRequest request) {

        SecurityUserInfo user = SecurityUtil.getUser();
        String clientType = ClientTypeUtil.getClientType(request);
        // 长轮询 30秒
        DeferredResult<BaseResult<List<PopupMessage>>> output = new DeferredResult<>(DEFERRED_TIMEOUT);
        threadPoolTaskExecutor.submit(() -> output.setResult(BaseResult.ofSuccess(listTemporary(user, request))));

        // redis 用户在线永远设置原始用户，即：A用户登陆，redis在线用户记录A用户，A用户切换B用户，redis在线用户依然记录A用户
        SecurityUserInfo originalUser = user.getOriginalUser();
        // redis 设置原始用户续期
        if (!originalUser.getIsTenantAdmin()) {
            RedisDataKeyEnum redisDataKeyEnum = ONLINE_USERS;
            String realKey = getRealKey(redisDataKeyEnum, originalUser.getTenantId(), originalUser.getAccountId());
            RedisUtil.hashSet(realKey, clientType, originalUser.getUserId(), redisDataKeyEnum.getExpire());
        }

        output.onTimeout(() -> {
//            log.error("polling time out user={}", user.getUserId());
            output.setResult(BaseResult.ofSuccess(Lists.newArrayList()));
        });
        output.onError(t -> {
//            log.error("polling error user={}", user.getUserId());
            output.setResult(BaseResult.ofSuccess(Lists.newArrayList()));
        });
        return output;
    }

    /**
     * 获取临时消息
     *
     * @param user    用户信息
     * @param request
     * @return 消息列表
     */
    public List<PopupMessage> listTemporary(SecurityUserInfo user, HttpServletRequest request) {
        String key = RedisDataKeyEnum.MESSAGE_TEMPORARY.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId());
        List<PopupMessage> messages = RedisUtil.listLeftPop(key, 10);

        // 获取审批消息
        if (messages.size() < NumberConstants.TEN) {
            key = RedisDataKeyEnum.MESSAGE_TEMPORARY.getRealKey(user.getTenantId(), user.getAccountId());
            messages.addAll(RedisUtil.listLeftPop(key, NumberConstants.TEN - messages.size()));
        }

        // 多语言设置
        messageInfoLangCommonService.setMessageLangInfo(messages,
                PopupMessage::getMessageId, PopupMessage::setMsgTitle, PopupMessage::setMsgContent, request);

        // 如果消息为空，则等待5秒 重试一次
//        if (CollUtil.isEmpty(messages)) {
//            ThreadUtil.sleep(5000L);
//            messages = RedisUtil.listLeftPop(key, 10);
//        }
        return messages;
    }

    /**
     * 查询redis连接超时时间
     *
     * @return 超时时间 单位:秒
     */
    private Long getRedisTimeout() {
        String str = messageConfig.getRedisTimeout();
        if (CharSequenceUtil.isBlank(str)) {
            return REDIS_TIMEOUT;
        }
        long timeout;
        if (str.trim().endsWith("s")) {
            timeout = Long.parseLong(str.replace("s", ""));
        } else {
            timeout = Long.parseLong(str);
        }
        // 系统配置的超时时间减容错间隔时间作为消息超时时间
        return timeout - FAULT_TOLERANCE_INTERVAL;
    }

    public BaseResult<Boolean> mobilePolling(HttpServletRequest request) {
        // redis 用户在线永远设置原始用户，即：A用户登陆，redis在线用户记录A用户，A用户切换B用户，redis在线用户依然记录A用户
        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        String clientType = ClientTypeUtil.getClientType(request);

        // redis 设置原始用户续期
        if (Boolean.FALSE.equals(originalUser.getIsTenantAdmin())) {
            // 先续期，防止刚好过期导致统计当前在线用户数缺少当前用户
            RedisDataKeyEnum redisDataKeyEnum = ONLINE_USERS;
            String realKey = getRealKey(redisDataKeyEnum, originalUser.getTenantId(), originalUser.getAccountId());
            RedisUtil.hashSet(realKey, clientType, originalUser.getUserId(), redisDataKeyEnum.getExpire());

            // 获取当前所有在线用户数，对比是否超出阈值，超出则返回false
            Integer tenantUserCount = originalUser.getTenantUserCount();
            Set<String> keys = RedisUtil.getScanKeys(getRealKey(ONLINE_USERS, originalUser.getTenantId()), RedisUtil.LikeType.ONLINE_DEFINED, redisScanCount);
            if (keys.size() > tenantUserCount) {
                RedisUtil.hashDelByKeyAndHashKey(getRealKey(ONLINE_USERS, originalUser.getTenantId(), originalUser.getAccountId()), clientType);
                return BaseResult.ofFail(AuthErrorCode.USER_COUNT_OUT);
            }

        }

        return BaseResult.ofSuccess();
    }
}
