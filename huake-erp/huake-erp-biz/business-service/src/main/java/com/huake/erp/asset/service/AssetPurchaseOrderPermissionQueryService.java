package com.huake.erp.asset.service;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.asset.dao.AssetPurchaseOrderMapper;
import com.huake.erp.asset.entity.AssetPurchaseOrder;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.AbstractOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.stereotype.Service;

/**
 * 资产采购单全景图 / 存在性校验注册
 * <p>
 * 只服务全景图框架：{@code BizOrderPreAuthorizeService} 按 {@link PanoramaTemplateData} 找到本类，
 * 用 {@link #isPanoramaPermission} 判定跨模块跳转能否查看本单，用 {@code isOrderExists}
 * （继承自 {@link AbstractOrderQueryService}）判定单据是否存在。
 * <p>
 * 业务接口（详情、编辑、提交、取消提交、删除、撤回）的越权闸门在
 * {@link AssetDataScopeService#requirePurchaseOrder}，不在本类；删掉本类只影响全景图侧的查看判定。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.ASSET_PURCHASE_ORDER)
@Service
public class AssetPurchaseOrderPermissionQueryService extends AbstractOrderQueryService<AssetPurchaseOrderMapper, AssetPurchaseOrder>
        implements IPanoramaService {

    /**
     * 全景图查看权限：组织 + 角色数据范围，SQL 片段与列表同源
     *
     * @param permissionVo 权限校验条件（orderId、orgId、userIdsPermission）
     * @return 是否有查看权限
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        if (ObjectUtil.isEmpty(permissionVo.getOrderId())) {
            return false;
        }
        return baseMapper.isPanoramaPermission(permissionVo);
    }
}
