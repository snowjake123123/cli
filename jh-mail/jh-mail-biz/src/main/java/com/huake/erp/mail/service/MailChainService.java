package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.mail.dao.MailChainMapper;
import com.huake.erp.mail.entity.MailChain;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 邮件链路 Service
 *
 * @author 杨海生
 * @since 2025-01-27
 */
@Service
public class MailChainService extends ServiceImpl<MailChainMapper, MailChain> {

    /**
     * 根据邮件ID列表物理删除
     *
     * @param mailIds 邮件ID列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<MailChain>().in(MailChain::getMailId, mailIds));
    }
}
