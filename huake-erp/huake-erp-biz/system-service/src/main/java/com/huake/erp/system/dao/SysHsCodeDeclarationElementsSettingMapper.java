package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysHsCodeDeclarationElementsSetting;
import org.apache.ibatis.annotations.Mapper;

/**
 * 海关编码申报要素设置数据访问层。
 */
@Mapper
public interface SysHsCodeDeclarationElementsSettingMapper
        extends BaseMapper<SysHsCodeDeclarationElementsSetting> {
}
