package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.product.entity.PdInfoInventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品库存设置信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Mapper
public interface PdInfoInventoryMapper extends BaseMapper<PdInfoInventory> {

    List<PdInfoInventory> getInventoryByPdIds(@Param("pdIds") List<Long> pdIds);
}
