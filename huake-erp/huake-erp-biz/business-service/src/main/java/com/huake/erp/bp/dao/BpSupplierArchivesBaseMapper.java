package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesUsedBySkuReqVo;
import com.huake.erp.bp.vo.req.BpSupplierExportVo;
import com.huake.erp.bp.vo.req.app.BpAppArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpArchivesVo;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.bp.vo.resp.BpCommonRespVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesAllListVo;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.app.BpAppArchivesRespVo;
import com.huake.erp.business.vo.req.inq.InqSupplierInquiryRecordReqVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecordVo;
import com.huake.erp.business.vo.resp.inq.InqSupplierInquiryRecordVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-28
 */
@Mapper
public interface BpSupplierArchivesBaseMapper extends BaseMapper<BpSupplierArchivesBase> {

    /**
     * 根据关键字和所选分类查询相关档案
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 所选节点下的所有档案数据
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpSupplierArchivesListPageVo> findList(@Param("page") Page<BpSupplierArchivesListPageVo> page,
                                                @Param("reqVo") BpSupplierArchivesReqVo reqVo);

    Page<BpSupplierArchivesListPageVo> findListUsedBySku(@Param("page") Page<BpSupplierArchivesListPageVo> page,
                                                         @Param("reqVo") BpSupplierArchivesUsedBySkuReqVo reqVo);


    /**
     * 查询所选节点下所有档案信息
     *
     * @param reqVo 请求参数对象
     * @return 档案信息列表
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    List<BpSupplierArchivesListPageVo> findList(@Param("reqVo") BpSupplierArchivesReqVo reqVo);

    /**
     * 查询全部供货商及相关联系人
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 全部供货商
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpSupplierArchivesAllListVo> findSupplierAndContact(Page<BpSupplierArchivesAllListVo> page,
                                                             @Param("reqVo") BpSupplierArchivesReqVo reqVo);

    /**
     * 查询全部供货商id和名称
     *
     * @param orgId 组织id
     * @return 供货商id和名称集合
     */
    List<BpCommonRespVo> findAll(@Param("orgId") Long orgId);

    /**
     * 根据供货商id查询是否有单据引用该供货商或有未删除的产品档案关联该供货商
     *
     * @param ids 供货商id集合
     * @return 引用的个数
     */
    Long verifyReferenced(@Param("ids") List<Long> ids);

    /**
     * 根据节点id查询节点下所有供货商id集合
     *
     * @param childrenId 节点id
     * @return 供货商id集合
     */
    List<Long> listSupplierIdByCategoryId(@Param("childrenId") List<Long> childrenId);

    /**
     * 查询出有关联产品的供货商
     *
     * @param supplierIds 供货商id
     * @return 关联产品的供货商
     */
    List<Long> verifyRelationProduct(@Param("supplierIds") List<Long> supplierIds);

    /**
     * 查询导出数据
     *
     * @param reqVo 查询条件
     * @return 数据集合
     */
    List<BpSupplierExportVo> selectExportInfos(@Param("reqVo") BpSupplierArchivesReqVo reqVo);

    /**
     * 清空导入批次数据
     *
     * @param ids 批次档案id集合
     */
    void emptyImportBatch(@Param("ids") List<Long> ids);

    /**
     * app端根据分类id获取档案列表
     *
     * @param page  分页模型
     * @param reqVo 请求参数
     * @return 档案列表
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpAppArchivesRespVo> listAppArchives(Page<BpAppArchivesRespVo> page,
                                              @Param("reqVo") BpAppArchivesReqVo reqVo);

    /**
     * 批量插入供货商基础信息
     *
     * @param list 供货商基础信息集合
     */
    void insertBatch(@Param("list") List<BpSupplierArchivesBase> list);

    /**
     * 根据id获取供货商档案基础信息
     *
     * @param id 供货商档案
     * @return 供货商基础信息
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    int detailPermissionCheck(@Param("id") Long id,
                              @Param("orgId") Long orgId,
                              @Param("reqVo") PermissionParamVo permissionParam);

    /**
     * 根据供货商编码批量查询供货商档案
     *
     * @param orgId 组织id
     * @param codes 供货商编码
     * @return 供货商档案集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BpSupplierArchivesBase> listSupplierArchivesByCodes(@Param("orgId") Long orgId,
                                                             @Param("codes") List<String> codes);

    /**
     * 根据供货商名称批量查询供货商档案
     *
     * @param orgId 组织id
     * @param names 供货商名称
     * @return 供货商档案集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BpSupplierArchivesBase> listSupplierArchivesByNames(@Param("orgId") Long orgId,
                                                             @Param("names") List<String> names);

    @InterceptorIgnore(tenantLine = "true")
    List<BpSupplierArchivesBase> queryAll();

    @InterceptorIgnore(tenantLine = "true")
    void updatePerfectionRateById(@Param("supplierId") Long supplierId,
                                  @Param("rate") String rate,
                                  @Param("orgId") Long orgId);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    List<Long> changeUserFunnel(@Param("orgId") Long orgId,
                                @Param("categoryId") Long categoryId,
                                @Param("reqVo") BpSupplierArchivesReqVo reqVo);

    /**
     * 查询总数
     *
     * @param reqVo 查询条件
     * @return {@link Long }
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Long findCount(@Param("reqVo") BpSupplierArchivesReqVo reqVo);

    void batchUpdateSupplierLevel(@Param("supplierIds") List<Long> objIds, @Param("supplierLevel") Integer supplierLevel, @Param("orgId") Long orgId);

    int updateByPrimaryKeySelective(@Param("record") BpSupplierArchivesBase supplierArchivesBase, @Param("supplierIds") List<Long> supplierIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BpSupplierArchivesBase> listBySupplierIds(@Param("supplierIds") List<Long> supplierIds);

    List<BpChargeUserRespVo> querySupplierChargeUser(@Param("supplierIds") List<Long> supplierIds);

    /**
     * 查询业务伙伴档案资料
     *
     * @param objIds 业务伙伴id集合
     * @return 业务伙伴档案资料集合
     */
    List<BpArchivesVo> getBpArchiversByObjIds(@Param("objIds") Set<Long> objIds);

    Page<InqSupplierInquiryRecordVo> getInquiryRecord(@Param("reqVo") InqSupplierInquiryRecordReqVo reqVo, Page<InqSaleInquiryRecordVo> page);
}
