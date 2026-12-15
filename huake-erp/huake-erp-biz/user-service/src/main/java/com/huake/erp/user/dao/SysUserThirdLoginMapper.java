package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.entity.SysUserThirdLogin;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户第三方登录关联表 Mapper 接口
 *
 * @author snow
 */
@Mapper
public interface SysUserThirdLoginMapper extends BaseMapper<SysUserThirdLogin> {

    /**
     * 分页查询
     */
    @InterceptorIgnore(tenantLine = "true")
    IPage<SysUserThirdLogin> selectByPage(Page<SysUserThirdLogin> page, @Param(Constants.WRAPPER) Wrapper<SysUserThirdLogin> queryWrapper);

    /**
     * 根据第三方类型和标识查询（通用化查询，替代原微信UnionID查询）
     *
     * @param loginType  第三方登录类型（1-微信，2-QQ，3-钉钉等）
     * @param identifier 第三方账号标识（如openid、unionid）
     * @return 第三方登录关联信息
     */
    @InterceptorIgnore(tenantLine = "true")
    SysUserThirdLogin selectByTypeAndIdentifier(
            @Param("loginType") Integer loginType,
            @Param("identifier") String identifier);


    @InterceptorIgnore(tenantLine = "true")
    SysUserThirdLogin selectByAccountId(@Param("accountId") Long accountId, @Param("tenantId") Long tenantId);

    /**
     * 批量更新第三方登录信息
     *
     * @param list 待更新的第三方登录列表
     * @return 更新成功的条数
     */
    int batchUpdate(@Param("list") java.util.List<SysUserThirdLogin> list);


    void deleteDataById(@Param("id") Long accountId);

}
