package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.pm.entity.PmProductionRequisition;
import com.huake.erp.pm.vo.req.PmProductionRequisitionReqVo;
import com.huake.erp.pm.vo.resp.PMProductionRequisitionRespVo;
import com.huake.erp.pm.vo.resp.PmProductionRequisitionPageRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 生产领料单基础信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@Mapper
public interface PmProductionRequisitionMapper extends BaseMapper<PmProductionRequisition> {

    /**
     * 分页查询生产领料单列表
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 查询结果
     */
    @AccessControl
    Page<PmProductionRequisitionPageRespVo> page(@Param("page") Page<PmProductionRequisitionPageRespVo> page, @Param("reqVo") PmProductionRequisitionReqVo reqVo);

    /**
     * 查询生产领料单详情
     *
     * @param requisitionId 生产领料单 ID
     * @param orgId         组织 ID
     * @return 详情
     */
    PMProductionRequisitionRespVo getDetailByRequisitionId(@Param("requisitionId") Long requisitionId, @Param("orgId") Long orgId);

    /**
     * 生产领料单制单人漏斗筛选
     *
     * @param reqVo 查询条件
     * @return 制单人列表
     */
    @AccessControl
    List<SysUser> funnelPrepared(@Param("reqVo") PmProductionRequisitionReqVo reqVo);

    /**
     * 生产领料单生产员漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return 生产员列表
     */
    @AccessControl
    List<SysUser> funnelSourcePrepared(@Param("reqVo") PmProductionRequisitionReqVo reqVo);

    /**
     * 生产领料单领料部门漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return 部门列表
     */
    @AccessControl
    List<SysDept> funnelPickerDept(@Param("reqVo") PmProductionRequisitionReqVo reqVo);

    /**
     * 生产领料单领料员漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return 领料员列表
     */
    @AccessControl
    List<SysUser> funnelPicker(@Param("reqVo") PmProductionRequisitionReqVo reqVo);

    /**
     * 生产领料单协作人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return 协作人列表
     */
    @AccessControl
    List<SysUser> funnelCooperation(@Param("reqVo") PmProductionRequisitionReqVo reqVo);

    /**
     * 生产领料单创建人漏斗筛选
     *
     * @param reqVo 筛选条件
     * @return 创建人列表
     */
    @AccessControl
    List<SysUser> funnelCreator(@Param("reqVo") PmProductionRequisitionReqVo reqVo);

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
