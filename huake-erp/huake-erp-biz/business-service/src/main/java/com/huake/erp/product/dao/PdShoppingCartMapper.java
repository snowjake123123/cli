package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.product.entity.PdShoppingCart;
import com.huake.erp.product.vo.req.PdShoppingCartPageReqVo;
import com.huake.erp.product.vo.resp.PdShoppingCartRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 扫码购物车 Mapper 接口
 *
 * @author erp
 * @since 2024-03-09
 */
@Mapper
public interface PdShoppingCartMapper extends BaseMapper<PdShoppingCart> {

    /**
     * 查询用户的购物车列表
     *
     * @param userId   用户ID
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @return 购物车列表
     */
    List<PdShoppingCart> selectByUserId(@Param("userId") Long userId, 
                                        @Param("tenantId") Long tenantId, 
                                        @Param("orgId") Long orgId);

    /**
     * 统计用户购物车商品数量
     *
     * @param userId   用户ID
     * @param tenantId 租户ID
     * @param orgId    组织ID
     * @return 商品数量
     */
    Integer countByUserId(@Param("userId") Long userId, 
                          @Param("tenantId") Long tenantId, 
                          @Param("orgId") Long orgId);

    /**
     * 清空用户购物车
     *
     * @param userId   用户 ID
     * @param tenantId 租户 ID
     * @param orgId    组织 ID
     * @return 影响行数
     */
    int clearByUserId(@Param("userId") Long userId, 
                      @Param("tenantId") Long tenantId, 
                      @Param("orgId") Long orgId);
    
    /**
     * 分页查询用户的购物车列表
     *
     * @param page      分页数据
     * @param pageReqVo 请求数据
     * @return 购物车列表
     */
    Page<PdShoppingCartRespVo> page(
            @Param("page") Page<PdShoppingCartRespVo> page,
            @Param("selVo") PdShoppingCartPageReqVo pageReqVo);

}
