package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.product.entity.PdPackage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品包装信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Mapper
public interface PdPackageMapper extends BaseMapper<PdPackage> {

    @InterceptorIgnore(tenantLine = "true")
    List<PdPackage> getByPdId(@Param("pdId") Long pdId);
}
