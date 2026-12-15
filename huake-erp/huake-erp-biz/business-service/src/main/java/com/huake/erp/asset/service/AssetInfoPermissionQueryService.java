package com.huake.erp.asset.service;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.asset.dao.AssetInfoMapper;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 资产档案全景图 / 存在性校验注册
 * <p>
 * 只服务全景图框架：{@code BizOrderPreAuthorizeService} 按 {@link PanoramaTemplateData} 找到本类，
 * 用 {@link #isPanoramaPermission} 判定跨模块跳转能否查看本档案，用 {@code isOrderExists}
 * （继承自 {@link AbstractOrderQueryService}）判定档案是否存在。
 * <p>
 * 业务接口（详情、编辑、删除、记录页签）的越权闸门在 {@link AssetDataScopeService#requireAssetInfo}，
 * 不在本类；删掉本类只影响全景图侧的查看判定。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.ASSET_INFO)
@Service
public class AssetInfoPermissionQueryService extends AbstractOrderQueryService<AssetInfoMapper, AssetInfo>
        implements IPanoramaService {

    @Resource
    private AssetDataScopeService dataScopeService;

    /**
     * 全景图查看权限：组织走 SQL，分类授权在 Java 侧补判
     * <p>
     * 档案不走角色数据权限，框架入参 {@link BizOrderPermissionVo} 携带的 userIdsPermission 不参与判定；
     * SQL 只判存在性 + 组织归属，通过后再判分类可见性，与档案接口闸门取同一口径。
     *
     * @param permissionVo 权限校验条件（orderId、orgId）
     * @return 是否有查看权限
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        Long assetId = permissionVo.getOrderId();
        if (ObjectUtil.isEmpty(assetId) || !baseMapper.isPanoramaPermission(permissionVo)) {
            return false;
        }
        return dataScopeService.matchesCategoryAuth(assetId);
    }
}
