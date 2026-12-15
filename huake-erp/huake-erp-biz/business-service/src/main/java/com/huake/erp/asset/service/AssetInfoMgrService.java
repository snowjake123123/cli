package com.huake.erp.asset.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetInfoMgrMapper;
import com.huake.erp.asset.entity.AssetInfoMgr;
import org.springframework.stereotype.Service;

/**
 * 资产档案管理信息 服务实现类
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Service
public class AssetInfoMgrService extends ServiceImpl<AssetInfoMgrMapper, AssetInfoMgr> implements IService<AssetInfoMgr> {

}
