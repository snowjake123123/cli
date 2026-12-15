package com.huake.erp.system.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysProductName;
import com.huake.erp.model.system.vo.req.SysProductNameReqVo;
import com.huake.erp.model.system.vo.resp.SysProductNamePageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品名称数据访问接口
 *
 * @author kimi
 * @since 2022-12-22
 **/
@Mapper
public interface SysProductNameMapper extends JhBaseMapper<SysProductName> {
    /**
     * 查询列表
     *
     * @param productName 产品名称
     * @return 查询结果
     */
    List<SysProductNamePageVo> getProductNameList(@Param("productName") SysProductNameReqVo productName);

    /**
     * 查询单条
     *
     * @param productNameId 主键
     * @return 查询结果
     */
    SysProductNamePageVo getProductNameById(
            @Param("productNameId") Long productNameId);
}
