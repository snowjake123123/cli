package com.huake.erp.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.huake.erp.user.entity.SysUserThirdLogin;

import java.util.List;

/**
 * 用户第三方登录关联表 Service 接口
 *
 * @author snow
 */
public interface SysUserThirdLoginService extends IService<SysUserThirdLogin> {

    /**
     * 新增记录
     */
    boolean saveThirdLogin(SysUserThirdLogin sysUserThirdLogin);

    /**
     * 更新记录
     */
    boolean updateThirdLogin(SysUserThirdLogin sysUserThirdLogin);

    /**
     * 根据ID删除
     */
    boolean removeThirdLoginById(Long id);

    /**
     * 批量删除
     */
    boolean removeThirdLoginByIds(List<Long> ids);

    /**
     * 根据ID查询
     */
    SysUserThirdLogin getThirdLoginById(Long id);

    /**
     * 批量更新
     */
    boolean batchUpdateThirdLogin(List<SysUserThirdLogin> list);

    /**
     * 根据第三方类型和标识查询（通用方法）
     *
     * @param loginType  第三方登录类型（1-微信，2-QQ，3-钉钉等）
     * @param identifier 第三方账号标识（如openid、unionid）
     * @return 第三方登录关联记录
     */
    SysUserThirdLogin getByTypeAndIdentifier(Integer loginType, String identifier);

    SysUserThirdLogin getByAccountId(Long accountId, Long tenantId);
}
