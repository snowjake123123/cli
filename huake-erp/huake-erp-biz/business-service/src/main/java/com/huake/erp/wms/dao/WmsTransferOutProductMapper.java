package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsTransferOutProduct;
import com.huake.erp.wms.vo.resp.WmsTransferOutProductVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 库存调拨出库单产品信息表(WmsTransferOutProduct)表数据库访问层
 *
 * @author sunxk
 * @since 2023-05-24
 */
@Mapper
public interface WmsTransferOutProductMapper extends BaseMapper<WmsTransferOutProduct> {


    /**
     * 查询库存调拨出库单产品详情
     *
     * @param page               分页对象
     * @param transferOutOrderId 库存调拨出库单id
     * @return 对象列表
     */
    Page<WmsTransferOutProductVo> getTransferOutOrderPrdPage(Page<WmsTransferOutProduct> page,
                                                             @Param("transferOutOrderId") Long transferOutOrderId);

    List<WmsTransferOutProductVo> getTransferOutOrderPrdPage(@Param("transferOutOrderId") Long transferOutOrderId);

    /**
     * 查询库存调拨出库单产品详情
     *
     * @param page               分页对象
     * @param transferOutOrderId 库存调拨出库单id
     * @return 对象列表
     */
    Page<WmsTransferOutProductVo> getTransferInOrderPrdPage(Page<WmsTransferOutProduct> page,
                                                            @Param("transferOutOrderId") Long transferOutOrderId);


}

