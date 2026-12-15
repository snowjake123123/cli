package com.huake.erp.system.dao;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 国家表(SysGeographicalCountry)表数据库访问层
 *
 * @author kimi
 * @since 2023-02-20 18:07:43
 */
@Mapper
public interface SysGeographicalCountryMapper extends BaseMapper<SysGeographicalCountry> {

    /**
     * 根据导入的省州名称查询
     *
     * @param importProvinceNameList 导入的省州名称集合
     * @return 省州信息
     */
    List<DownListVo> listProvince(@Param("provinceNameList") Set<String> importProvinceNameList);
}

