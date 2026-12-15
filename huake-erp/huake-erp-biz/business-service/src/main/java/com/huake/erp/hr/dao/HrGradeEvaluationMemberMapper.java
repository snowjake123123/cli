package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradeEvaluationMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 职级评估委员会成员 Mapper
 *
 * @author lwk
 * @since 2026-07-02
 */
@Mapper
public interface HrGradeEvaluationMemberMapper extends BaseMapper<HrGradeEvaluationMember> {

    void insertBatch(@Param("batch") List<HrGradeEvaluationMember> batch);

    /**
     * 查询评估委员会成员（关联 sys_user 获取姓名）
     */
    List<HrGradeEvaluationMember> selectMembersWithUserName(@Param("evaluationIds") List<Long> evaluationIds,
                                                            @Param("type") Integer type);
}
