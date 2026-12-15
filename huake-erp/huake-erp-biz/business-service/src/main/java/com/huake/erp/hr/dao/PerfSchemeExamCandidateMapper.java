package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import com.huake.erp.hr.vo.req.scheme.PerfSchemeReqVo;
import com.huake.erp.hr.vo.resp.scheme.PerfSchemeExamCandidatePageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-07
 */
@Mapper
public interface PerfSchemeExamCandidateMapper extends BaseMapper<PerfSchemeExamCandidate> {

    /**
     * 分页查看被考核人
     *
     * @param reqVo 查询参数实体类
     * @return 分页列表数据
     */
    Page<PerfSchemeExamCandidatePageVo> listBySchemeId(Page<PerfSchemeExamCandidatePageVo> page,
                                                       @Param("id") Long id,
                                                       @Param("reqVo") PerfSchemeReqVo reqVo);

    /**
     * 根据方案id查询被考核人
     *
     * @param schemeIds 方案id集合
     * @return 被考核人列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfSchemeExamCandidate> selectBySchemeIdsIgnoreUser(@Param("schemeIds") List<Long> schemeIds);
}
