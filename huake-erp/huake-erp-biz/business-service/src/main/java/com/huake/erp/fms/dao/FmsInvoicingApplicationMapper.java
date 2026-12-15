package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.trace.BizPaymentRecordTraceVo;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.vo.req.FmsInvoicingApplicationPageReqVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationCreatorVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationDeptVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationPageRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 开票申请单 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Mapper
public interface FmsInvoicingApplicationMapper extends BaseMapper<FmsInvoicingApplication> {

    /**
     * 分页获取开票申请信息
     *
     * @param pageReq 分页信息
     * @param reqVo   查询条件
     * @return 开票申请信息
     */
    @DataScope(tableAlias = {"fia", "ccu"}, tableColumn = {"create_by", "user_id"})
    Page<FmsInvoicingApplicationPageRespVo> page(@Param("page") Page<FmsInvoicingApplicationPageRespVo> pageReq,
                                                 @Param("record") FmsInvoicingApplicationPageReqVo reqVo);

    @DataScope(tableAlias = {"fia", "ccu"}, tableColumn = {"create_by", "user_id"})
    Page<FmsInvoicingApplicationCreatorVo> creator(@Param("page") Page<FmsInvoicingApplicationCreatorVo> page,
                                                   @Param("reqVo") FmsInvoicingApplicationPageReqVo selVo);

    @DataScope(tableAlias = {"fia", "ccu"}, tableColumn = {"create_by", "user_id"})
    Page<FmsInvoicingApplicationDeptVo> dept(@Param("page") Page<FmsInvoicingApplicationDeptVo> page,
                                             @Param("reqVo") FmsInvoicingApplicationPageReqVo selVo);


    List<BizPaymentRecordTraceVo.InvoicingApplicationTraceVo> getInvoicingApplicationTraceVoBySaleOrderId(@Param("saleId") Long saleId,
                                                                                                          @Param("saleType") Integer saleType);

    /**
     * 检查是否有开票申请单权限
     *
     * @param permissionVo 权限信息
     * @return 是否有权限
     */
    @DataScope(tableAlias = {"app", "ccu"}, tableColumn = {"create_by", "user_id"})
    boolean isPanoramaPermission(@Param("record") BizOrderPermissionVo permissionVo);
}
