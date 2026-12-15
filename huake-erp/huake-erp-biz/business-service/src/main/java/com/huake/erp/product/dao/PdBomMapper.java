package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.product.entity.PdBom;
import com.huake.erp.product.vo.req.PdBomPageReqVo;
import com.huake.erp.product.vo.req.PdBomProductPageReqVo;
import com.huake.erp.product.vo.resp.PdBomPageVo;
import com.huake.erp.product.vo.resp.PdBomProductPageVo;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * bom基本信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Mapper
public interface PdBomMapper extends JhBaseMapper<PdBom> {

    /**
     * 分页查询
     *
     * @param page  分页参数
     * @param reqVo 查询参数
     * @return 结果
     */
    Page<PdBomPageVo> page(@Param("page") Page<PdBomPageVo> page, @Param("reqVo") PdBomPageReqVo reqVo);

    /**
     * 获取BOM信息
     *
     * @param bomId bomId
     * @return 结果
     */
    Integer countOtherBomInfo(@Param("bomId") Long bomId, @Param("pdId") Long pdId, @Param("pdIdList") List<Long> pdIdList, @Param("orgId") Long orgId);

    /**
     * 漏斗创建人
     *
     * @param reqVo 查询参数
     * @return 创建人
     */
    List<SysUser> funnerCreator(@Param("reqVo") PdBomPageReqVo reqVo);

    /**
     * 产品获取BOM分页信息
     *
     * @param page  分页参数
     * @param reqVo 获取参数
     * @return 结果
     */
    Page<PdBomProductPageVo> productPage(@Param("page") Page<PdBomProductPageVo> page, @Param("reqVo") PdBomProductPageReqVo reqVo);

    /**
     * 漏斗产品创建人
     *
     * @param reqVo 查询条件
     * @return 创建人
     */
    List<SysUser> funnelProductCreator(@Param("reqVo") PdBomProductPageReqVo reqVo);

    /**
     * 获取启用的BOM编码信息
     *
     * @param skuPdId  产品SkuId
     * @param orgId 组织id
     * @return 结果
     */
    List<PdBom> listEnableBySkuPdId(@Param("skuPdId") Long skuPdId, @Param("orgId") Long orgId);
}
