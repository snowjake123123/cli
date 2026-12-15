package com.huake.erp.message.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.message.entity.MessageTemplate;
import com.huake.erp.message.vo.MessageTemplateSearchVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 消息模板表(MessageTemplate)表数据库访问层
 *
 * @author sunxk
 * @since 2023-07-21
 */
@Mapper
public interface MessageTemplateMapper extends BaseMapper<MessageTemplate> {


    /**
     * 分页查询消息模板
     *
     * @param page     分页条件
     * @param searchVo 查询条件
     * @return #{@link MessageTemplate}
     */
    Page<MessageTemplate> getPage(Page<MessageTemplate> page, @Param("condition") MessageTemplateSearchVo searchVo);

}

