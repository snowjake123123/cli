package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.EdmEmailCampaignCustomer;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件营销活动客群表(EdmEmailCampaignCustomer)表数据库访问层
 *
 * @author makejava
 * @since 2024-07-03
 */
@Mapper
public interface EdmEmailCampaignCustomerMapper extends BaseMapper<EdmEmailCampaignCustomer> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    EdmEmailCampaignCustomer getEdmEmailCampaignCustomerById(@Param("id") Long id);

    /**
     * 查询指定行数据
     *
     * @param edmEmailCampaignCustomer 查询条件
     * @return 对象列表
     */
    List<EdmEmailCampaignCustomer> getEdmEmailCampaignCustomerList(@Param("edmEmailCampaignCustomer") EdmEmailCampaignCustomer edmEmailCampaignCustomer);

}

