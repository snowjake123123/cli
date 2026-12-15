package com.huake.erp.asset.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetPurchaseDetailMapper;
import com.huake.erp.asset.entity.AssetPurchaseDetail;
import org.springframework.stereotype.Service;

/**
 * 资产采购明细 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Service
public class AssetPurchaseDetailService extends ServiceImpl<AssetPurchaseDetailMapper, AssetPurchaseDetail> implements IService<AssetPurchaseDetail> {

}
