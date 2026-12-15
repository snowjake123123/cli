package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统自定义参数(SysParamSetting)表数据库访问层
 *
 * @author sunxk
 * @since 2023-04-01
 */
@Mapper
public interface UserSysParamSettingMapper extends BaseMapper<SysParamSetting> {

    /**
     * 根据key查询对应的自定义设置项
     *
     * @param paramKeyList key
     * @param orgId    组织id
     * @return #{@link SysParamSetting}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysParamSetting> getByParamKeyList(@Param("paramKeyList") List<String> paramKeyList, @Param("orgId") Long orgId,
                                                   @Param("tenantId") Long tenantId);

    /**
     * 按英文简称查询币别资料行（组织本位币 id + 中文名展示用，GGXM-2285）。
     *
     * @param enName 币别英文简称
     * @return 仅填充 baseDataId 与 cnName 的币别资料行，币别资料缺失时返回 null
     */
    @InterceptorIgnore(tenantLine = "true")
    MBaseData selectCurrencyData(@Param("enName") String enName);
}

