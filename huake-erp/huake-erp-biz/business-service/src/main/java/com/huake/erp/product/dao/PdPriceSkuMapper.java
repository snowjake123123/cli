package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.product.entity.PdPriceSku;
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
public interface PdPriceSkuMapper extends BaseMapper<PdPriceSku> {

    /**
     * 通过ID查询单条数据
     *
     * @return 实例对象
     */
    PdPriceSku getPdPriceById(@Param("id") Long id);

    /**
     * 查询指定行数据
     *
     * @return 对象列表
     */
    List<PdPriceSku> getPdPriceList(@Param(("skuPdIds")) List<Long> skuPdIds);

    /**
     * 批量新增
     *
     * @return 是否成功
     */
    int insertBatch(@Param("pdPriceSkus") Collection<PdPriceSku> pdPriceSku);

}

