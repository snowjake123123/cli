package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsBoxingParcelPd;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroupBack;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPageVo;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPdParcelsResp;
import com.huake.erp.wms.vo.resp.WmsPackingLabelingDo;
import com.huake.erp.wms.vo.resp.WmsPackingPageVo;
import com.huake.erp.wms.vo.resp.WmsPackingProductBaseResp;
import com.huake.erp.wms.vo.resp.WmsPackingProductResp;
import com.huake.erp.wms.vo.search.WmsPackingQueryReq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 拣配包装单基础信息表(WmsPackingBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-04-28
 */
@Mapper
public interface WmsPackingBaseMapper extends BaseMapper<WmsPackingBase> {

    /**
     * 列表查询
     *
     * @param queryReq 筛选条件
     * @param page     分页
     * @return 查询结果
     */
    @AccessControl
    Page<WmsPackingPageVo> getWmsPackingPageList(@Param("queryReq") WmsPackingQueryReq queryReq,
                                                 Page<WmsPackingPageVo> page);

    /**
     * 根据拣配包装单id分页获取相关产品信息列表
     *
     * @param packingId 拣配包装单id
     * @return 产品信息列表
     */
    List<WmsPackingProductResp> findProductByPackingId(@Param("packingId") Long packingId);

    /**
     * 获取拣配包装单详情
     *
     * @param packingId 拣配包装单id
     * @return 获取拣配包装单对象
     */
    List<WmsPackingUpdateParcelGroup> findParcelGroupsByPackingId(@Param("packingId") Long packingId);

    List<WmsBoxingParcelPd> findParcelPdInfosByPackingId(@Param("packingId") Long packingId);

    List<WmsDeclarationDocumentsParcelGroupBack> findDocumentParcelPdInfosByPackingId(@Param("packingId") Long packingId);

    /**
     * 根据包裹id获取相关产品信息列表
     *
     * @param parcelGroupId 包裹id
     * @return 产品信息列表
     */
    List<WmsPackingProductBaseResp> findProductByParcelGroupId(@Param("parcelGroupId") Long parcelGroupId);

    @AccessControl
    Page<WmsMobilePackingPageVo> mobilePageList(@Param("queryReq") WmsPackingQueryReq req,
                                                @Param("orgId") Long orgId,
                                                Page<WmsMobilePackingPageVo> page);

    List<WmsMobilePackingPdParcelsResp> parcelsByPdId(@Param("packingId") Long packingId, @Param("packingProductId") Long packingProductId);

    List<WmsPackingLabelingDo> selectParcelPdsByPackingId(@Param("packingId") Long packingId);

    List<DownListVo> findParcelsByPackingId(Long sourceBillId);


    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @AccessControl
    Page<SysUser> selectCreators(@Param("queryReq") WmsPackingQueryReq queryReq, Page<SysUser> page);

    @AccessControl
    Page<DownListVo> salePrepared(@Param("queryReq") WmsPackingQueryReq queryReq, Page<DownListVo> page);

    /**
     * 源制单人列表
     *
     * @return 源制单人列表
     */
    @AccessControl
    Page<SysUser> selectSourceCreators(@Param("queryReq") WmsPackingQueryReq queryReq, Page<SysUser> page);

    @AccessControl
    Page<DownListVo> carriers(@Param("queryReq") WmsPackingQueryReq queryReq, Page<DownListVo> page);

    @AccessControl
    Page<SysUser> follower(@Param("queryReq") WmsPackingQueryReq queryReq, Page<SysUser> page);

    @AccessControl
    Page<SysUser> prepared(@Param("queryReq") WmsPackingQueryReq queryReq, Page<SysUser> page);

    @DataScope(tableAlias = {"wpb", "wpb"}, tableColumn = {"create_by", "follower_id"})
    Page<SysUser> follower(@Param("queryReq") WmsPackingQueryReq queryReq, @Param("orgId") Long orgId, Page<SysUser> page);

    /**
     * 根据id删除拣配包装单信息
     *
     * @param packingIdList 拣配包装单id集合
     */
    void physicsDeleteBatchIds(@Param("packingIdList") List<Long> packingIdList);

    /**
     * 检查是否有全景权限
     *
     * @param permissionVo 权限查询参数
     * @return 是否有全景权限
     */
    boolean isPanoramaPermission(@Param("queryReq") BizOrderPermissionVo permissionVo);
}
