package com.huake.erp.message.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.message.dao.MessageTemplateMapper;
import com.huake.erp.message.entity.MessageTemplate;
import com.huake.erp.message.vo.MessageKeyVo;
import com.huake.erp.message.vo.MessageTemplateSearchVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 消息模板表(MessageTemplate)表服务实现类
 *
 * @author sunxk
 * @since 2023-07-21
 */
@Service
public class MessageTemplateService extends ServiceImpl<MessageTemplateMapper, MessageTemplate> {

    @Resource
    private MessageTemplateMapper messageTemplateMapper;

    /**
     * 通过ID查询单条数据
     *
     * @param templateKey 主键
     * @return 实例对象
     */
    public MessageTemplate queryByKey(String templateKey) {
        LambdaQueryWrapper<MessageTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageTemplate::getMessageKey, templateKey);
        return messageTemplateMapper.selectOne(wrapper);
    }


    /**
     * 通过ID查询单条数据
     *
     * @param templateId 主键
     * @return 实例对象
     */
    public BaseResult<MessageTemplate> queryById(Long templateId) {
        MessageTemplate template = getTemplateById(templateId);
        String messageKey = template.getMessageKey();
        MessageKeyEnum enumByKey = MessageKeyEnum.getEnumByKey(messageKey);
        if (Objects.nonNull(enumByKey)) {
            template.setIsJump(enumByKey.getIsJump());
            BizSourceBillTypeEnum billTypeEnum = enumByKey.getBillTypeEnum();
            if (Objects.nonNull(billTypeEnum)) {
                template.setBillType(billTypeEnum.getValue());
                template.setBillTypeDesc(billTypeEnum.getDesc());
            }
        }
        return BaseResult.ofSuccess(template);
    }

    private MessageTemplate getTemplateById(Long templateId) {
        MessageTemplate messageTemplate = messageTemplateMapper.selectById(templateId);
        if (ObjectUtil.isNull(messageTemplate)) {
            throw new ServiceException(AdminErrorCode.MESSAGE_TEMPLATE_NOT_EXIST);
        }
        return messageTemplate;
    }


    /**
     * 分页查询
     *
     * @param searchVo 查询条件
     * @return 查询结果
     */
    public BaseResult<Page<MessageTemplate>> getPage(MessageTemplateSearchVo searchVo) {
        Page<MessageTemplate> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        return BaseResult.ofSuccess(messageTemplateMapper.getPage(page, searchVo));
    }

    /**
     * 新增数据
     *
     * @param messageTemplate 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> insert(MessageTemplate messageTemplate) {
        MessageTemplate template = queryByKey(messageTemplate.getMessageKey());
        if (Objects.nonNull(template)) {
            throw new ServiceException(AdminErrorCode.MESSAGE_TEMPLATE_KEY_EXIST, messageTemplate.getMessageKey());
        }
        messageTemplateMapper.insert(messageTemplate);
        return BaseResult.ofSuccess(messageTemplate);
    }

    /**
     * 修改数据
     *
     * @param messageTemplate 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> update(MessageTemplate messageTemplate) {
        MessageTemplate template = getTemplateById(messageTemplate.getTemplateId());
        if (!messageTemplate.getMessageKey().equals(template.getMessageKey())
                || !messageTemplate.getMessageType().equals(template.getMessageType())) {
            return BaseResult.ofFail(AdminErrorCode.MSG_TEMPLATE_TYPE_AND_MSG_KEY_CANNOT_MODIFIED);
        }
        BeanUtil.copyProperties(messageTemplate, template);
        return BaseResult.ofSuccess(messageTemplateMapper.updateById(messageTemplate));
    }

    /**
     * 通过主键删除数据
     *
     * @param ids 主键
     * @return 是否成功
     */
    public BaseResult<Object> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        return BaseResult.ofSuccess(baseMapper.deleteByIds(ids));
    }


    /**
     * 获取消息key列表
     *
     * @return #{@link DownListVo}
     */
    public BaseResult<List<MessageKeyVo>> getMessageKeyList() {
        List<MessageKeyVo> list = new ArrayList<>();
        for (MessageKeyEnum keyEnum : MessageKeyEnum.values()) {
            Integer typeEnumValue = null;
            String typeEnumDesc = null;
            BizSourceBillTypeEnum billTypeEnum = keyEnum.getBillTypeEnum();
            if (Objects.nonNull(billTypeEnum)) {
                typeEnumValue = billTypeEnum.getValue();
                typeEnumDesc = billTypeEnum.getDesc();
            }
            MessageKeyVo downListVo = new MessageKeyVo(keyEnum.getMsgKey(), keyEnum.getMsgTitle(), keyEnum.getIsJump(),
                    typeEnumValue, typeEnumDesc);
            list.add(downListVo);
        }
        return BaseResult.ofSuccess(list);
    }


}

