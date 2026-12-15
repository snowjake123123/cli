package com.huake.erp.message.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.message.dao.MessageJumpMapper;
import com.huake.erp.message.entity.MessageJump;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 消息跳转表 服务实现类
 *
 * @author heyangyang
 * @since 2024-09-30
 */
@Service
public class MessageJumpService extends ServiceImpl<MessageJumpMapper, MessageJump> implements IService<MessageJump> {

    /**
     * 根据消息id获取跳转信息
     *
     * @param messageIdList 消息id列表
     * @return 跳转信息列表
     */
    public List<MessageJump> getJumpByMessageIdList(List<Long> messageIdList) {
        if (CollUtil.isEmpty(messageIdList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<MessageJump> queryWrapper = new LambdaQueryWrapper<MessageJump>()
                .in(MessageJump::getMessageId, messageIdList);
        return list(queryWrapper);
    }

    public List<MessageJump> getTemplateIdByBillIdAndBillType(List<Long> objectIds, Integer objectType) {
        if (CollUtil.isEmpty(objectIds)) {
            return Lists.newArrayList();
        }
        return list(new LambdaQueryWrapper<MessageJump>().in(MessageJump::getBillId, objectIds)
                .eq(MessageJump::getBillType, objectType));
    }
}
