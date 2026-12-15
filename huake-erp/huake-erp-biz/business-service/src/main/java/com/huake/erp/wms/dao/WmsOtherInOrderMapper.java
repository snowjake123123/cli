package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.vo.search.WmsOtherReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WmsOtherInOrderMapper extends BaseMapper<WmsOtherInOrder> {
    @AccessControl
    Page<WmsOtherInOrder> selectPageByReq(@Param("req") WmsOtherReqVo req,
                                          Page<WmsOtherInOrder> page);

    WmsOtherInOrder selectOrder(@Param("id") Long id);

    @AccessControl
    Page<SysUserListVo> funnelPrepared(@Param("req") WmsOtherReqVo req,
                                       Page<SysUserListVo> page);

    @AccessControl
    Page<SysUserListVo> funnelCreator(@Param("req") WmsOtherReqVo req,
                                     Page<SysUserListVo> page);

    /**
     * 校验其它入库单全景详情权限。
     *
     * @param permissionVo 单据及用户权限范围
     * @return 是否具有详情查看权限
     */
    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);
}
