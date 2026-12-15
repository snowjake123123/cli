package com.huake.erp.system.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysContractCategoryRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 合同和分类关联表 Mapper 接口
 *
 * @author antigravity
 * @since 2026-05-15
 */
@Mapper
public interface SysContractCategoryRelationMapper extends JhBaseMapper<SysContractCategoryRelation> {

    void deleteByContractIds(@Param("contractIds") List<Long> contractIds);
}
