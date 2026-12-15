package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrGradeEvaluation;
import com.huake.erp.hr.vo.req.HrGradeEvaluationReqVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationRespVo;
import com.huake.erp.hr.vo.resp.HrGradeEvaluationStatisticsRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 职级评估 Mapper
 *
 * @author lwk
 * @since 2026-07-02
 */
@Mapper
public interface HrGradeEvaluationMapper extends BaseMapper<HrGradeEvaluation> {

    @AccessControl()
    Page<HrGradeEvaluationRespVo> getPage(Page<HrGradeEvaluationRespVo> page, @Param("reqVo") HrGradeEvaluationReqVo reqVo);

    @AccessControl()
    Page<DownListVo> funnelDept(Page<DownListVo> page, @Param("reqVo") HrGradeEvaluationReqVo reqVo);

    @AccessControl()
    Page<DownListVo> funnelPost(Page<DownListVo> page, @Param("reqVo") HrGradeEvaluationReqVo reqVo);

    @AccessControl()
    Page<DownListVo> funnelResponsible(Page<DownListVo> page, @Param("reqVo") HrGradeEvaluationReqVo reqVo);

    /**
     * 查询评估统计数据（我的+状态计数）
     *
     * @param reqVo 查询条件
     * @return 统计结果
     */
    @AccessControl()
    HrGradeEvaluationStatisticsRespVo statistics(@Param("reqVo") HrGradeEvaluationReqVo reqVo);

    /**
     * 查询评估详情（关联申请+员工+职级信息）
     *
     * @param id 评估ID
     * @return 评估详情
     */
    HrGradeEvaluationDetailRespVo getDetail(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 查询评估是否有全景权限
     *
     * @param permissionVo 权限查询条件
     * @return 是否有全景权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
