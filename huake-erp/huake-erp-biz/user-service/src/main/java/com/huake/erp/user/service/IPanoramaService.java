package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;

/**
 * @author heyangyang
 * @since 2025-09-05
 */
public interface IPanoramaService {

    /**
     * 是否启用"全部权限优先"判断
     *
     * @return 是否启用"全部权限优先"判断
     */
    default boolean enableAllPermissionFirst() {
        return true;
    }

    /**
     * 判断权限是否存在数据
     *
     * @param vo 订单权限VO
     * @return 是否存在权限数据
     */
    default boolean checkPanoramaPermission(BizOrderPermissionVo vo) {
        if (enableAllPermissionFirst() && CollUtil.contains(vo.getUserIdsPermission(), NumberConstants.LONG_ZERO)) {
            return true;
        }
        return isPanoramaPermission(vo);
    }

    /**
     * 判断权限是否存在数据
     *
     * @param permissionVo 查询条件 (orgId 以及 userIdsPermission 是必须要传递的数据)
     * @return 是否存在权限数据
     */
    boolean isPanoramaPermission(BizOrderPermissionVo permissionVo);

}
