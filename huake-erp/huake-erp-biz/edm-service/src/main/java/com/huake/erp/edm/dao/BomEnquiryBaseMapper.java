package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.edm.entity.BomEnquiryBase;
import com.huake.erp.model.edm.vo.BomEnquiryPageReqVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryPageRespVo;
import com.huake.erp.model.edm.vo.resp.BomKeyValueRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Mapper
public interface BomEnquiryBaseMapper extends BaseMapper<BomEnquiryBase> {

    /**
     * 分页查询询盘信息
     *
     * @param pageVo
     * @param reqPage
     * @return
     */
    @DataScope(tableAlias = {"beb", "behr", "behr"}, tableColumn = {"create_by", "recipient_id", "dispenser_id"})
    Page<BomEnquiryPageRespVo> findList(@Param("pageVo") BomEnquiryPageReqVo pageVo, Page<BomEnquiryPageReqVo> reqPage);

    /**
     * 根据客户id和分配时间获取满足条件的销售订单数量
     *
     * @param records 询盘记录
     * @return 询盘id为key， 数量为value的map
     */
    List<BomKeyValueRespVo> getTotalCountForOrders(@Param("records") List<BomEnquiryPageRespVo> records);

    /**
     * 根据客户id和分配时间获取满足条件的销售报价单订单数量
     *
     * @param records 询盘记录
     * @return 询盘id为key， 数量为value的map
     */
    List<BomKeyValueRespVo> getTotalCountFromSaleQuotation(@Param("records") List<BomEnquiryPageRespVo> records);

    @DataScope(tableAlias = {"beb", "behr", "behr"}, tableColumn = {"create_by", "recipient_id", "dispenser_id"})
    List<DownListVo> countries(@Param("pageVo") BomEnquiryPageReqVo pageVo);

    @DataScope(tableAlias = {"beb", "behr", "behr"}, tableColumn = {"create_by", "recipient_id", "dispenser_id"})
    List<DownListVo> sources(@Param("pageVo") BomEnquiryPageReqVo pageVo);

    void updateRecipientInfo(@Param("id") Long id);
}
