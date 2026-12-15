package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.vo.req.BizSaleSheetStatusReqVo;
import com.huake.erp.business.vo.req.purchase.BizPurInquirySheetReqVo;
import com.huake.erp.business.vo.resp.purchase.BizPurInquirySheetPageVo;
import com.huake.erp.business.vo.resp.purchase.BizPurInquirySheetRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Mapper
public interface BizPurInquirySheetMapper extends BaseMapper<BizPurInquirySheet> {


    /**
     * 分页查询销售询价单列表
     *
     * @param page       分页模型
     * @param sheetReqVo 查询参数包装类
     * @return 销售询价单列表
     */
    @AccessControl
    Page<BizPurInquirySheetPageVo> findList(Page<BizPurInquirySheetPageVo> page, @Param("sheetReqVo") BizPurInquirySheetReqVo sheetReqVo);


    Page<BizPurInquirySheetPageVo> findSelectList(Page<BizPurInquirySheetPageVo> page, @Param("sheetReqVo") BizPurInquirySheetReqVo sheetReqVo);

    /**
     * 根据id获取询价单详情
     *
     * @param id 询价单id
     * @return 销售询价单详情信息
     */
    BizPurInquirySheetRespVo findById(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 批量操作（作废/关闭）
     *
     * @param statusReqVo 参数实体类
     * @return 是否成功
     */
    int editBatchIds(@Param("statusReqVo") BizSaleSheetStatusReqVo statusReqVo);

    @DataScope(tableAlias = "bpis", tableColumn = "create_by")
    List<SysUser> enquirers(@Param("reqVo") PermissionParamVo permissionParam, @Param("orgId") Long orgId);


    @AccessControl
    List<DownListVo> funnelCreator(@Param("sheetReqVo") BizPurInquirySheetReqVo sheetReqVo, @Param("paramVo") PermissionParamVo permissionParamVo,
                                   @Param("orgId") Long orgId);

    @AccessControl
    List<DownListVo> funnelCooperation(@Param("sheetReqVo") BizPurInquirySheetReqVo sheetReqVo, @Param("paramVo") PermissionParamVo permissionParamVo,
                                       @Param("orgId") Long orgId);

    @AccessControl
    List<DownListVo> funnelEnquirers(@Param("sheetReqVo") BizPurInquirySheetReqVo sheetReqVo, @Param("paramVo") PermissionParamVo permissionParamVo,
                                     @Param("orgId") Long orgId);

    List<DownListVo> selectFunnelEnquirers(@Param("sheetReqVo") BizPurInquirySheetReqVo sheetReqVo);

    List<DownListVo> selectFunnelCoordinator(@Param("sheetReqVo") BizPurInquirySheetReqVo sheetReqVo);

    /**
     * 获取数据
     *
     * @param permissionVo 查询参数
     * @return 数据
     */
    boolean isPanoramaPermission(@Param("sheetReqVo") BizOrderPermissionVo permissionVo);
}
