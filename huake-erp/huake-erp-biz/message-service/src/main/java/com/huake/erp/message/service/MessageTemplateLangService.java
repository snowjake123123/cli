package com.huake.erp.message.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.message.dao.MessageTemplateLangMapper;
import com.huake.erp.message.entity.MessageTemplateLang;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 消息模板英文表 服务实现类
 *
 * @author heyangyang
 * @since 2025-09-22
 */
@Service
public class MessageTemplateLangService extends ServiceImpl<MessageTemplateLangMapper, MessageTemplateLang> implements IService<MessageTemplateLang> {

    /**
     * 根据模板id查询模板语言
     *
     * @param templateId 模板id
     * @return 模板语言
     */
    public List<MessageTemplateLang> getTemplateLangByTemplateId(Long templateId) {
        if (Objects.isNull(templateId)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<MessageTemplateLang> queryWrapper = new LambdaQueryWrapper<MessageTemplateLang>()
                .eq(MessageTemplateLang::getTemplateId, templateId);
        return list(queryWrapper);
    }
}
