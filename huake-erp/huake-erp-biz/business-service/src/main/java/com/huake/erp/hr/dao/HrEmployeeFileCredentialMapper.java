package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrEmployeeFileCredential;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-09
 */
@Mapper
public interface HrEmployeeFileCredentialMapper extends BaseMapper<HrEmployeeFileCredential> {
    @InterceptorIgnore(tenantLine = "true")
    int updateCredentialForImport(@Param("entitys") List<HrEmployeeFileCredential> entitys);
}
