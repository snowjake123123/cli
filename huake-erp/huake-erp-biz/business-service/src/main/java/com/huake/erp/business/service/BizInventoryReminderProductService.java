package com.huake.erp.business.service;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizInventoryReminderProductMapper;
import com.huake.erp.business.entity.BizInventoryReminderProduct;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 入库提醒单产品
 *
 * @author kimi
 * @since 2024-07-02
 **/

@Service
public class BizInventoryReminderProductService extends ServiceImpl<BizInventoryReminderProductMapper, BizInventoryReminderProduct> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    /**
     * 根据入库提醒单id查询产品信息
     *
     * @param noticeId 入库提醒单id
     * @return 产品信息
     */
    public List<BizInventoryReminderProduct> getProductsByNoticeId(Long noticeId) {
        List<BizInventoryReminderProduct> products = baseMapper.getProductsByNoticeIds(CollUtil.toList(noticeId));
        if (ObjectUtil.isNotEmpty(products)) {
            List<Long> pdIds = products.stream().map(BizInventoryReminderProduct::getPdId).toList();
            Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
            for (BizInventoryReminderProduct product : products) {
                product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
            }
        }
        return products;
    }

    public List<BizInventoryReminderProduct> getProductsByNoticeIds(List<Long> noticeIds) {
        List<BizInventoryReminderProduct> products = baseMapper.getProductsByNoticeIds(noticeIds);
        if (ObjectUtil.isNotEmpty(products)) {
            List<Long> pdIds = products.stream().map(BizInventoryReminderProduct::getPdId).toList();
            Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
            for (BizInventoryReminderProduct product : products) {
                product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
            }
        }
        return products;
    }
}
