package com.huake.erp.asset.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetEntrySnMapper;
import com.huake.erp.asset.entity.AssetEntrySn;
import org.springframework.stereotype.Service;

/**
 * 入库件级SN（逐件建档+幂等） 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Service
public class AssetEntrySnService extends ServiceImpl<AssetEntrySnMapper, AssetEntrySn> implements IService<AssetEntrySn> {

}
