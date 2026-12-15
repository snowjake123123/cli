package com.huake.erp.business.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizInquiryResultMapper;
import com.huake.erp.business.entity.BizInquiryResult;
import com.huake.erp.business.entity.sale.VerifySameProduct;
import com.huake.erp.business.vo.req.BizTodoInquiryProductReqVO;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class BizInquiryResultService extends ServiceImpl<BizInquiryResultMapper, BizInquiryResult> {

    /**
     * 通过销售询价单id查询询价结果列表
     *
     * @param inquiryIds 销售询价单id列表
     * @return {@link List }<{@link BizInquiryResult }>
     */
    public List<BizInquiryResult> listBySaleInquiryIds(List<Long> inquiryIds) {
        return baseMapper.listBySaleInquiryIds(inquiryIds);
    }

    /**
     * 查询销售询价单对应采购询价单内的所有产品对应的销售询价单
     * sale_inquiry_is_completed 销售询价单是否已完成
     *
     * @param id 销售询价单ID
     * @return 销售询价单ID集合
     */
    public List<BizInquiryResult> querySaleInquiryResultBySaleInquiryId(Long id) {
        return baseMapper.querySaleInquiryResultBySaleInquiryId(id);
    }

    public List<BizInquiryResult> querySkuInquiryResultBySaleInquiryId(Long saleInquiryId) {
        return baseMapper.querySkuInquiryResultBySaleInquiryId(saleInquiryId);
    }

    /**
     * 通过销售询价单id查询询价结果列表
     *
     * @param reqVo 销售询价单id列表
     * @return {@link List }<{@link BizInquiryResult }>
     */
    public List<BizInquiryResult> listPermissionBySaleInquiryIds(BizTodoInquiryProductReqVO reqVo) {
        return baseMapper.listPermissionBySaleInquiryIds(reqVo);
    }

    /**
     * 删除采购询价单之后
     * 重置询价结果表中的询价产品数据
     *
     * @param ids 采购询价单ID集合
     */
    public void resetInquiryProduct(List<Long> ids) {
        baseMapper.resetInquiryProduct(ids);
    }

    public void deleteByPurInquiryIds(List<Long> ids) {
        baseMapper.deleteByPurInquiryIds(ids);
    }

    public List<BizInquiryResult> queryNoQuotedSpuProduct(Long id) {
        return baseMapper.queryNoQuotedSpuProduct(id);
    }

    public List<BizInquiryResult> listSaleInquiryIdsByPurInquiryId(Long id) {
        return baseMapper.listSaleInquiryIdsByPurInquiryId(id);
    }

    /**
     * 根据销售询价单ID查询source为销售询价单的产品spu数据
     *
     * @param id 销售询价单
     * @return 询价结果
     */
    public List<BizInquiryResult> listSpuBySaleInquiryId(Long id) {
        return baseMapper.listSpuBySaleInquiryId(id);
    }

    public List<BizInquiryResult> listSpuByInquiryResultIds(List<Long> inquiryResultIds) {
        return baseMapper.listSpuByInquiryResultIds(inquiryResultIds);
    }

    public List<BizInquiryResult> listAllBySaleInquiryId(Long saleInquiryId) {
        return baseMapper.listAllBySaleInquiryId(saleInquiryId);
    }

    public List<BizInquiryResult> listExistPdCodeBySaleInquiryId(Long saleInquiryId) {
        return baseMapper.listExistPdCodeBySaleInquiryId(saleInquiryId);
    }

    /**
     * 根据采购询价单ID查询对应询价结果spu信息
     *
     * @param id 采购询价单ID
     * @return 询价结果
     */
    public List<BizInquiryResult> querySpuInquiryResultByPurInquiryId(Long id) {
        return baseMapper.querySpuInquiryResultByPurInquiryId(id);
    }

    public List<BizInquiryResult> listQuotedBySaleInquiryIdAndPdId(Long id, Long pdId) {
        return baseMapper.listQuotedBySaleInquiryIdAndPdId(id, pdId);
    }

    /**
     * 删除还未生成采购询价单的spu产品信息
     *
     * @param id 销售询价单
     */
    public void deleteNoGeneratePurInquiryProduct(Long id) {
        baseMapper.deleteNoGeneratePurInquiryProduct(id);
    }

    public List<BizInquiryResult> querySpuInquiryResultByPurInquiryIds(List<Long> ids) {
        return baseMapper.querySpuInquiryResultByPurInquiryIds(ids);
    }

    /**
     * 根据销售询价单ID集合查询询价结果
     *
     * @param saleInquiryIds 销售询价单ID集合
     * @return 询价结果
     */
    public List<BizInquiryResult> querySpuInquiryResultBySaleInquiryIds(Set<Long> saleInquiryIds) {
        return baseMapper.querySpuInquiryResultBySaleInquiryIds(saleInquiryIds);
    }

    /**
     * 删除询价结果中对应的spu产品信息
     *
     * @param delPdId 需要删除的产品ID
     * @param id 销售询价单ID
     */
    public void updateSpuInquiryResultDelFlag(List<Long> delPdId, Long id) {
        baseMapper.updateSpuInquiryResultDelFlag(delPdId, id);
    }

    /**
     * 根据销售询价单ID更新spu产品对应销售询价单是否完成
     *
     * @param id 销售询价单ID
     * @param aFalse 是否完成
     */
    public void updateSpuCompletedStatusBySaleInquiryId(Long id, Boolean aFalse) {
        baseMapper.updateSpuCompletedStatusBySaleInquiryId(id, aFalse);
    }

    /**
     * 根据销售询价单ID查询对应采购询价单ID集合
     *
     * @param id 销售询价单ID
     * @return 采购询价单ID集合
     */
    public List<Long> queryPurInquiryIdsBySaleInquiryId(Long id) {
        return baseMapper.queryPurInquiryIdsBySaleInquiryId(id);
    }

    /**
     * 根据销售询价单ID查询全部询价结果
     *
     * @param id 销售询价单ID
     * @return 询价结果
     */
    public List<BizInquiryResult> queryAllBySaleInquiryId(Long id) {
        return baseMapper.queryAllBySaleInquiryId(id);
    }

    /**
     * 根据销售询价单ID查询没有建档的spu产品信息
     *
     * @param id 销售询价单ID
     * @return 询价结果
     */
    public List<BizInquiryResult> queryNoFileSpuInquiryResultBySaleInquiryId(Long id) {
        return baseMapper.queryNoFileSpuInquiryResultBySaleInquiryId(id);
    }

    /**
     * 根据采购询价单ID查询全部询价结果
     *
     * @param id 采购询价单ID
     * @return 询价结果
     */
    public List<BizInquiryResult> queryAllInquiryResultByPurInquiryId(Long id) {
        return baseMapper.queryAllInquiryResultByPurInquiryId(id);
    }

    /**
     * 根据销售询价单ID集合查询对应的全部询价结果
     *
     * @param ids 销售询价单ID集合
     * @return 询价结果
     */
    public List<BizInquiryResult> queryAllInquiryResultBySaleInquiryIds(List<Long> ids) {
        return baseMapper.queryAllInquiryResultBySaleInquiryIds(ids);
    }

    /**
     * 根据产品唯一性校验对象集合查询对应的spu产品询价信息
     *
     * @param needDelProducts 需要删除的产品集合
     * @return 询价结果
     */
    public List<BizInquiryResult> querySpuInquiryResultByUniquePdObj(List<VerifySameProduct> needDelProducts) {
        return baseMapper.querySpuInquiryResultByUniquePdObj(needDelProducts);
    }

    /**
     * 根据采购询价单ID查询没有报价的spu产品信息
     *
     * @param id 采购询价单ID
     * @return 询价结果
     */
    public List<BizInquiryResult> queryNoQuotedSpuInquiryResultByPurInquiryId(Long id) {
        return baseMapper.queryNoQuotedSpuInquiryResultByPurInquiryId(id);
    }

    public List<BizInquiryResult> queryAllInquiryResultByPurInquiryIds(List<Long> ids) {
        return baseMapper.queryAllInquiryResultByPurInquiryIds(ids);
    }

    public List<BizInquiryResult> queryNoFileInquiryResultByPurInquiryId(Long id) {
        return baseMapper.queryNoFileInquiryResultByPurInquiryId(id);
    }

    /**
     * 根据销售询价产品主键ID查询产品spu数据
     *
     * @param deleteProductIds 需要删除的产品ID集合
     * @return 询价结果
     */
    public List<BizInquiryResult> querySpuInquiryResultBySaleInquiryPdIds(List<Long> deleteProductIds) {
        return baseMapper.querySpuInquiryResultBySaleInquiryPdIds(deleteProductIds);
    }

    /**
     * 根据销售询价产品主键ID查询全部对应的询价数据
     *
     * @param updateInquiryProductIds 需要更新的销售询价产品ID集合
     * @return 询价结果
     */
    public List<BizInquiryResult> queryAllInquiryResultBySaleInquiryPdIds(List<Long> updateInquiryProductIds) {
        return baseMapper.queryAllInquiryResultBySaleInquiryPdIds(updateInquiryProductIds);
    }

    public List<BizInquiryResult> querySkuInquiryResultByPurInquiryProductIds(List<Long> purInquiryProductIds) {
        return baseMapper.querySkuInquiryResultByPurInquiryProductIds(purInquiryProductIds);
    }

    public List<BizInquiryResult> queryAllByVerifySameProduct(Long id, List<VerifySameProduct> list) {
        return baseMapper.queryAllByVerifySameProduct(id, list);
    }

    public List<BizInquiryResult> queryAllByPurInquiryProductSpuIds(List<Long> purInquiryProductSpuIds) {
        return baseMapper.queryAllByPurInquiryProductSpuIds(purInquiryProductSpuIds);
    }

    public List<BizInquiryResult> queryNewestInquiryResultBySaleInquiryId(Long id) {
        return baseMapper.queryNewestInquiryResultBySaleInquiryId(id);
    }

    public void updateBatchBySalePdId(List<BizInquiryResult> updateInquiryResultsBySalePdId) {
        baseMapper.updateBatchBySalePdId(updateInquiryResultsBySalePdId);
    }

    public Page<BizInquiryResult> viewHistoryQuotation(Long id, Long resultId, Long supplierId, Page<BizInquiryResult> page) {
        return baseMapper.viewHistoryQuotation(id, resultId, supplierId, page);
    }
}
