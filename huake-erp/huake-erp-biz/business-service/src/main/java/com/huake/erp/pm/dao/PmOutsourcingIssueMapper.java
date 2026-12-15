package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssuePageRespVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外发料单-基础信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-08-20
 */
@Mapper
public interface PmOutsourcingIssueMapper extends BaseMapper<PmOutsourcingIssue> {

    /**
     * 获取未完成委外发料单数量
     *
     * @param orderId 订单id
     * @param issueId
     * @return 未完成委外发料单数量
     */
    int countUnCompleteIssue(@Param("orderId") Long orderId, @Param("issueId") Long issueId);

    /**
     * 分页查询委外发料单
     *
     * @param page 分页参数
     * @param reqVo 查询参数
     * @return 委外发料单列表
     */
    @AccessControl
    Page<PmOutsourcingIssuePageRespVo> page(@Param("page") Page<PmOutsourcingIssuePageRespVo> page, @Param("reqVo") PmOutsourcingIssueReqVo reqVo);

    /**
     * 获取制单人漏斗筛选数据
     *
     * @param reqVo 查询参数
     * @return 制单人漏斗筛选数据
     */
    @AccessControl
    List<SysUser> funnelPrepared(@Param("reqVo") PmOutsourcingIssueReqVo reqVo);

    /**
     * 获取协作人漏斗筛选数据
     *
     * @param reqVo 查询参数
     * @return 协作人漏斗筛选数据
     */
    @AccessControl
    List<SysUser> funnelCooperation(@Param("reqVo") PmOutsourcingIssueReqVo reqVo);

    /**
     * 获取源制单人筛选数据
     *
     * @param reqVo 查询参数
     * @return 源制单人筛选数据
     */
    @AccessControl
    List<SysUser> funnelSourcePrepared(@Param("reqVo") PmOutsourcingIssueReqVo reqVo);

    /**
     * 获取部门漏斗筛选数据
     *
     * @param reqVo 查询参数
     * @return 部门漏斗筛选数据
     */
    @AccessControl
    List<SysDept> funnelDepartment(@Param("reqVo") PmOutsourcingIssueReqVo reqVo);

    /**
     * 获取销售制单人漏斗筛选数据
     *
     * @param reqVo 查询参数
     * @return 销售制单人漏斗筛选数据
     */
    @AccessControl
    List<SysUser> funnelSalePrepared(@Param("reqVo") PmOutsourcingIssueReqVo reqVo);

    /**
     * 获取创建人漏斗筛选数据
     *
     * @param reqVo 查询参数
     * @return 创建人漏斗筛选数据
     */
    List<SysUser> funnelCreator(@Param("reqVo") PmOutsourcingIssueReqVo reqVo);

    /**
     * 委外拣配单 选单下拉窗口数据查询
     * @param
     * @return
     */
    Page<PmOutsourcingIssue> packingSelectUsefulList(@Param("page") Page<PmOutsourcingIssuePageRespVo> page,
                                                     @Param("reqVo") PageVO reqVo);

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
