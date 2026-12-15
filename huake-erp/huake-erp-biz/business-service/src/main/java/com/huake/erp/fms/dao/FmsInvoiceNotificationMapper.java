package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsInvoiceNotification;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationReqVo;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationPageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 开票通知单基础信息表(FmsInvoiceNotification)表数据库访问层
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Mapper
public interface FmsInvoiceNotificationMapper extends BaseMapper<FmsInvoiceNotification> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    FmsInvoiceNotificationVo getDetail(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 查询指定行数据
     *
     * @param reqVo 筛选条件
     * @param page  分页对象
     * @return 对象列表
     */
    @DataScope(tableAlias = {"fin", "bcu"}, tableColumn = {"create_by", "user_id"})
    Page<FmsInvoiceNotificationPageVo> findPage(@Param("req") FmsInvoiceNotificationReqVo reqVo,
                                                Page<FmsInvoiceNotificationPageVo> page);

    @DataScope(tableAlias = {"fin", "bcu"}, tableColumn = {"create_by", "user_id"})
    Page<SysUser> creatorFunnel(Page<SysUser> page, @Param("req") FmsInvoiceNotificationReqVo reqVo);

    @DataScope(tableAlias = {"fin", "bcu"}, tableColumn = {"create_by", "user_id"})
    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);
}
