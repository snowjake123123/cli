package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.vo.req.BizSaleInquirySheetReqVo;
import com.huake.erp.business.vo.req.BizSaleSheetStatusReqVo;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetPageVO;
import com.huake.erp.business.vo.resp.BizSaleInquirySheetRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-23
 */
@Mapper
public interface BizSaleInquirySheetMapper extends BaseMapper<BizSaleInquirySheet> {


    /**
     * 分页查询销售询价单列表
     *
     * @param page       分页模型
     * @param sheetReqVo 查询参数包装类
     * @return 销售询价单列表
     */
    @AccessControl
    Page<BizSaleInquirySheetPageVO> findList(Page<BizSaleInquirySheetPageVO> page,
                                             @Param("sheetReqVo") BizSaleInquirySheetReqVo sheetReqVo);

    /**
     * 查询全部销售询价单列表
     *
     * @param sheetReqVo 查询参数包装类
     * @return 销售询价单列表
     */
    @AccessControl
    List<BizSaleInquirySheetPageVO> findList(@Param("sheetReqVo") BizSaleInquirySheetReqVo sheetReqVo);

    /**
     * 根据id获取询价单详情
     *
     * @param id 询价单id
     * @return 销售询价单详情信息
     */
    BizSaleInquirySheetRespVo findById(@Param("id") Long id, @Param("orgId") Long orgId);


    /**
     * 批量操作（作废/关闭）
     *
     * @param statusReqVo 参数实体类
     * @return 是否成功
     */
    int editBatchIds(@Param("statusReqVo") BizSaleSheetStatusReqVo statusReqVo);

    @AccessControl
    List<DownListVo> enquirers(@Param("reqVo") BizSaleInquirySheetReqVo sheetReqVo);

    @AccessControl
    List<DownListVo> funnelCooperation(@Param("reqVo") BizSaleInquirySheetReqVo sheetReqVo);

    @AccessControl
    List<DownListVo> funnelCreator(@Param("reqVo") BizSaleInquirySheetReqVo sheetReqVo);

    @AccessControl
    List<DownListVo> funnelCustomerManager(@Param("reqVo") BizSaleInquirySheetReqVo sheetReqVo);

    /**
     * 根据销售询价单ID查询销售询价单的询价产品对应的所有采购询价单的产品对应的所有销售询价单
     *
     * @param id 销售询价单ID
     * @return 销售询价单信息
     */
    List<BizSaleInquirySheet> querySaleInquiryBySaleInquiryId(@Param("id") Long id);

    List<Integer> querySheetStatusByIds(@Param("saleInquiryIds") List<Long> saleInquiryIds);

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return 是否有权限
     */
    boolean isPanoramaPermission(@Param("sheetReqVo") BizOrderPermissionVo permissionVo);
}
