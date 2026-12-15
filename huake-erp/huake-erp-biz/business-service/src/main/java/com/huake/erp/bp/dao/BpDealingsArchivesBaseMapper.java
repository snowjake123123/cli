package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.vo.req.BpDealingsArchivesReqVo;
import com.huake.erp.bp.vo.req.BpDealingsExportVo;
import com.huake.erp.bp.vo.req.app.BpAppArchivesReqVo;
import com.huake.erp.bp.vo.resp.BpDealingsArchivesListPageVo;
import com.huake.erp.bp.vo.resp.app.BpAppArchivesRespVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-03
 */
@Mapper
public interface BpDealingsArchivesBaseMapper extends BaseMapper<BpDealingsArchivesBase> {

    /**
     * 分页查询服务商列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 服务商列表
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<BpDealingsArchivesListPageVo> findList(Page<BpDealingsArchivesListPageVo> page,
                                                @Param("reqVo") BpDealingsArchivesReqVo reqVo);

    /**
     * 查询全部服务商列表
     *
     * @param req 查询参数
     * @return 服务商列表
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    List<BpDealingsArchivesListPageVo> findList(@Param("reqVo") BpDealingsArchivesReqVo req);

    /**
     * 根据节点id查询节点下所有服务商id
     *
     * @param childrenId 节点id
     * @return 服务商id集合
     */
    List<Long> listDealingsIdsByCategoryId(@Param("childrenId") List<Long> childrenId);

    /**
     * 查询导出数据
     *
     * @param reqVo 查询条件
     * @return 数据集合
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    List<BpDealingsExportVo> selectExportInfos(@Param("reqVo") BpDealingsArchivesReqVo reqVo);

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
     * 根据服务商id获取有权限的承运商信息
     *
     * @param id                服务商id
     * @param orgId             组织id
     * @param permissionParamVo 权限参数
     * @return 服务商信息
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    int detailPermissionCheck(@Param("id") Long id,
                              @Param("orgId") Long orgId,
                              @Param("reqVo") PermissionParamVo permissionParamVo);
}
