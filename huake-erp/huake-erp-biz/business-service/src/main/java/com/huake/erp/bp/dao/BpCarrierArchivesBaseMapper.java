package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpCarrierExportVo;
import com.huake.erp.bp.vo.req.BpCarrierRecordReqVo;
import com.huake.erp.bp.vo.req.app.BpAppArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpCarrierArchivesListPageVo;
import com.huake.erp.bp.vo.resp.BpCarrierRecordRespVo;
import com.huake.erp.bp.vo.resp.BpJointNameExtRespVo;
import com.huake.erp.bp.vo.resp.app.BpAppArchivesRespVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Mapper
public interface BpCarrierArchivesBaseMapper extends BaseMapper<BpCarrierArchivesBase> {

    /**
     * 分页查询承运商列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 承运商列表
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpCarrierArchivesListPageVo> findList(Page<BpCarrierArchivesListPageVo> page,
                                               @Param("reqVo") BpCarrierArchivesReqVo reqVo);

    /**
     * 查询全部承运商
     *
     * @param reqVo 查询参数
     * @return 承运商列表
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    List<BpCarrierArchivesListPageVo> findList(@Param("reqVo") BpCarrierArchivesReqVo reqVo);

    /**
     * 承运记录列表
     *
     * @param page  分页模型
     * @param reqVo 请求参数
     * @return 承运记录列表
     */
    Page<BpCarrierRecordRespVo> listCarrierRecord(Page<BpCarrierRecordRespVo> page,
                                                  @Param("reqVo") BpCarrierRecordReqVo reqVo);


    Page<DownListVo> settlementTypeFunnel(@Param("page") Page<DownListVo> page,
                                          @Param("reqVo") BpCarrierRecordReqVo reqVo);

    /**
     * 校验是否有引用的单据
     *
     * @param ids 承运商id
     * @return 是否有关联
     */
    Boolean verifyReferenced(@Param("ids") List<Long> ids);

    /**
     * 根据节点id查询节点下所有承运商id
     *
     * @param childrenId 节点id
     * @return 节点下所有承运商id集合
     */
    List<Long> listCarrierIdByCategoryId(@Param("childrenId") List<Long> childrenId);

    /**
     * 查询导出数据
     *
     * @param reqVo 查询条件
     * @return 数据集合
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    List<BpCarrierExportVo> selectExportInfos(@Param("reqVo") BpCarrierArchivesReqVo reqVo);

    /**
     * app端根据分类id获取档案信息集合
     *
     * @param page  分页模型
     * @param reqVo 请求参数
     * @return 档案信息集合
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpAppArchivesRespVo> listAppArchives(Page<BpAppArchivesRespVo> page,
                                              @Param("reqVo") BpAppArchivesReqVo reqVo);

    /**
     * 获取未拼接的分类名称和分管人名称
     *
     * @param ids 供货商id集合
     * @return 信息
     */
    List<BpJointNameExtRespVo> getCategoryNameAndChargeUserNameByCarrierIds(@Param("ids") List<Long> ids);

    /**
     * 根据承运商id获取有权限的承运商信息
     *
     * @param id                承运商id
     * @param orgId             组织id
     * @param permissionParamVo 权限参数
     * @return 承运商信息
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    int detailPermissionCheck(@Param("id") Long id,
                              @Param("orgId") Long orgId,
                              @Param("reqVo") PermissionParamVo permissionParamVo);

    /**
     * 根据承运商id集合查询承运商信息
     *
     * @param ids               承运商id集合
     * @param orgId             组织id
     * @param permissionParamVo 权限参数
     * @return 承运商信息集合
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    List<BpCarrierArchivesBase> queryBatchIds(@Param("ids") List<Long> ids,
                                              @Param("orgId") Long orgId,
                                              @Param("reqVo") PermissionParamVo permissionParamVo);
}
