package com.huake.erp.edm.clue.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BoClueRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: rex
 * @Description: 线索规则设置表 Dao
 * @Date: 2025-03-05
 */
@Mapper
public interface BoClueRuleMapper extends BaseMapper<BoClueRule> {

    @InterceptorIgnore(tenantLine = "true")
    List<BoClueRule> getAllOrgClueRulesByType(@Param("ruleType") Integer ruleType);
}
