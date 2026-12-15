package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.vo.req.BizProductHistoricalPriceReqVo;
import com.huake.erp.business.vo.resp.BizProductHistoricalPriceRespExt;
import com.huake.erp.business.vo.resp.BizProductHistoricalPriceRespVo;
import com.huake.erp.business.vo.resp.SaleQuotationPdInfoVo;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Mapper
public interface BizSaleQuotationProductMapper extends BaseMapper<BizSaleQuotationProduct> {

    /**
     * 根据产品ID集获取报价单及产品信息
     * @param pdIds 产品ID集
     * @param orgId 组织ID
     * @return 报价单及产品信息
     */
    List<SaleQuotationPdInfoVo> listOrderPdInfoByPdIds(@Param("pdIds") List<Long> pdIds, @Param("orgId") Long orgId,
                                                       @Param("sheetTimeBegin") Date sheetTimeBegin, @Param("sheetTimeEnd") Date sheetTimeEnd);

    /**
     * 历史价查询
     *
     * @param page  分页模型
     * @param reqVo 条件对象
     * @return 历史价列表
     */
    Page<BizProductHistoricalPriceRespVo> queryHistoricalPrice(Page<BizProductHistoricalPriceRespVo> page,
                                                               @Param("reqVo") BizProductHistoricalPriceReqVo reqVo);

    List<BizProductHistoricalPriceRespVo> queryHistoricalPrice(@Param("reqVo") BizProductHistoricalPriceReqVo reqVo);

    /**
     * 根据报价单id查询不在售产品数量
     *
     * @param ids 报价单id集合
     * @return 不在售产品数量
     */
    List<String> listProductOnSaleByQuotationIds(@Param("ids") List<Long> ids);

    BizProductHistoricalPriceRespExt queryHistoricalPdNumAvg(@Param("reqVo") BizProductHistoricalPriceReqVo reqVo);

    List<SysUser> funnelCreateBy(@Param("orgId") Long orgId, @Param("pdId") Long pdId);
}
