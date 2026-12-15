package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSaleInquiryProductMapper;
import com.huake.erp.business.dao.BizSaleInquiryReceiveRelateMapper;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.BizSaleInquiryReceiveRelate;
import com.huake.erp.business.entity.BizTodoInquiryPurPrepared;
import com.huake.erp.model.system.vo.req.BizFileReq;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 询价单相关产品业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-13
 */
@Service
public class BizSaleInquiryProductService extends ServiceImpl<BizSaleInquiryProductMapper, BizSaleInquiryProduct> {

    @Resource
    private BizSaleInquiryProductMapper inquiryProductMapper;
    @Resource
    private BizSaleInquiryProductService inquiryProductService;
    @Resource
    private BizTodoInquiryPurPreparedService bizTodoInquiryPurPreparedService;
    @Resource
    private BizSaleInquiryReceiveRelateMapper bizSaleInquiryReceiveRelateMapper;

    /**
     * 批量新增销售询价产品信息
     *
     * @param id 销售询价单ID
     * @param productList 产品信息
     * @param fileReqs 询价单关联的文件信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertInquiryProductBatch(Long id, List<BizSaleInquiryProduct> productList, List<BizFileReq> fileReqs) {
        if (CollUtil.isEmpty(productList)) {
            return;
        }

        productList.forEach(i -> {
            long inquiryProductId = IdWorker.getId();
            i.setId(inquiryProductId);
            i.setInquiryId(id);
            if (Objects.nonNull(i.getFileReq())) {
                long tempFileObjId = IdWorker.getId();
                i.setTempFileObjId(tempFileObjId);

                BizFileReq fileReq = i.getFileReq();
                fileReq.setObjId(tempFileObjId);
                fileReqs.add(fileReq);
            }
        });

        inquiryProductService.saveBatch(productList);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateInquiryProductBatch(List<BizSaleInquiryProduct> updateProducts, List<BizFileReq> fileReqs) {
        if (CollUtil.isEmpty(updateProducts)) {
            return;
        }

        updateProducts.forEach(i -> {
            if (Objects.nonNull(i.getFileReq())) {
                long tempFileObjId = IdWorker.getId();
                i.setTempFileObjId(tempFileObjId);

                BizFileReq fileReq = i.getFileReq();
                fileReq.setObjId(tempFileObjId);
                fileReqs.add(fileReq);
            }
        });
        inquiryProductService.updateBatchById(updateProducts);
    }

    /**
     * 根据询价单id删除相关产品信息
     *
     * @param id 询价单id
     */
    public void deleteBySheetId(Long id) {
        inquiryProductMapper.deleteBySheetId(id);
    }

    public void deleteBySheetIds(List<Long> ids) {
        inquiryProductMapper.delete(new LambdaQueryWrapper<BizSaleInquiryProduct>()
                .in(BizSaleInquiryProduct::getInquiryId, ids));
    }


    public List<BizSaleInquiryProduct> getProductsByInquiryId(Long inquiryId) {
        return inquiryProductService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizSaleInquiryProduct>()
                        .eq(BizSaleInquiryProduct::getInquiryId, inquiryId));
    }

    public List<BizSaleInquiryProduct> getExistPdCodeByInquiryId(Long inquiryId) {
        return inquiryProductService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizSaleInquiryProduct>()
                        .eq(BizSaleInquiryProduct::getInquiryId, inquiryId)
                        .isNotNull(BizSaleInquiryProduct::getPdId));
    }

    public List<BizSaleInquiryProduct> getProductsByIds(List<Long> saleInquiryProductIds) {
        return inquiryProductService.listByIds(saleInquiryProductIds);
    }

    public List<BizSaleInquiryProduct> listByInquiryIds(List<Long> ids) {
        return list(new LambdaQueryWrapper<BizSaleInquiryProduct>().in(BizSaleInquiryProduct::getInquiryId, ids));
    }

    public Page<BizSaleInquiryProduct> viewInquiryProductInfo(Long id, Long orgId, Page<BizSaleInquiryProduct> page) {
        return baseMapper.viewInquiryProductInfo(id, orgId, page);
    }

    public List<BizSaleInquiryProduct> listBySaleInquiryId(Long id) {
        return list(new LambdaQueryWrapper<BizSaleInquiryProduct>().eq(BizSaleInquiryProduct::getInquiryId, id));
    }

    public List<BizSaleInquiryProduct> queryByIds(List<Long> ids) {
        return baseMapper.queryByIds(ids);
    }

    public void updateTempFileObjId(List<BizSaleInquiryProduct> updateTempFile) {
        baseMapper.updateTempFileObjId(updateTempFile);
    }

    public void updateIsGenerateStatus(List<Long> saleInquiryIds, List<Long> saleInquiryProductIds) {
        if (CollUtil.isEmpty(saleInquiryProductIds)) {
            return;
        }
        baseMapper.updateIsGenerateStatus(saleInquiryProductIds);
        // 删除原采购询价人关联信息
        bizTodoInquiryPurPreparedService.deleteBySaleInquiryProductIds(saleInquiryProductIds);
        // 查询现有销售询价单的接收人信息
        List<BizSaleInquiryReceiveRelate> receiveRelates = bizSaleInquiryReceiveRelateMapper.listByInquiryIds(saleInquiryIds);
        Map<Long, List<BizSaleInquiryReceiveRelate>> receiveRelateMap = receiveRelates.stream()
                .collect(Collectors.groupingBy(BizSaleInquiryReceiveRelate::getInquiryId));

        // 获取对应销售询价产品信息
        List<BizSaleInquiryProduct> bizSaleInquiryProducts = listByIds(saleInquiryProductIds);
        List<BizTodoInquiryPurPrepared> bizTodoInquiryPurPrepareds = new ArrayList<>();
        bizSaleInquiryProducts.forEach(i -> {
            if (receiveRelateMap.containsKey(i.getInquiryId())) {
                List<BizSaleInquiryReceiveRelate> bizSaleInquiryReceiveRelates = receiveRelateMap.get(i.getInquiryId());
                bizSaleInquiryReceiveRelates.forEach(e -> {
                    BizTodoInquiryPurPrepared bizTodoInquiryPurPrepared = new BizTodoInquiryPurPrepared();
                    bizTodoInquiryPurPrepared.setPreparedBy(e.getUserId());
                    bizTodoInquiryPurPrepared.setSaleInquiryProductId(i.getId());
                    bizTodoInquiryPurPrepared.setTenantId(i.getTenantId());
                    bizTodoInquiryPurPrepareds.add(bizTodoInquiryPurPrepared);
                });
            }
        });
        if (CollUtil.isNotEmpty(bizTodoInquiryPurPrepareds)) {
            bizTodoInquiryPurPreparedService.saveBatch(bizTodoInquiryPurPrepareds);
        }
    }
}
