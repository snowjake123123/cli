package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsRepaymentBillBase;
import com.huake.erp.fms.vo.req.FmsRepaymentBillBaseReqVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentBillBasePageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 还款单业务持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-13
 */
@Mapper
public interface FmsRepaymentBillMapper extends BaseMapper<FmsRepaymentBillBase> {

    /**
     * 列表查询
     *
     * @param page  分页模型
     * @param orgId 组织id
     * @param reqVo 查询参数
     * @return 还款单列表
     */
    @DataScope(tableAlias = "frbb", tableColumn = "create_by")
    Page<FmsRepaymentBillBasePageVo> listRepaymentBill(Page<FmsRepaymentBillBasePageVo> page,
                                                       @Param("reqVo") FmsRepaymentBillBaseReqVo reqVo,
                                                       @Param("orgId") Long orgId);

    /**
     * 查询是否是全景权限
     *
     * @param permissionVo 权限参数
     * @return 是否是全景权限
     */
    @DataScope(tableAlias = "frbb", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
