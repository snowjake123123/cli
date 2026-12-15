package com.huake.erp.message.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.message.dao.DelayedMessagePushMapper;
import com.huake.erp.message.vo.DelayedMessagePush;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-19
 */
@Service
public class DelayedMessagePushService extends ServiceImpl<DelayedMessagePushMapper, DelayedMessagePush> {


    public void saveDelayedMessage(MessageKeyEnum messageKey, MessagePushParam param, Date scheduledTime) {
        DelayedMessagePush record = new DelayedMessagePush();
        record.setMessageKey(messageKey.name());
        record.setBodyParamJson(JSONUtil.toJsonStr(param.getBodyParam().getArgs()));
        record.setToIdsJson(JSONUtil.toJsonStr(new ArrayList<>(param.getToIds())));
        record.setOrgId(param.getOrgId());
        record.setTenantId(param.getTenantId());
        record.setJumpParamsJson(JSONUtil.toJsonStr(param.getMessageJumpParamVos()));
        record.setScheduledTime(scheduledTime);
        record.setCreatedTime(new Date());
        record.setStatus(0);
        this.save(record);
    }

    public List<DelayedMessagePush> getPendingMessages(Date now) {
        return baseMapper.selectPendingMessages(now);
    }

    public void batchUpdateStatusAndRetry(List<DelayedMessagePush> allToUpdate) {
        baseMapper.batchUpdateStatusAndRetry(allToUpdate);
    }
}
