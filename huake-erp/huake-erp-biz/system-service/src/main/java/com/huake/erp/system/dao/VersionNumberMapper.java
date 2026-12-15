package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.system.manage.VersionNumber;
import com.huake.erp.system.manage.VersionNumberPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * (VersionNumber)表数据库访问层
 *
 * @author makejava
 * @since 2024-09-24
 */
@Mapper
public interface VersionNumberMapper extends BaseMapper<VersionNumber> {

    /**
     * 查询指定行数据
     *
     * @param versionNumber 查询条件
     * @return 对象列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<VersionNumber> getVersionNumberList(@Param("versionNumber") VersionNumberPageVo versionNumber);

}

