package com.huake.erp.user.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.user.dao.SysUserThirdLoginMapper;
import com.huake.erp.user.entity.SysUserThirdLogin;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 用户第三方登录关联表 Service 实现类
 *
 * @author snow
 */
@Service
public class SysUserThirdLoginServiceImpl extends ServiceImpl<SysUserThirdLoginMapper, SysUserThirdLogin>
        implements SysUserThirdLoginService {

    @Override
    public boolean saveThirdLogin(SysUserThirdLogin sysUserThirdLogin) {
        sysUserThirdLogin.setCreateTime(new Date());
        sysUserThirdLogin.setUpdateTime(new Date());
        return save(sysUserThirdLogin);
    }

    @Override
    public boolean updateThirdLogin(SysUserThirdLogin sysUserThirdLogin) {
        sysUserThirdLogin.setUpdateTime(new Date());
        return updateById(sysUserThirdLogin);
    }

    @Override
    public boolean removeThirdLoginById(Long id) {
        return removeById(id);
    }

    @Override
    public boolean removeThirdLoginByIds(List<Long> ids) {
        return removeByIds(ids);
    }

    @Override
    public SysUserThirdLogin getThirdLoginById(Long id) {
        return getById(id);
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchUpdateThirdLogin(List<SysUserThirdLogin> list) {
        list.forEach(item -> {
            item.setUpdateTime(new Date());
        });
        // 调用mapper中的批量更新方法（而非MyBatis-Plus的默认方法）
        return baseMapper.batchUpdate(list) > 0;
    }

    @Override
    public SysUserThirdLogin getByTypeAndIdentifier(Integer loginType, String identifier) {
        return baseMapper.selectByTypeAndIdentifier(loginType, identifier);
    }

    @Override
    public SysUserThirdLogin getByAccountId(Long accountId, Long tenantId) {
        return baseMapper.selectByAccountId(accountId, tenantId);
    }
}
