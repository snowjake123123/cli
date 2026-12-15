package com.huake.erp.edm.service;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.edm.dao.EdmMailAccountObjMapper;
import com.huake.erp.model.edm.entity.EdmMailAccountObj;
import com.huake.erp.model.edm.vo.EdmMailAccountUpsertVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * edm邮箱账号归属
 *
 * @author makejava
 * @since 2024-07-02
 */
@Service
public class EdmMailAccountObjService extends ServiceImpl<EdmMailAccountObjMapper, EdmMailAccountObj> implements IService<EdmMailAccountObj> {


    @Transactional(rollbackFor = Exception.class)
    public void dealAccountWithUser(EdmMailAccountUpsertVo accountVo, SecurityUserInfo userInfo, Boolean isDelete) {
        if (Boolean.TRUE.equals(isDelete)) {
            deleteUserByAccountId(accountVo.getAccountId());
        }
        Set<Long> objIds = accountVo.getObjIds();
        if (CollUtil.isNotEmpty(objIds)) {
            List<EdmMailAccountObj> users = new ArrayList<>();
            for (Long objId : objIds) {
                EdmMailAccountObj accountUser = new EdmMailAccountObj();
                accountUser.setAccountId(accountVo.getAccountId());
                accountUser.setObjId(objId);
                accountUser.setObjType(accountVo.getAccountType());
                accountUser.setOrgId(userInfo.getOrgId());
                accountUser.setTenantId(userInfo.getTenantId());
                users.add(accountUser);
            }
            super.saveBatch(users);
        }
    }

    private void deleteUserByAccountId(Long accountId) {
        baseMapper.deleteUserByAccountId(accountId);
    }

}

