package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderChangeReqVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderChangeListVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 采购订单变更 Mapper 接口
 *
 * @author 杨海生
 * @since 2026-2-27
 */
@Mapper
public interface BizPurchaseOrderChangeMapper extends BaseMapper<BizPurchaseOrderChange> {

    /**
     * 分页查询变更单列表
     */
    @DataScope(tableAlias = {"bpoc", "bpoc"}, tableColumn = {"prepared_by", "source_prepared_by"})
    Page<BizPurchaseOrderChangeListVo> findList(Page<?> page, @Param("reqVo") BizPurchaseOrderChangeReqVo reqVo);

    /**
     * 获取变更人漏斗数据（分页）
     */
    @DataScope(tableAlias = {"bpoc", "bpoc"}, tableColumn = {"prepared_by", "source_prepared_by"})
    Page<SysUser> getChangePersonList(Page<?> page, @Param("reqVo") BizPurchaseOrderChangeReqVo reqVo);

    /**
     * 获取制单人漏斗数据（分页）
     */
    @DataScope(tableAlias = {"bpoc", "bpoc"}, tableColumn = {"prepared_by", "source_prepared_by"})
    Page<SysUser> getSourcePreparedByList(Page<?> page, @Param("reqVo") BizPurchaseOrderChangeReqVo reqVo);

    @Delete("DELETE FROM biz_purchase_order_change WHERE id = #{id}")
    int physicalDeleteById(@Param("id") Long id);

    @DataScope(tableAlias = {"bpoc", "bpoc"}, tableColumn = {"prepared_by", "source_prepared_by"})
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
