package com.huake.erp.job.jobhandler.business;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.message.service.DelayedMessagePushService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.DelayedMessagePush;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.i18n.I18nParam;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * @author jiangzc
 * @since 2025-11-20
 */
@Slf4j
@Component
public class MorningMessagePushJob {

    // 最大重试次数（建议配置到 application.yml）
    private static final int MAX_RETRY_COUNT = 3;

    @Resource
    private DelayedMessagePushService delayedMessagePushService;

    @XxlJob("morningMessagePushJob")
    public void morningMessagePush() {
        Date now = new Date();
        XxlJobHelper.log("早间延迟消息推送任务开始");
        log.info("早间延迟消息推送任务开始，执行时间：{}", DateUtil.format(now, DatePattern.NORM_DATETIME_MS_FORMAT));

        int totalProcessed = 0;

        List<DelayedMessagePush> batch;
        do {
            batch = delayedMessagePushService.getPendingMessages(now); // 仍查 status=0
            log.info("早间延迟消息推送任务开始-- 查询到 {} 条待处理消息", batch.size());
            if (CollUtil.isEmpty(batch)) {
                break;
            }

            List<DelayedMessagePush> successList = new ArrayList<>();
            List<DelayedMessagePush> permanentFailList = new ArrayList<>();

            for (DelayedMessagePush msg : batch) {
                try {
                    MessageKeyEnum key = MessageKeyEnum.valueOf(msg.getMessageKey());
                    MessagePushParam param = buildMessagePushParam(msg);
                    MessagePushUtil.asyncPushMessage(key, param);

                    // 推送成功
                    msg.setStatus(1);
                    successList.add(msg);

                } catch (Exception e) {
                    int newRetryCount = msg.getRetryCount() + 1;
                    log.warn("消息推送失败，重试次数: {}/{}，id={}", newRetryCount, MAX_RETRY_COUNT, msg.getId(), e);
                    if (newRetryCount >= MAX_RETRY_COUNT) {
                        // 超过最大重试次数 → 永久失败
                        msg.setStatus(2);
                        msg.setRetryCount(newRetryCount);
                        permanentFailList.add(msg);
                    } else {
                        // 更新重试次数，但保持 status=0（下次继续推）
                        msg.setRetryCount(newRetryCount);
                        // 注意：仍需更新 DB 中的 retry_count！
                        permanentFailList.add(msg); // 复用列表，实际是“需更新 retry_count 的消息”
                    }
                }
            }

            // 批量更新：成功 + 失败（含 retry_count 更新）
            List<DelayedMessagePush> allToUpdate = new ArrayList<>();
            allToUpdate.addAll(successList);
            allToUpdate.addAll(permanentFailList);

            if (CollUtil.isNotEmpty(allToUpdate)) {
                delayedMessagePushService.batchUpdateStatusAndRetry(allToUpdate);
            }

            totalProcessed += batch.size();
            try {
                Thread.sleep(50);
            } catch (InterruptedException ignored) {
            }
        } while (batch.size() == 1000);

        XxlJobHelper.log("早间消息推送任务整体结束，共处理 {} 条", totalProcessed);
        log.info("早间消息推送任务整体结束，共处理 {} 条", totalProcessed);
    }

    private MessagePushParam buildMessagePushParam(DelayedMessagePush msg) {
        MessagePushParam param = new MessagePushParam();
        param.setToIds(new HashSet<>(JSONUtil.toList(msg.getToIdsJson(), Long.class)));
        param.setOrgId(msg.getOrgId());
        param.setTenantId(msg.getTenantId());

        Object[] args = JSONUtil.parseArray(msg.getBodyParamJson()).toArray();
        Object[] convertedArgs = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            I18nParam i18nParam = convertJsonToClass(args[i], I18nParam.class);
            if (Objects.nonNull(i18nParam)) {
                convertedArgs[i] = i18nParam;
            } else {
                convertedArgs[i] = args[i];
            }
        }
        param.setBodyParam(new MessageBodyParam(convertedArgs));

        param.setMessageJumpParamVos(
                JSONUtil.toList(msg.getJumpParamsJson(), MessageJumpParamVo.class)
        );
        return param;
    }

    /**
     * 使用 Jackson 判断 JSON 数据是否属于某个类
     *
     * @param object JSON 数据
     * @param clazz  目标类
     * @return 是否转换了数据 null 没有转换 有数据 转换了
     */
    public static <T> T convertJsonToClass(Object object, Class<T> clazz) {
        if (Objects.isNull(object) || !(object instanceof JSONObject jsonObject)) {
            return null;
        }
        try {
            return JSON.parseObject(jsonObject.toString(), clazz);
        } catch (Exception e) {
            // 捕获 JsonMappingException, JsonParseException 等所有异常
            return null;
        }
    }

}
