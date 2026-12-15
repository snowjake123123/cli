package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysProductAttribute;
import com.huake.erp.model.system.vo.req.SysProductAttributeReqVo;
import com.huake.erp.model.system.vo.resp.SysProductAttributePageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品属性数据访问接口
 *
 * @author kimi
 * @since 2022-12-22
 **/
@Mapper
public interface SysProductAttributeMapper extends JhBaseMapper<SysProductAttribute> {
    /**
     * 查询列表数据
     *
     * @param attribute 筛选条件
     * @return 查询结果
     */
    List<SysProductAttributePageVo> getProductAttributeList(
            @Param("attribute") SysProductAttributeReqVo attribute);

    /**
     * 分夜查询列表数据
     *
     * @param attribute 筛选条件
     * @param page      分页对象
     * @return 查询结果
     */
    Page<SysProductAttributePageVo> getProductAttributeList(
            @Param("attribute") SysProductAttributeReqVo attribute,
            @Param("page") Page<SysProductAttributePageVo> page);

    /**
     * 查询单条数据
     *
     * @param attributeId 主键
     * @return 查询结果
     */
    SysProductAttributePageVo getProductAttributeById(
            @Param("attributeId") Long attributeId);
}
