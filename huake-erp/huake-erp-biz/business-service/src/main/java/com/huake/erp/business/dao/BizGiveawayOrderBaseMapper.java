package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.vo.req.BizGiveawayOrderBaseReqVo;
import com.huake.erp.business.vo.req.BizGiveawaySourceOrderReqVo;
import com.huake.erp.business.vo.resp.BizGiveawayOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizGiveawaySourceOrderPageVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 赠品订单基础信息表(BizGiveawayOrderBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-09-18
 */
@Mapper
public interface BizGiveawayOrderBaseMapper extends BaseMapper<BizGiveawayOrderBase> {

    /**
     * 根据数据权限查询赠品单列表
     *
     * @param reqVo 查询入参
     * @param page  分页
     * @return 列表数据
     */
    @DataScope(tableAlias = "biz_giveaway_order_base", tableColumn = "create_by")
    Page<BizGiveawayOrderBasePageVo> findList(@Param("reqVo") BizGiveawayOrderBaseReqVo reqVo,
                                              Page<BizGiveawayOrderBasePageVo> page);

    /**
     * 获取满足筛选条件的内销订单
     *
     * @param reqVo 查询入参
     * @param page  分页
     * @return 列表数据
     */
    @DataScope(tableAlias = "bdob", tableColumn = "create_by")
    Page<BizGiveawaySourceOrderPageVo> getDomesticOrders(@Param("reqVo") BizGiveawaySourceOrderReqVo reqVo,
                                                         Page<BizGiveawaySourceOrderPageVo> page);

    /**
     * 获取满足筛选条件的出口订单
     *
     * @param reqVo 查询入参
     * @param page  分页
     * @return 列表数据
     */
    @DataScope(tableAlias = "biz_export_order_base", tableColumn = "create_by")
    Page<BizGiveawaySourceOrderPageVo> getExportOrders(@Param("reqVo") BizGiveawaySourceOrderReqVo reqVo,
                                                       Page<BizGiveawaySourceOrderPageVo> page);

    @DataScope(tableAlias = "biz_giveaway_order_base", tableColumn = "create_by")
    List<SysUser> creators(@Param("reqVo") PermissionParamVo permissionParam,
                           @Param("tab") Integer tab,
                           @Param("orgId") Long orgId);

    /**
     * 查询销售订单关联的赠品订单
     *
     * @param orderIds 销售订单ids
     * @return #{@link BizGiveawayOrderBasePageVo}
     */
    List<BizGiveawayOrderBasePageVo> getGiveawayOrderBaseList(@Param("orderIds") List<Long> orderIds);


}
