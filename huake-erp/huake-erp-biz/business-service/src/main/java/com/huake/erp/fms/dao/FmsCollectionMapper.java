package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.vo.req.FmsCollectionPageReqVo;
import com.huake.erp.fms.vo.resp.FmsCollectionPageRespVo;
import com.huake.erp.fms.vo.resp.FmsForeignExchangeToBillCancelVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 收款单(FmsCollectionClaim)表数据库访问层
 *
 * @author kimi
 * @since 2023-06-01
 */
@Mapper
public interface FmsCollectionMapper extends JhBaseMapper<FmsCollectionClaim> {

    /**
     * 分页查询收款单
     *
     * @param page                分页条件
     * @param collectionPageReqVo 查询条件
     * @return 收款分页数据
     */
    @DataScope(tableAlias = "claim", tableColumn = "create_by")
    Page<FmsCollectionPageRespVo> page(
            @Param("page") Page<FmsCollectionPageRespVo> page,
            @Param("selVo") FmsCollectionPageReqVo collectionPageReqVo);

    /**
     * 分页查询收款单（无权限）
     *
     * @param page                分页条件
     * @param collectionPageReqVo 查询条件
     * @return 收款分页数据
     */
    Page<FmsCollectionPageRespVo> page(@Param("selVo") FmsCollectionPageReqVo collectionPageReqVo,
                                       @Param("page") Page<FmsCollectionPageRespVo> page);

    /**
     * 根据收款单id列表查询收款单信息
     *
     * @param saleId          销售id
     * @param sourceOrderType 源单类型
     * @param sourceBillType  来源单据类型
     * @return 收款单信息
     */
    List<FmsForeignExchangeToBillCancelVo> selectCancelCollection(@Param("saleId") Long saleId,
                                                                  @Param("sourceOrderType") Integer sourceOrderType,
                                                                  @Param("sourceBillType") Integer sourceBillType);

    List<FmsCollectionClaim> selectCancelCollectionByClaimId(@Param("claimId") Long claimId);

    List<DownListTypeVo> getCollectionOrdersByReceiveDate(@Param("startTime") Date startTime,
                                                          @Param("endTime") Date endTime,
                                                          @Param("orgId") Long orgId);

    /**
     * 根据订单id列表查询收款单id列表
     *
     * @param orderIdList 订单id列表
     * @return 收款单id列表
     */
    List<Long> queryByOrderIdList(@Param("orderIdList") List<Long> orderIdList);

    /**
     * 查询是否是全景权限
     *
     * @param permissionVo 权限查询
     * @return 是否是全景权限
     */
    @DataScope(tableAlias = "claim", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("selVo") BizOrderPermissionVo permissionVo);
}
