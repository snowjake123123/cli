package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBank;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-04-01
 */
@Mapper
public interface HrEmployeeFileBankMapper extends BaseMapper<HrEmployeeFileBank> {
    @InterceptorIgnore(tenantLine = "true")
    int updateBankForImport(@Param("entitys") List<HrEmployeeFileBank> entitys);
}
