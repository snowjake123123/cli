package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizInquiryResult;
import com.huake.erp.business.entity.sale.VerifySameProduct;
import com.huake.erp.business.vo.req.BizTodoInquiryProductReqVO;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 导入批次管理
 *
 * @author xiaokang
 * @since 2024-01-10
 */
@Mapper
public interface BizInquiryResultMapper extends BaseMapper<BizInquiryResult> {


    /**
     * 通过销售询价单id查询询价结果列表
     *
     * @param inquiryIds 销售询价单id列表
     * @return {@link List }<{@link BizInquiryResult }>
     */
    List<BizInquiryResult> listBySaleInquiryIds(@Param("inquiryIds") List<Long> inquiryIds);

    /**
     * 查询销售询价单对应采购询价单内的所有产品对应的销售询价单
     *
     * @param id 销售询价单ID
     * @return 销售询价单ID集合
     */
    List<BizInquiryResult> querySaleInquiryResultBySaleInquiryId(@Param("id") Long id);

    List<BizInquiryResult> querySkuInquiryResultBySaleInquiryId(@Param("saleInquiryId") Long saleInquiryId);

    void resetInquiryProduct(@Param("ids") List<Long> ids);

    void deleteByPurInquiryIds(@Param("ids") List<Long> ids);

    List<BizInquiryResult> queryNoQuotedSpuProduct(@Param("id") Long id);

    @AccessControl
    List<BizInquiryResult> listPermissionBySaleInquiryIds(@Param("reqVo") BizTodoInquiryProductReqVO reqVo);

    List<BizInquiryResult> listSaleInquiryIdsByPurInquiryId(@Param("id") Long id);

    List<BizInquiryResult> listSpuBySaleInquiryId(@Param("id") Long id);

    List<BizInquiryResult> listSpuByInquiryResultIds(@Param("inquiryResultIds") List<Long> inquiryResultIds);

    List<BizInquiryResult> listAllBySaleInquiryId(@Param("id") Long id);

    List<BizInquiryResult> querySpuInquiryResultByPurInquiryId(@Param("id") Long id);

    List<BizInquiryResult> listExistPdCodeBySaleInquiryId(@Param("id") Long id);

    List<BizInquiryResult> listQuotedBySaleInquiryIdAndPdId(@Param("id") Long id,
                                                            @Param("pdId") Long pdId);
    /**
     * 删除还未生成采购询价单的spu产品信息
     *
     * @param id 销售询价单
     */
    void deleteNoGeneratePurInquiryProduct(@Param("id") Long id);

    List<BizInquiryResult> querySpuInquiryResultByPurInquiryIds(@Param("ids") List<Long> ids);

    /**
     * 根据销售询价单ID集合查询询价结果
     *
     * @param saleInquiryIds 销售询价单ID集合
     * @return 询价结果
     */
    List<BizInquiryResult> querySpuInquiryResultBySaleInquiryIds(@Param("saleInquiryIds") Set<Long> saleInquiryIds);

    void updateSpuInquiryResultDelFlag(@Param("delPdId") List<Long> delPdId, @Param("id") Long id);

    /**
     * 根据销售询价单ID更新spu产品对应销售询价单是否完成
     *
     * @param id 销售询价单ID
     * @param aFalse 是否完成
     */
    void updateSpuCompletedStatusBySaleInquiryId(@Param("id") Long id, @Param("aFalse") Boolean aFalse);

    /**
     * 根据销售询价单ID查询对应采购询价单ID集合
     *
     * @param id 销售询价单ID
     * @return 采购询价单ID集合
     */
    List<Long> queryPurInquiryIdsBySaleInquiryId(@Param("id") Long id);

    /**
     * 根据销售询价单ID查询全部询价结果
     *
     * @param id 销售询价单ID
     * @return 询价结果
     */
    List<BizInquiryResult> queryAllBySaleInquiryId(@Param("id") Long id);

    List<BizInquiryResult> queryNoFileSpuInquiryResultBySaleInquiryId(@Param("id") Long id);

    /**
     * 根据采购询价单ID查询全部询价结果
     *
     * @param id 采购询价单ID
     * @return 询价结果
     */
    List<BizInquiryResult> queryAllInquiryResultByPurInquiryId(@Param("id") Long id);

    /**
     * 根据销售询价单ID集合查询对应的全部询价结果
     *
     * @param ids 销售询价单ID集合
     * @return 询价结果
     */
    List<BizInquiryResult> queryAllInquiryResultBySaleInquiryIds(@Param("ids") List<Long> ids);

    /**
     * 根据产品唯一性校验对象集合查询对应的spu产品询价信息
     *
     * @param needDelProducts 需要删除的产品集合
     * @return 询价结果
     */
    List<BizInquiryResult> querySpuInquiryResultByUniquePdObj(@Param("needDelProducts") List<VerifySameProduct> needDelProducts);

    /**
     * 根据采购询价单ID查询没有报价的spu产品信息
     *
     * @param id 采购询价单ID
     * @return 询价结果
     */
    List<BizInquiryResult> queryNoQuotedSpuInquiryResultByPurInquiryId(@Param("id") Long id);

    List<BizInquiryResult> queryNoFileInquiryResultByPurInquiryId(@Param("id") Long id);

    List<BizInquiryResult> queryAllInquiryResultByPurInquiryIds(@Param("ids")List<Long> ids);

    List<BizInquiryResult> querySpuInquiryResultBySaleInquiryPdIds(@Param("deleteProductIds") List<Long> deleteProductIds);

    List<BizInquiryResult> queryAllInquiryResultBySaleInquiryPdIds(@Param("updateInquiryProductIds") List<Long> updateInquiryProductIds);

    List<BizInquiryResult> querySkuInquiryResultByPurInquiryProductIds(@Param("purInquiryProductIds") List<Long> purInquiryProductIds);

    List<BizInquiryResult> queryAllByVerifySameProduct(@Param("id") Long id, @Param("list") List<VerifySameProduct> list);

    List<BizInquiryResult> queryAllByPurInquiryProductSpuIds(@Param("spuIds") List<Long> purInquiryProductSpuIds);

    List<BizInquiryResult> queryNewestInquiryResultBySaleInquiryId(@Param("id") Long id);

    void updateBatchBySalePdId(@Param("updateData") List<BizInquiryResult> updateInquiryResultsBySalePdId);

    Page<BizInquiryResult> viewHistoryQuotation(@Param("id") Long id,
                                                @Param("resultId") Long resultId,
                                                @Param("supplierId") Long supplierId,
                                                Page<BizInquiryResult> page);
}
