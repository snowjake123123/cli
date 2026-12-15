package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.report.CoWrProject;
import com.huake.erp.co.vo.req.report.CoWrProjectPageReqVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrProjectPageRespVo;
import com.huake.erp.co.vo.resp.report.CoWrStatusCountVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-项目方案 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Mapper
public interface CoWrProjectMapper extends BaseMapper<CoWrProject> {

    /**
     * 项目方案分页查询
     *
     * @param page  分页参数
     * @param reqVo 查询参数
     * @return 分页结果
     */
    Page<CoWrProjectPageRespVo> page(Page<CoWrProjectPageRespVo> page, @Param("reqVo") CoWrProjectPageReqVo reqVo);

    /**
     * 项目方案列表动态漏斗查询
     *
     * @param page  分页参数
     * @param reqVo 查询参数（funnelFieldType 指定漏斗字段）
     * @return 漏斗选项分页结果
     */
    Page<CoWrFunnelItemVo> funnel(Page<CoWrFunnelItemVo> page, @Param("reqVo") CoWrProjectPageReqVo reqVo);

    /**
     * 按审批状态统计数量（与列表同口径）
     *
     * @param reqVo 查询参数
     * @return 状态数量集合
     */
    List<CoWrStatusCountVo> countByApprovalStatus(@Param("reqVo") CoWrProjectPageReqVo reqVo);

    /**
     * 按实施状态统计数量（与列表同口径）
     *
     * @param reqVo 查询参数
     * @return 状态数量集合
     */
    List<CoWrStatusCountVo> countByImplStatus(@Param("reqVo") CoWrProjectPageReqVo reqVo);

    /**
     * 查询当日已生成的最大方案编号（FA-YYMMDD- 前缀）
     *
     * @param orgId    组织ID
     * @param prefix   编号前缀
     * @return 最大编号，无则返回 null
     */
    String selectMaxCode(@Param("orgId") Long orgId, @Param("prefix") String prefix);

    /**
     * 统计当前用户是否为该单据的审批人（待办或已处理，用于审批场景查看详情）
     *
     * @param projectId 项目方案ID
     * @param userId    当前用户ID
     * @return 审批记录数量
     */
    int countApprover(@Param("projectId") Long projectId, @Param("userId") Long userId);
}
