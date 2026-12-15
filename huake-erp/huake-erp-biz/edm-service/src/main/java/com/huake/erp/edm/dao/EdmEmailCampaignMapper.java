package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.entity.EdmEmailCampaignSearchVo;
import com.huake.erp.model.edm.entity.EdmEmailCampaign;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;


/**
 * 邮件营销活动表(EdmEmailCampaign)表数据库访问层
 *
 * @author makejava
 * @since 2024-07-03
 */
@Mapper
public interface EdmEmailCampaignMapper extends BaseMapper<EdmEmailCampaign> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    EdmEmailCampaign getEdmEmailCampaignById(@Param("id") Long id);

    Page<EdmEmailCampaign> getPage(Page<EdmEmailCampaign> page, @Param("condition") EdmEmailCampaignSearchVo searchVo);

    @InterceptorIgnore(tenantLine = "true")
    boolean updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @InterceptorIgnore(tenantLine = "true")
    boolean updateLastReply(@Param("id") Long id, @Param("reply") String reply, @Param("status") Integer status);

    @InterceptorIgnore(tenantLine = "true")
    void updateSendTimeType(@Param("id") Long id, @Param("status") int status);


    //new LambdaQueryWrapper<EdmEmailCampaign>().eq(EdmEmailCampaign::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
    //                .eq(EdmEmailCampaign::getSendTimeType, 1).between(EdmEmailCampaign::getSendTime, dateBeforeAddingMinute, dateAfterAddingMinute)
    @InterceptorIgnore(tenantLine = "true")
    List<EdmEmailCampaign> selectAllList();

    List<EdmEmailCampaign> selectAllList(@Param("startTime") Date dateBeforeAddingMinute, @Param("endTime") Date dateAfterAddingMinute);
}
