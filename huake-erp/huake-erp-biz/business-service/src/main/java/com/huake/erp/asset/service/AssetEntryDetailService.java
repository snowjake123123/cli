package com.huake.erp.asset.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetEntryDetailMapper;
import com.huake.erp.asset.entity.AssetEntryDetail;
import org.springframework.stereotype.Service;

/**
 * 资产入库明细 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Service
public class AssetEntryDetailService extends ServiceImpl<AssetEntryDetailMapper, AssetEntryDetail> implements IService<AssetEntryDetail> {

}
