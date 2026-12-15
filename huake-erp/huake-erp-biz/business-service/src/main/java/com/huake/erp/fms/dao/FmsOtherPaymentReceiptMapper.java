package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsOtherPaymentReceipt;
import com.huake.erp.fms.vo.req.FmsOtherPaymentReceiptSelVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 其他收付款单 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-07-19
 */
@Mapper
public interface FmsOtherPaymentReceiptMapper extends BaseMapper<FmsOtherPaymentReceipt> {

    /**
     * 其他收款单/其他付款单-分页
     *
     * @param page  分页数据
     * @param selVo 查询数据
     * @return 其他收款单/其他付款单-分页数据
     */
    @DataScope(tableAlias = "rece", tableColumn = "create_by")
    Page<FmsOtherPaymentReceipt> page(@Param("page") Page<FmsOtherPaymentReceipt> page,
                                      @Param("selVo") FmsOtherPaymentReceiptSelVo selVo);

    /**
     * 是否有权限查询
     *
     * @param permissionVo 权限参数
     * @return 是否有权限
     */
    @DataScope(tableAlias = "rece", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("selVo") BizOrderPermissionVo permissionVo);
}
