package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.BizSettlementInfosForSaleProfitDTO;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsInputRelOrderPageVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsInputRelOrderPageRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.vo.req.WmsSettlementListReq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 物流结算单-基本信息(WmsSettlementBase) 数据库访问层
 *
 * @author wangkai
 * @since 2023-05-25
 */
@Mapper
public interface WmsSettlementBaseMapper extends BaseMapper<WmsSettlementBase> {

    /**
     * 分页查询
     *
     * @param req 查询参数
     * @return 分页对象
     */
    @AccessControl
    Page<WmsSettlementBase> pageAll(@Param("req") WmsSettlementListReq req,
                                    Page<WmsSettlementBase> page);

    DownListVo getBpIdByOrderId(@Param("moduleId") Long moduleId);

    String getRelationCarrierName(@Param("settlementId") Long settlementId);

    List<Long> listCarrierIdsBySettlementIds(@Param("relationIds") List<Long> relationIds);

    List<BizSettlementInfosForSaleProfitDTO> selectEntrySettlementInfosBySaleId(@Param("saleIds") List<Long> orderIds);

    List<BizSettlementInfosForSaleProfitDTO> selectOutSettlementInfosBySaleId(@Param("saleIds") List<Long> saleIds);

    @AccessControl
    Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                  @Param("reqVO") FmsApplyBillSelectBillReqVO reqVO);

    @AccessControl
    Page<SysUser> getCreatorFunnelData(@Param("req") WmsSettlementListReq req,
                                       Page<SysUser> page);

    @AccessControl
    Page<DownListVo> getCarrierFunnelData(@Param("req") WmsSettlementListReq req,
                                          Page<DownListVo> page);

    @AccessControl
    Page<SysUser> follower(@Param("req") WmsSettlementListReq queryReq,
                           Page<SysUser> objectPage);


    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);

    @AccessControl
    Page<FmsInputRelOrderPageRespVo> selectSettlementForInputInvoice(Page<FmsInputRelOrderPageRespVo> page,
                                                                     @Param("req")FmsInputRelOrderPageVo pageVo);

    @AccessControl
    Page<SysUser> selectSettlementCreatorForInputInvoice(Page<SysUser> page, @Param("req") FmsInputRelOrderPageVo pageVo);
}
