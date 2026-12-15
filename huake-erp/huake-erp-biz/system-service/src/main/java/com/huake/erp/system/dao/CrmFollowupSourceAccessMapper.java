package com.huake.erp.system.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 指导建议、日程的来源资源查看能力查询。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Mapper
public interface CrmFollowupSourceAccessMapper {

    /**
     * 按指导人、接收人员及角色数据范围批量校验。
     */
    List<Long> readableGuides(@Param("ids") List<Long> ids, @Param("users") Set<Long> users, @Param("orgId") Long orgId);

    /**
     * 按创建人、参与人员及角色数据范围批量校验。
     */
    List<Long> readableSchedules(@Param("ids") List<Long> ids, @Param("users") Set<Long> users, @Param("orgId") Long orgId);
}
