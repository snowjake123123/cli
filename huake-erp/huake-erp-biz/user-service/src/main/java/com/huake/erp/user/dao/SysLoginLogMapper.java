package com.huake.erp.user.dao;

import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.system.vo.req.SysLoginLogReqVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.IpLocation;
import com.huake.erp.user.entity.SysLoginLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 登录日志(SysLoginLog)表数据库访问层
 *
 * @author kimi
 * @since 2023-11-06
 */
@Mapper
public interface SysLoginLogMapper extends BaseMapper<SysLoginLog> {


    /**
     * 获取当前组织登录日志分页列表
     *
     * @param pageVO          查询条件
     * @param sysLoginLogPage 分页对象
     * @return 当前组织登录日志分页列表
     */
    @DataScope(tableAlias = "sll", tableColumn = "user_id")
    Page<SysLoginLog> selectOrgLogList(Page<SysLoginLog> sysLoginLogPage,
                                       @Param("reqVo") SysLoginLogReqVo pageVO);


    /**
     * 获取当前用户组织当前归属地登录日志列表
     *
     * @param orgId  组织id
     * @param userId 用户id
     * @param date   时间周期
     * @return 当前用户组织当前归属地登录日志列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysLoginLog> selectUserEarlyWarningLogList(@Param("orgId") Long orgId,
                                                    @Param("userId") Long userId,
                                                    @Param("province") String province,
                                                    @Param("city") String city,
                                                    @Param("date") Date date);

    @InterceptorIgnore(tenantLine = "true")
    int cleanByOrgId(@Param("orgId") Long orgId, @Param("date") DateTime offsetDay);

    @InterceptorIgnore(tenantLine = "true")
    IpLocation getOneByIp(@Param("ip") String ip);
}

