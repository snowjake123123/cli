package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.hr.entity.PerfEvaluation;
import com.huake.erp.hr.vo.req.PerfEvaluationPageSelVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationPageRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluationStatusCountRespVo;
import com.huake.erp.hr.vo.resp.PerfWorkTodoRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 绩效被考核人信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Mapper
public interface PerfEvaluationMapper extends JhBaseMapper<PerfEvaluation> {

    /**
     * 批量新增
     *
     * @param perfEvaluationList 绩效被考核人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("perfEvaluationList") List<PerfEvaluation> perfEvaluationList);

    /**
     * 根据方案获取分发的记录
     *
     * @param schemeIds 方案id集合
     * @return 满足分发的数量
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectBySchemeIdsIgnoreUser(@Param("schemeIds") Set<Long> schemeIds);

    /**
     * 被考核人为我自己的
     *
     * @param page                    分页
     * @param perfEvaluationPageSelVo 查询条件
     * @return 分页数据
     */
    Page<PerfEvaluationPageRespVo> pageMy(@Param("page") Page<PerfEvaluationPageRespVo> page, @Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo);

    List<PerfEvaluationPageRespVo> pageMy(@Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo);

    /**
     * 待我评分的
     *
     * @param page                    分页
     * @param perfEvaluationPageSelVo 查询条件
     * @return 分页数据
     */
    Page<PerfEvaluationPageRespVo> pageToBeEvaluated(@Param("page") Page<PerfEvaluationPageRespVo> page, @Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo);

    List<PerfEvaluationPageRespVo> pageToBeEvaluated(@Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo);

    /**
     * 全部
     *
     * @param page                    分页
     * @param perfEvaluationPageSelVo 查询条件
     * @return 分页数据
     */
    @DataScope(tableAlias = "eval", tableColumn = "assessor_id")
    Page<PerfEvaluationPageRespVo> page(@Param("page") Page<PerfEvaluationPageRespVo> page, @Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo);

    @DataScope(tableAlias = "eval", tableColumn = "assessor_id")
    List<PerfEvaluationPageRespVo> page(@Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo);

    /**
     * 统计不同状态的数量
     *
     * @param perfEvaluationPageSelVo 查询条件
     * @return 不同状态的数量
     */
    @DataScope(tableAlias = "eval", tableColumn = "assessor_id")
    List<PerfEvaluationStatusCountRespVo> countByStatus(@Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo);

    /**
     * 根据绩效方案获取基础信息
     *
     * @param evaluationId 绩效方案id
     * @return 基础信息
     */
    @InterceptorIgnore(tenantLine = "true")
    PerfEvaluationDetailRespVo selectPerfEvaluationRespVoById(Long evaluationId);

    /**
     * 获取已过期的绩效方案
     *
     * @param date 当前时间
     * @return 过期的绩效方案
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfEvaluation> selectExpiredEvaluation(@Param("failureDate") Date date);

    /**
     * 忽略租户更新本考核人信息
     *
     * @param evaluation 绩效方案
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateByIdIgnoreUser(@Param("evaluation") PerfEvaluation evaluation);

    /**
     * 查询已完成评分待公示的绩效评估
     *
     * @author xiaokang
     * @since 2024-10-23
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfEvaluation> selectCompleteEvaluation();

    /**
     * 批量更新
     *
     * @param evaluation    绩效评估信息
     * @param evaluationIds 绩效评估id集合
     */
    void updateByEvaluationBatch(@Param("evaluation") PerfEvaluation evaluation, @Param("evaluationIds") List<Long> evaluationIds);

    /**
     * 工作太数据获取
     *
     * @param userId 用户id
     * @param orgId  组织id
     * @return 工作数据
     */
    PerfWorkTodoRespVo selectPerfWorkTodoResp(@Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 查询全部绩效数量
     *
     * @param perfEvaluationPageSelVo 查询条件
     * @return 绩效数量
     */
    @DataScope(tableAlias = "eval", tableColumn = "assessor_id")
    Integer countAllPerf(@Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo);

    @DataScope(tableAlias = "eval", tableColumn = "assessor_id")
    Page<String> coefficientListPage(@Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo,
                                     Page<String> page);

    Page<String> coefficientListPageToBeEvaluated(@Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo,
                                                  Page<String> page);

    Page<String> coefficientListPageMy(@Param("selVo") PerfEvaluationPageSelVo perfEvaluationPageSelVo,
                                       Page<String> page);

    boolean isPanoramaPermission(@Param("permissionVo") BizOrderPermissionVo permissionVo);
}
