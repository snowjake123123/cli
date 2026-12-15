package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.scheme.PerfSchemeContent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-07
 */
@Mapper
public interface PerfSchemeContentMapper extends BaseMapper<PerfSchemeContent> {

    /**
     * 根据方案id查询方案内容
     *
     * @param schemeIds 方案id
     * @return 方案内容
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfSchemeContent> selectBySchemeIdsIgnoreUser(@Param("schemeIds") List<Long> schemeIds);
}
