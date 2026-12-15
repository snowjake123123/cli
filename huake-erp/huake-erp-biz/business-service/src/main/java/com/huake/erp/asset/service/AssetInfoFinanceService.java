package com.huake.erp.asset.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetInfoFinanceMapper;
import com.huake.erp.asset.entity.AssetInfoFinance;
import org.springframework.stereotype.Service;

/**
 * 资产档案财务信息 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Service
public class AssetInfoFinanceService extends ServiceImpl<AssetInfoFinanceMapper, AssetInfoFinance> implements IService<AssetInfoFinance> {

}
