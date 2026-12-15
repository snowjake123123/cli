package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.dao.WmsTakeStockResultMapper;
import com.huake.erp.wms.entity.WmsInventoryCheckPdDetails;
import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 库存盘点产品盘点结果详情业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-06
 */
@Service
public class WmsTakeStockResultService extends ServiceImpl<WmsTakeStockResultMapper, WmsInventoryCheckPdDetails> {

    @Resource
    private WmsTakeStockProductService productService;

    /**
     * 批量新增盘点结果详情并反写盘点总数
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchEdit(Map<Long, List<WmsInventoryCheckPdDetails>> detailMap) {
        List<WmsInventoryCheckProduct> productInfos = productService.selectListByIds(detailMap.keySet());
        Date checkTime = new Date();
        for (WmsInventoryCheckProduct productInfo : productInfos) {
            List<WmsInventoryCheckPdDetails> checkPdDetails = detailMap.get(productInfo.getId());
            // 实盘总数量
            BigDecimal actualVolume = BigDecimal.ZERO;
            for (WmsInventoryCheckPdDetails e : checkPdDetails) {
                e.setProfitAmount(BigDecimal.ZERO);
                e.setShortagesAmount(BigDecimal.ZERO);
                // 盘亏
                if (e.getBookAmount().compareTo(e.getCheckAmount()) > NumberConstants.INTEGER_ZERO) {
                    BigDecimal shortages = e.getBookAmount().subtract(e.getCheckAmount());
                    e.setShortagesAmount(shortages);
                }
                // 盘盈
                if (e.getBookAmount().compareTo(e.getCheckAmount()) < NumberConstants.INTEGER_ZERO) {
                    BigDecimal profit = e.getCheckAmount().subtract(e.getBookAmount());
                    e.setProfitAmount(profit);
                }
                actualVolume = actualVolume.add(e.getCheckAmount());
                e.setCheckProductId(productInfo.getId());
                e.setCheckTime(checkTime);
                baseMapper.updateDetail(e);
            }
            // 盘盈总数
            BigDecimal profitVolume = BigDecimal.ZERO;
            // 盘亏总数
            BigDecimal shortagesVolume = BigDecimal.ZERO;
            if (actualVolume.compareTo(productInfo.getBookVolume()) >= NumberConstants.INTEGER_ZERO) {
                profitVolume = actualVolume.subtract(productInfo.getBookVolume());
            } else {
                shortagesVolume = productInfo.getBookVolume().subtract(actualVolume);
            }
            productInfo.setActualVolume(actualVolume);
            productInfo.setProfitVolume(profitVolume);
            productInfo.setShortagesVolume(shortagesVolume);
            productInfo.setCheckerName(checkPdDetails.get(0).getCheckerName());
            productService.getBaseMapper().updateProduct(productInfo);
        }
    }

    /**
     * 批量新增盘点结果详情并反写盘点总数
     *
     * @param id             盘点单产品信息主键id
     * @param checkPdDetails 盘点结果详情实体类
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchInsert(Long id, List<WmsInventoryCheckPdDetails> checkPdDetails) {
//        BigDecimal bookVolume = BigDecimal.ZERO;
        SecurityUserInfo user = SecurityUtil.getUser();
        for (WmsInventoryCheckPdDetails e : checkPdDetails) {
            e.setCheckProductId(id);
            e.setOrgId(user.getOrgId());
//            bookVolume = bookVolume.add(e.getBookAmount());
        }
        saveBatch(checkPdDetails);
//        productService.update(new LambdaUpdateWrapper<WmsInventoryCheckProduct>()
//                .eq(WmsInventoryCheckProduct::getId, id).set(WmsInventoryCheckProduct::getBookVolume, bookVolume));
    }

    /**
     * 批量新增盘点结果详情并反写盘点总数
     *
     * @param id             产品信息主键id
     * @param checkPdDetails 盘点结果详情实体类
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchEdit(Long id, List<WmsInventoryCheckPdDetails> checkPdDetails) {
        WmsInventoryCheckProduct productInfo = productService.getById(id);
        List<WmsInventoryCheckPdDetails> pdDetails = list(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                .eq(WmsInventoryCheckPdDetails::getCheckProductId, id));
        Map<Long, BigDecimal> bookVolumeMap = pdDetails.stream().collect(Collectors.toMap(WmsInventoryCheckPdDetails::getId, WmsInventoryCheckPdDetails::getBookAmount, (key1, key2) -> key1));
        // 实盘总数量
        BigDecimal actualVolume = BigDecimal.ZERO;
        for (WmsInventoryCheckPdDetails e : checkPdDetails) {
            e.setProfitAmount(BigDecimal.ZERO);
            e.setShortagesAmount(BigDecimal.ZERO);
            e.setBookAmount(bookVolumeMap.get(e.getId()));
            // 盘亏
            if (e.getBookAmount().compareTo(e.getCheckAmount()) > NumberConstants.INTEGER_ZERO) {
                BigDecimal shortages = e.getBookAmount().subtract(e.getCheckAmount());
                e.setShortagesAmount(shortages);
            }
            // 盘盈
            if (e.getBookAmount().compareTo(e.getCheckAmount()) < NumberConstants.INTEGER_ZERO) {
                BigDecimal profit = e.getCheckAmount().subtract(e.getBookAmount());
                e.setProfitAmount(profit);
            }
            actualVolume = actualVolume.add(e.getCheckAmount());
            e.setCheckProductId(id);
            e.setCheckerId(SecurityUtil.getUser().getUserId());
            e.setCheckerName(SecurityUtil.getUser().getRealName());
            e.setCheckTime(new Date());
        }
        // 盘盈总数
        BigDecimal profitVolume = BigDecimal.ZERO;
        // 盘亏总数
        BigDecimal shortagesVolume = BigDecimal.ZERO;
        if (actualVolume.compareTo(productInfo.getBookVolume()) >= NumberConstants.INTEGER_ZERO) {
            profitVolume = actualVolume.subtract(productInfo.getBookVolume());
        } else {
            shortagesVolume = productInfo.getBookVolume().subtract(actualVolume);
        }
        updateBatchById(checkPdDetails);
        productService.update(new LambdaUpdateWrapper<WmsInventoryCheckProduct>()
                .eq(WmsInventoryCheckProduct::getId, id)
                .set(WmsInventoryCheckProduct::getCheckerName, SecurityUtil.getUser().getRealName())
                .set(WmsInventoryCheckProduct::getProfitVolume, profitVolume)
                .set(WmsInventoryCheckProduct::getShortagesVolume, shortagesVolume)
                .set(WmsInventoryCheckProduct::getActualVolume, actualVolume));
    }
}
