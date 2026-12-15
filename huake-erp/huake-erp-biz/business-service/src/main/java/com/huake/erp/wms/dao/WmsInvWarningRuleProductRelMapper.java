package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsInvWarningRuleProductRel;
import com.huake.erp.wms.vo.resp.WmsInvWarningRuleRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 库存预警规则-产品关联表(WmsInvWarningRuleProductRel)表数据库访问层
 *
 * @author system
 * @since 2023-04-03
 */
@Mapper
public interface WmsInvWarningRuleProductRelMapper extends BaseMapper<WmsInvWarningRuleProductRel> {

    /**
     * 批量添加规则-产品关联
     *
     * @param list 关联列表
     * @return 影响行数
     */
    Integer batchAddWarningProducts(@Param("list") List<WmsInvWarningRuleProductRel> list);

    /**
     * 删除规则-产品关联
     *
     * @param ruleId 规则ID
     * @param pdId   产品ID
     * @return 影响行数
     */
    Integer deleteWarningProduct(@Param("ruleId") Long ruleId, @Param("pdId") Long pdId);

    /**
     * 根据规则ID删除所有关联产品
     *
     * @param ruleId 规则ID
     * @return 影响行数
     */
    Integer deleteAllProductsByRuleId(@Param("ruleId") Long ruleId);

    /**
     * 根据规则ID查询关联产品ID列表
     *
     * @param ruleId 规则ID
     * @return 产品ID列表
     */
    List<Long> queryProductIdsByRuleId(@Param("ruleId") Long ruleId);

    /**
     * 查询规则下的产品信息列表（关联产品表）
     *
     * @param ruleId 规则ID
     * @return 产品信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvWarningRuleRespVo.ProductInfo> queryProductsByRuleId(@Param("ruleId") Long ruleId);

    /**
     * 查询规则下的产品信息列表（关联产品表，分页）
     *
     * @param page   分页参数
     * @param ruleId 规则ID
     * @return 产品信息列表
     */
    Page<WmsInvWarningRuleRespVo.ProductInfo> queryProductsByRuleId(Page<WmsInvWarningRuleRespVo.ProductInfo> page, @Param("ruleId") Long ruleId);
}
