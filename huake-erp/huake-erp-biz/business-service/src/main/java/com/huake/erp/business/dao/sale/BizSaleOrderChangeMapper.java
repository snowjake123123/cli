package com.huake.erp.business.dao.sale;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.vo.req.sale.BizSaleOrderChangeReqVo;
import com.huake.erp.business.vo.resp.BizSaleOrderChangeListVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 销售订单变更 Mapper 接口
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Mapper
public interface BizSaleOrderChangeMapper extends BaseMapper<BizSaleOrderChange> {

    /**
     * 分页查询变更单列表
     */
    @DataScope(tableAlias = {"bsoc", "bsoc"}, tableColumn = {"prepared_by", "source_prepared_by"})
    Page<BizSaleOrderChangeListVo> findList(Page<?> page, @Param("reqVo") BizSaleOrderChangeReqVo reqVo);

    /**
     * 获取变更人漏斗数据（分页）
     */
    @DataScope(tableAlias = {"bsoc", "bsoc"}, tableColumn = {"prepared_by", "source_prepared_by"})
    Page<SysUser> getChangePersonList(Page<?> page, @Param("reqVo") BizSaleOrderChangeReqVo reqVo);

    /**
     * 获取制单人漏斗数据（分页）
     */
    @DataScope(tableAlias = {"bsoc", "bsoc"}, tableColumn = {"prepared_by", "source_prepared_by"})
    Page<SysUser> getSourcePreparedByList(Page<?> page, @Param("reqVo") BizSaleOrderChangeReqVo reqVo);

    @Delete("DELETE FROM biz_sale_order_change WHERE id = #{id}")
    int physicalDeleteById(@Param("id") Long id);

    @DataScope(tableAlias = {"bsoc", "bsoc"}, tableColumn = {"prepared_by", "source_prepared_by"})
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
