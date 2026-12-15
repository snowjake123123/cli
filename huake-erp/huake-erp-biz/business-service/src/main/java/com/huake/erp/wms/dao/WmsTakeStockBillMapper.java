package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.vo.req.WmsInventoryCheckBillReqVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckBillPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-05
 */
@Mapper
public interface WmsTakeStockBillMapper extends BaseMapper<WmsInventoryCheckBillBase> {

    /**
     * 库存盘点单列表（分页）
     *
     * @param page  分页模型
     * @param reqVo 查询参数实体类
     * @return 盘点单列表
     */
    Page<WmsInventoryCheckBillPageVo> findList(Page<WmsInventoryCheckBillPageVo> page,
                                               @Param("reqVo") WmsInventoryCheckBillReqVo reqVo);

    /**
     * 根据仓库id和产品id集合获取该仓库正在盘点的商品名称集合
     *
     * @param warehouseId 仓库id
     * @param ids         产品集合
     * @param orgId       组织id
     * @return 产品名称集合
     */
    List<String> listTakeStockProductName(@Param("warehouseId") Long warehouseId,
                                          @Param("ids") List<Long> ids,
                                          @Param("orgId") Long orgId);

}
