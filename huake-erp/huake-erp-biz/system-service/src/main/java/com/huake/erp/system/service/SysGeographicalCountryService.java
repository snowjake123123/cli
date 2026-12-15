package com.huake.erp.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.system.dao.SysGeographicalCountryMapper;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 国家表(SysGeographicalCountry)表服务实现类
 *
 * @author kimi
 * @since 2023-02-20 18:12:40
 */
@Service
public class SysGeographicalCountryService extends ServiceImpl<SysGeographicalCountryMapper, SysGeographicalCountry> {

    /**
     * 根据国家三字码查询国家信息
     *
     * @param code 国家三字码
     * @return 国家信息
     */
    public SysGeographicalCountry getByCode(String code) {
        return baseMapper.selectOne(new LambdaQueryWrapper<SysGeographicalCountry>()
                .eq(SysGeographicalCountry::getCode, code));
    }

    /**
     * 根据国家三字码查询国家信息
     *
     * @param id 国家id
     * @return 国家信息
     */
    public String getNameEnById(Long id) {
        SysGeographicalCountry sysGeographicalCountry = baseMapper.selectOne(new LambdaQueryWrapper<SysGeographicalCountry>()
                .eq(SysGeographicalCountry::getId, id)
                .select(SysGeographicalCountry::getName));
        return Optional.ofNullable(sysGeographicalCountry).map(SysGeographicalCountry::getName).orElse(null);
    }

    /**
     * 查询中国的国家信息
     *
     * @return 国家信息
     */
    public SysGeographicalCountry getChina() {
        return getByCode("CHN");
    }
}
