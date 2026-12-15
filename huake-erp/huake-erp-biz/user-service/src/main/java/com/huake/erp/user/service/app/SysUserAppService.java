package com.huake.erp.user.service.app;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.app.SysUserAppMapper;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.req.SysUserReqVo;
import com.huake.erp.user.vo.resp.app.SysUserAppListVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * app 端服务类
 *
 * @author heyangyang
 * @since 2025-01-07
 */
@Service
public class SysUserAppService extends ServiceImpl<SysUserAppMapper, SysUser> {

    @Resource
    private SysUserQueryService sysUserQueryService;

    /**
     * 获取用户列表 (客户名称以及工作邮箱 禁用的不显示)
     *
     * @param userReqVo 查询条件
     * @return 用户列表
     */
    public BaseResult<List<SysUserAppListVo>> getUserList(SysUserReqVo userReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(userReqVo.getOrgId())) {
            userReqVo.setOrgId(user.getOrgId());
        }
        List<SysUserAppListVo> result = baseMapper.getUserList(userReqVo);
        if (Objects.nonNull(userReqVo.getNotIncludeCurrentUser()) && userReqVo.getNotIncludeCurrentUser()) {
            Long userId = user.getUserId();
            if (!Objects.equals(user.getOrgId(), userReqVo.getOrgId())) {
                SysUser sysUser = sysUserQueryService.selectOrgUserByOrgId(userReqVo.getOrgId(), userId);
                if (Objects.isNull(sysUser)) {
                    return BaseResult.ofSuccess();
                }
                userId = sysUser.getUserId();
            }
            Long finalUserId = userId;
            result = result.stream()
                    .filter(sysUserAppListVo -> !Objects.equals(sysUserAppListVo.getUserId(), finalUserId))
                    .toList();
        }
        return BaseResult.ofSuccess(result);
    }
}
