package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.vo.req.BizEcommerceOrderPageReqVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderCoordinatorTargetVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderCorrelationVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderTodoUserVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 电商订单主表Mapper
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Mapper
public interface BizEcommerceOrderBaseMapper extends BaseMapper<BizEcommerceOrderBase> {

    /**
     * 电商订单分页查询
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页结果
     */
    @AccessControl
    Page<BizEcommerceOrderPageRespVo> page(@Param("page") Page<BizEcommerceOrderPageRespVo> page,
                                           @Param("reqVo") BizEcommerceOrderPageReqVo reqVo);

    /**
     * 按订单查询待审核人
     *
     * @param orderIds 订单id集合
     * @return 待审核人列表
     */
    List<BizEcommerceOrderTodoUserVo> listTodoUsersByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 电商订单部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 部门分页
     */
    @AccessControl
    Page<DeptIdName> listDept(@Param("page") Page<DeptIdName> page,
                              @Param("reqVo") BizEcommerceOrderPageReqVo reqVo);

    /**
     * 电商订单创建人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 创建人分页
     */
    @AccessControl
    Page<UserIdName> creators(@Param("page") Page<UserIdName> page,
                              @Param("reqVo") BizEcommerceOrderPageReqVo reqVo);

    /**
     * 电商订单制单人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 制单人分页
     */
    @AccessControl
    Page<UserIdName> prepared(@Param("page") Page<UserIdName> page,
                              @Param("reqVo") BizEcommerceOrderPageReqVo reqVo);

    /**
     * 按列表条件查询统计所需订单字段
     *
     * @param reqVo 查询条件
     * @return 订单统计字段列表
     */
    @AccessControl
    List<BizEcommerceOrderCorrelationVo> listCorrelationOrders(@Param("reqVo") BizEcommerceOrderPageReqVo reqVo);

    /**
     * 按列表条件查询批量协作人调整目标
     *
     * @param reqVo 查询条件
     * @return 批量调整目标列表
     */
    @AccessControl
    List<BizEcommerceOrderCoordinatorTargetVo> listCoordinatorTargets(@Param("reqVo") BizEcommerceOrderPageReqVo reqVo);

    /**
     * 批量更新收款信息
     *
     * @param list 收款更新数据
     * @return 更新条数
     */
    int updateReceiptInfos(@Param("list") List<BizEcommerceOrderBase> list);

    /**
     * 详情查看权限校验
     *
     * @param permissionVo 权限参数
     * @return 是否有权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
