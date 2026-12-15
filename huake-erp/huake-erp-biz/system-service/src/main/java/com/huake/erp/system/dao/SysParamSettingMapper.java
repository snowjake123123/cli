package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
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
public interface SysParamSettingMapper extends BaseMapper<SysParamSetting> {


    /**
     * 查询分页数据
     *
     * @param moduleId 查询条件
     * @return 对象列表
     */
    List<SysParamSetting> getListByModuleId(@Param("moduleId") Long moduleId, @Param("orgId") Long orgId);


    /**
     * 批量读取组织待跟进参数及未覆盖的系统默认值。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysParamSetting> selectCrmFollowupSettings(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId,
                                                    @Param("paramKeys") List<String> paramKeys,
                                                    @Param("lock") boolean lock);

    /**
     * 查询组织对应的自定义设置项
     *
     * @param paramKey key
     * @param orgId    组织id
     * @return #{@link SysParamSetting}
     */
    @InterceptorIgnore(tenantLine = "true")
    SysParamSetting getByParamKeyAndOrgId(@Param("paramKey") String paramKey, @Param("orgId") Long orgId);

    /**
     * 按租户、组织读取参数，供显式携带租户上下文的服务调用。
     */
    @InterceptorIgnore(tenantLine = "true")
    SysParamSetting getByParamKeyOrgAndTenant(@Param("paramKey") String paramKey,
                                              @Param("orgId") Long orgId,
                                              @Param("tenantId") Long tenantId);

    /**
     * 锁定组织自定义的客户期限参数行。
     *
     * @param orgId 组织
     * @param tenantId 租户
     * @param paramKey 参数键
     * @return 当前自定义参数
     */
    @InterceptorIgnore(tenantLine = "true")
    SysParamSetting lockCrmFollowupSetting(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId,
                                          @Param("paramKey") String paramKey);

    List<CurrUserMenuRespVo> getHaveParamsModuleList(@Param("pvId") Long pvId);

    /**
     * 统计组织进行中的本位币切换批次数（执行中/恢复中，即冻结窗口）。
     *
     * @param orgId 组织id
     * @return 进行中批次数，大于 0 即处于冻结窗口
     */
    @InterceptorIgnore(tenantLine = "true")
    int countSwitchingBaseCurrencyBatch(@Param("orgId") Long orgId);

    /**
     * 直查 org 级纯 KV 参数值（不经 sys_param_item 关联，供未注册参数项的纯 KV 参数使用）。
     *
     * @param paramKey 参数key
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 参数值，无参数行时返回 null
     */
    @InterceptorIgnore(tenantLine = "true")
    String getPureParamValue(@Param("paramKey") String paramKey,
                             @Param("orgId") Long orgId,
                             @Param("tenantId") Long tenantId);

    /**
     * 读取组织本位币的真实参数行，不补默认值；最多返回两行以识别重复配置。
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 参数主键与值，无记录时返回空集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysParamSetting> selectOrgBaseCurrencySettings(@Param("orgId") Long orgId,
                                                       @Param("tenantId") Long tenantId);

    /**
     * 组织本位币业务数据范围扫描：含逻辑删除历史，不限制业务状态和金额。
     *
     * @param orgId   组织id
     * @param tenantId 租户 ID
     * @param tables  范围主业务表名清单（服务端常量，非外部输入）
     * @return 命中即 1，无任何业务数据时 0
     */
    @InterceptorIgnore(tenantLine = "true")
    int countAnyBaseCurrencyLockScopeData(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId,
                                        @Param("tables") List<String> tables);

    /**
     * 本位币切换落位：重算全部完成后写入新本位币值（GGXM-2285，切换服务单事务调用）。
     *
     * @param orgId      组织id
     * @param tenantId   租户id
     * @param paramValue 新本位币英文简称
     * @return 实际更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateOrgBaseCurrencyValue(@Param("orgId") Long orgId,
                                   @Param("tenantId") Long tenantId,
                                   @Param("paramValue") String paramValue);
}
