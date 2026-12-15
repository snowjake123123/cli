package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.StocktakeInventoryDetailPageReqDto;
import com.huake.erp.wms.api.dto.StocktakeInventoryDetailPageRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.dao.WmsTakeStockProductMapper;
import com.huake.erp.wms.entity.WmsInventoryCheckPdDetails;
import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import com.huake.erp.wms.vo.req.WmsCheckPdDetailsReqVo;
import com.huake.erp.wms.vo.resp.WmsCheckProductPageRespVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/**
 * 库存盘点相关产品信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Service
public class WmsTakeStockProductService extends ServiceImpl<WmsTakeStockProductMapper, WmsInventoryCheckProduct> {

    @Resource
    private WmsTakeStockProductService takeStockProductService;
    @Resource
    private WmsTakeStockProductMapper productMapper;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    /**
     * WMS 远程查询服务
     */
    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;

    /**
     * 批量新增盘点产品信息
     *
     * @param id           计划单id
     * @param productInfos 产品信息集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchInsert(Long id, List<WmsInventoryCheckProduct> productInfos) {
        if (CollUtil.isNotEmpty(productInfos)) {
            Long orgId = SecurityUtil.getUser().getOrgId();
            productInfos.forEach(e -> {
                e.setPlanId(id);
                e.setOrgId(orgId);
            });
            takeStockProductService.saveOrUpdateBatch(productInfos);
        }
    }

    /**
     * 根据计划单id查询计划盘点产品列表
     *
     * @param id 计划单id
     * @return 产品列表
     */
    public Page<WmsCheckProductPageRespVo> findPdsByPlanId(Long id, PageVO pageVO) {
        Page<WmsCheckProductPageRespVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        Page<WmsCheckProductPageRespVo> voPage = productMapper.findPdsByPlanId(page, id);
        List<WmsCheckProductPageRespVo> records = voPage.getRecords();
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, WmsCheckProductPageRespVo::getPdId, "pdMainPath");
        voPage.setRecords(records);
        return voPage;
    }

    /**
     * 根据仓库id和产品id查询该仓库下对应仓位和批次的账面明细（懒生成来源）
     *
     * @param reqVo 查询参数
     * @return 对应仓位和批次的账面明细
     */
    public List<WmsInventoryCheckPdDetails> checkPdDetails(WmsCheckPdDetailsReqVo reqVo) {
        WmsInventoryCheckProduct product = getById(reqVo.getId());
        if (product == null) {
            return new LinkedList<>();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<WmsInventoryCheckPdDetails> checkPdDetails = new LinkedList<>();
        // 按仓位+系统批次+外部批次分页读取 WMS 账面明细，全部页组装后返回
        long pageNum = 1;
        Page<StocktakeInventoryDetailPageRespDto> page;
        do {
            StocktakeInventoryDetailPageReqDto request = new StocktakeInventoryDetailPageReqDto();
            request.setOrgId(simpleUser.getOrgId());
            request.setWarehouseId(reqVo.getWarehouseId());
            request.setPdId(product.getPdId());
            request.setSkuPdId(product.getSkuPdId());
            request.setPageNum(pageNum);
            request.setPageSize((long) NumberConstants.TWO_HUNDRED);
            BaseResult<Page<StocktakeInventoryDetailPageRespDto>> remoteResult =
                    remoteWmsQueryService.stocktakeInventoryDetailPage(request);
            if (remoteResult == null || !remoteResult.isSuccess()) {
                throw new ServiceException(remoteResult == null ? WmsErrorCode.E44437 : remoteResult.errorCode());
            }
            page = remoteResult.getData();
            page.getRecords().forEach(row -> {
                WmsInventoryCheckPdDetails inventoryCheckPdDetails = new WmsInventoryCheckPdDetails();
                inventoryCheckPdDetails.setPositionId(row.getPositionId());
                inventoryCheckPdDetails.setPositionCode(row.getPositionCode());
                inventoryCheckPdDetails.setWarehouseId(row.getWarehouseId());
                inventoryCheckPdDetails.setSystemBatchNo(row.getSystemBatchNo());
                inventoryCheckPdDetails.setExternalBatchNo(row.getExternalBatchNo());
                inventoryCheckPdDetails.setExternalBatchKey(row.getExternalBatchKey());
                inventoryCheckPdDetails.setProductionDate(row.getProductionDate());
                inventoryCheckPdDetails.setExpiryDate(row.getExpiryDate());
                inventoryCheckPdDetails.setBatchSource(row.getBatchSource());
                inventoryCheckPdDetails.setBatchSourceType(row.getBatchSourceType());
                inventoryCheckPdDetails.setBookAmount(row.getBookQty());
                checkPdDetails.add(inventoryCheckPdDetails);
            });
            pageNum = pageNum + 1;
        } while (pageNum <= page.getPages());
        return checkPdDetails;
    }

    public List<WmsInventoryCheckProduct> selectListByIds(Set<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return new ArrayList<>();
        }
        return baseMapper.selectListByIds(ids);
    }
}
