package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpCarrierServiceItem;
import com.huake.erp.bp.vo.req.BpCarrierServiceItemReqVo;
import com.huake.erp.bp.vo.resp.BpCarrierServiceItemPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-05
 */
@Mapper
public interface BpCarrierServiceItemMapper extends BaseMapper<BpCarrierServiceItem> {

    /**
     * 根据承运商id查询服务项目列表
     *
     * @param carrierServiceItemReqVo 查询参数接受对象
     * @param page                    分页模型
     * @return 服务项目列表
     */
    Page<BpCarrierServiceItemPageVo> findList(Page<BpCarrierServiceItemPageVo> page,
                                              @Param("item") BpCarrierServiceItemReqVo carrierServiceItemReqVo);

    /**
     * 根据承运商id查询服务项目列表
     *
     * @param carrierServiceItemReqVo 查询参数接受对象
     * @return 服务项目列表
     */
    List<BpCarrierServiceItemPageVo> findList(@Param("item") BpCarrierServiceItemReqVo carrierServiceItemReqVo);

    /**
     * 根据id获取服务项目信息
     *
     * @param id 服务项目id
     * @return 服务项目信息
     */
    BpCarrierServiceItemPageVo getById(@Param("id") String id);
}
