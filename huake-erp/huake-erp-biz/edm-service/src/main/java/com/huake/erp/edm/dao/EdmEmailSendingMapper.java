package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.entity.EdmEmailCampaignSearchVo;
import com.huake.erp.model.edm.entity.EdmEmailSending;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;

/**
 * 邮件营销活动发送记录表(EdmEmailSending)表数据库访问层
 *
 * @author makejava
 * @since 2024-07-03
 */
@Mapper
public interface EdmEmailSendingMapper extends BaseMapper<EdmEmailSending> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    EdmEmailSending getEdmEmailSendingById(@Param("id") Long id);

    Page<EdmEmailSending> getPage(Page<EdmEmailSending> page, @Param("condition") EdmEmailCampaignSearchVo searchVo);

    @InterceptorIgnore(tenantLine = "true")
    int updateSendStatus(@Param("sending") EdmEmailSending sending);

    @InterceptorIgnore(tenantLine = "true")
    int updateOpenStatus(@Param("sendId") Long sendId, @Param("openStatus") int openStatus, @Param("openTime") Date openTime);
}

