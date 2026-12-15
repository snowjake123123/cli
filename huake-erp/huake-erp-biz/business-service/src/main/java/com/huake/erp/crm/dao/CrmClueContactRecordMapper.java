package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.entity.BoClueContactRecords;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 线索页和客户页共用的线索联系记录持久化。
 *
 * @author 杨海生
 * @since 2026-11-17
 */
@Mapper
public interface CrmClueContactRecordMapper extends BaseMapper<BoClueContactRecords> {

    /**
     * 查询原记录的当前线索归属，用于删除权限及客户入口校验。
     *
     * @param clueIds 线索主键
     * @param orgId 当前组织
     * @return 未删除的线索及关联客户、所属人
     */
    List<BoClueBase> selectClues(@Param("clueIds") List<Long> clueIds, @Param("orgId") Long orgId);
}
