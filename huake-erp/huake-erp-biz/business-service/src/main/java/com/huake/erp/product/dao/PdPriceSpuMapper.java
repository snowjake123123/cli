package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.product.entity.PdPriceSpu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 产品指导价信息表(PdPriceSpu)表数据库访问层
 *
 * @author kimi
 * @since 2023-02-06
 */
@Mapper
public interface PdPriceSpuMapper extends BaseMapper<PdPriceSpu> {

    /**
     * 通过ID查询单条数据
     *
     * @param priceId 主键
     * @return 实例对象
     */
    PdPriceSpu getPdPriceById(@Param("priceId") Long priceId);

    /**
     * 查询指定行数据
     *
     * @param pdId 产品id
     * @return 对象列表
     */
    List<PdPriceSpu> getPdPriceList(@Param(("pdId")) Long pdId);

    /**
     * 批量新增
     *
     * @param pdPriceSpu 实体
     * @return 是否成功
     */
    int insertBatch(@Param("pdPriceSpu") Collection<PdPriceSpu> pdPriceSpu);

    /**
     * 根据产品id查询指导价信息
     *
     * @param pdId 产品id
     */
    @InterceptorIgnore(tenantLine = "true")
    long selectByPdId(@Param("pdId") Long pdId);

    /**
     * 批量新增
     *
     * @param pdPriceSpu 实体
     * @return 是否成功
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchUpdateById(@Param("pdPriceSpu") Collection<PdPriceSpu> pdPriceSpu);
}

