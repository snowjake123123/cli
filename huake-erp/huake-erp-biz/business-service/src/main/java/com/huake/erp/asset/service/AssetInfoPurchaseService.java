package com.huake.erp.asset.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetInfoPurchaseMapper;
import com.huake.erp.asset.entity.AssetInfoPurchase;
import org.springframework.stereotype.Service;

/**
 * 资产档案采购信息 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Service
public class AssetInfoPurchaseService extends ServiceImpl<AssetInfoPurchaseMapper, AssetInfoPurchase> implements IService<AssetInfoPurchase> {

}
