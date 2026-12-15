package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoCollaborativeOffice;
import com.huake.erp.co.vo.req.CoRelationReqVo;
import com.huake.erp.co.vo.req.plan.CoCollaborativeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 协同办公关联表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoCollaborativeOfficeMapper extends BaseMapper<CoCollaborativeOffice> {

    void insertBatch(@Param("collaborativeOffices") List<CoCollaborativeOffice> collaborativeOffices);

    int deleteByObjectIdAndRelationId(@Param("reqVo") CoCollaborativeVo reqVo);

    List<CoCollaborativeOffice> getByObjectIdAndRelationId(@Param("objectId") Long objectId, @Param("relationId") Long relationId);

    void deleteByObjectIdAndType(@Param("objectIds") List<Long> objectIds, @Param("objectType") Integer objectType);

    List<CoCollaborativeOffice> getByObjectIdAndType(@Param("objectIds") List<Long> objectIds, @Param("objectType") Integer objectType);

    List<CoCollaborativeOffice> getByRelationReqVo(@Param("reqVo") CoRelationReqVo reqVo);
    Long getCountByRelationReqVo(@Param("reqVo") CoRelationReqVo reqVo);
}
