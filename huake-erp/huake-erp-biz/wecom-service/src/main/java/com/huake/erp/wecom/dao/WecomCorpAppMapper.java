package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomCorpApp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Date;

@Mapper
/**
 * 企微组织自建应用配置数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
public interface WecomCorpAppMapper extends JhBaseMapper<WecomCorpApp> {

    @InterceptorIgnore(tenantLine = "true")
    @Select({
            "SELECT corp_app_id, corp_id, corp_name, agent_id, agent_name, trusted_domain,",
            "secret_ciphertext, secret_key_version, callback_key, callback_token_ciphertext,",
            "callback_aes_key_ciphertext, callback_status, app_status, capability_json,",
            "last_check_time, last_error_code, last_error_message, delete_flag, tenant_id,",
            "create_by, create_time, update_by, update_time",
            "FROM wecom_corp_app",
            "WHERE callback_key = #{callbackKey} AND delete_flag = 0 LIMIT 1"
    })
    WecomCorpApp selectByCallbackKey(@Param("callbackKey") String callbackKey);

    @InterceptorIgnore(tenantLine = "true")
    @Select({
            "SELECT corp_app_id, corp_id, corp_name, agent_id, agent_name, trusted_domain,",
            "secret_ciphertext, secret_key_version, callback_key, callback_token_ciphertext,",
            "callback_aes_key_ciphertext, callback_status, app_status, capability_json,",
            "last_check_time, last_error_code, last_error_message, delete_flag, tenant_id,",
            "create_by, create_time, update_by, update_time",
            "FROM wecom_corp_app",
            "WHERE corp_id = #{corpId} AND delete_flag = 0 LIMIT 1"
    })
    WecomCorpApp selectByCorpId(@Param("corpId") String corpId);

    /**
     * 公开回调或异步同步场景按主键和租户查询应用配置。
     *
     * <p>该方法忽略租户插件，但SQL必须显式携带tenant_id，禁止仅按主键查询。</p>
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomCorpApp selectByIdAndTenant(@Param("corpAppId") Long corpAppId,
                                     @Param("tenantId") Long tenantId);

    /**
     * 公开回调验签后更新应用回调状态。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateCallbackStatus(@Param("corpAppId") Long corpAppId,
                             @Param("tenantId") Long tenantId,
                             @Param("callbackStatus") Integer callbackStatus,
                             @Param("updateBy") Long updateBy,
                             @Param("updateTime") Date updateTime);

    /**
     * 异步同步场景根据企微根部门名称更新企业名称。
     *
     * <p>该方法忽略租户插件，但SQL必须显式携带tenant_id，禁止仅按主键更新。</p>
     *
     * @param corpAppId  企微应用配置主键
     * @param tenantId   租户ID
     * @param corpName   企微企业名称
     * @param updateBy   更新人
     * @param updateTime 更新时间
     * @return 更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateCorpName(@Param("corpAppId") Long corpAppId,
                       @Param("tenantId") Long tenantId,
                       @Param("corpName") String corpName,
                       @Param("updateBy") Long updateBy,
                       @Param("updateTime") Date updateTime);

    /**
     * 域名检测成功后更新应用可信域名和回调状态。
     */
    int updateTrustedDomain(@Param("corpAppId") Long corpAppId,
                            @Param("tenantId") Long tenantId,
                            @Param("trustedDomain") String trustedDomain,
                            @Param("callbackStatus") Integer callbackStatus,
                            @Param("updateBy") Long updateBy,
                            @Param("updateTime") Date updateTime);
}
