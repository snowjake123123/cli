package com.huake.erp.user.dao.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.req.app.SwitchAccountUserReqVo;
import com.huake.erp.user.vo.resp.app.SwitchAccountUserVo;
import com.huake.erp.user.vo.resp.app.SysUserAppListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * APP端用户Mapper
 *
 * @author heyangyang
 * @since 2025-01-07
 */
@Mapper
public interface SysUserAppMapper extends JhBaseMapper<SysUser> {


    /**
     * 获取用户列表
     *
     * @param sysUser 请求参数
     * @return 用户列表
     */
    List<SysUserAppListVo> getUserList(@Param("sysUser") SysUserReqVo sysUser);

    /**
     * 分页查询可切换用户列表（含部门、岗位、头像）
     * <p>
     * 参考 selectUserPageForOriginalUser，keyword搜索范围限定为姓名、英文名、部门、岗位
     * </p>
     *
     * @param page    分页参数
     * @param reqVo   查询参数（含keyword、deptIds、postIds、分页）
     * @param userIds 授权范围内的用户ID集合
     * @return 可切换用户分页列表
     */
    Page<SwitchAccountUserVo> selectSwitchUserPage(Page<SwitchAccountUserVo> page,
                                                    @Param("reqVo") SwitchAccountUserReqVo reqVo,
                                                    @Param("userIds") List<Long> userIds);

    /**
     * 根据用户ID集合查询可切换用户列表（含部门、岗位、头像）
     *
     * @param userIds 用户ID集合
     * @param orgId   组织ID
     * @return 可切换用户列表
     * @deprecated 使用 {@link #selectSwitchUserPage} 替代，支持分页和搜索
     */
    @Deprecated
    List<SwitchAccountUserVo> getSwitchUserList(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);
}
