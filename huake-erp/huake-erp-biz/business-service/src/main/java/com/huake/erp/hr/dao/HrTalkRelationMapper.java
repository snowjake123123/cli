package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrTalkRelation;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 面谈关联对象 Mapper
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Mapper
public interface HrTalkRelationMapper extends BaseMapper<HrTalkRelation> {

    /**
     * 物理删除单条关联关系，释放解绑/重绑所需的业务唯一键（uk_talk_rel 不含 delete_flag）。
     *
     * @param talkId       面谈任务id
     * @param relationType 关联类型: 1 工作任务 2 工作计划 3 会议记录
     * @param relationId   关联对象id
     * @return 影响行数
     */
    @Delete("DELETE FROM hr_talk_relation WHERE talk_id = #{talkId} AND relation_type = #{relationType} AND relation_id = #{relationId}")
    int physicalDeleteRelation(@Param("talkId") Long talkId,
                               @Param("relationType") Integer relationType,
                               @Param("relationId") Long relationId);
}
