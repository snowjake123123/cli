package com.huake.erp.system.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.buildin.MCodeRuleBill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author jiangzc
 * @since 2023-08-15
 */
@Mapper
public interface MCodeRuleMapper extends JhBaseMapper<MCodeRuleBill> {

    MCodeRuleBill getByModuleIdAndSysBillId(@Param("moduleId") Long moduleId, @Param("sysBillId") Long sysBillId);
}
