package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.user.dao.SysUserBankAccountMapper;
import com.huake.erp.user.entity.SysUserBankAccount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户银行账户
 *
 * @author xiaokang
 * @since 2024-10-26
 */
@Slf4j
@Service
public class SysUserBankAccountService extends ServiceImpl<SysUserBankAccountMapper, SysUserBankAccount> {


    /**
     * 查询用户银行账户信息 查询最近使用的3条
     *
     * @param userId 用户ID
     * @return #{@link SysUserBankAccount}
     */
    public List<SysUserBankAccount> getByUserIdLimit3(Long userId) {
        return baseMapper.getByUserIdLimit3(userId);
    }


    /**
     * 保存用户银行账户信息
     *
     * @param userBankAccount 账号信息
     * @return #{@link SysUserBankAccount}
     */
    @Transactional(rollbackFor = Exception.class)
    public SysUserBankAccount saveUserBankAccount(SysUserBankAccount userBankAccount) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        LambdaQueryWrapper<SysUserBankAccount> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUserBankAccount::getUserId, userBankAccount.getUserId());
        queryWrapper.eq(SysUserBankAccount::getBankName, userBankAccount.getBankName());
        queryWrapper.eq(SysUserBankAccount::getBankAccountName, userBankAccount.getBankAccountName());
        queryWrapper.eq(SysUserBankAccount::getBankOfDeposit, userBankAccount.getBankOfDeposit());
        queryWrapper.eq(SysUserBankAccount::getBankAccountNo, userBankAccount.getBankAccountNo());
        if (userBankAccount.getAccountId() != null) {
            queryWrapper.eq(SysUserBankAccount::getAccountId, userBankAccount.getAccountId());
        }
        List<SysUserBankAccount> bankAccounts = baseMapper.selectList(queryWrapper);
        if (CollUtil.isEmpty(bankAccounts)) {
            userBankAccount.setOrgId(orgId);
            baseMapper.insert(userBankAccount);
            return userBankAccount;
        }
        return bankAccounts.get(0);
    }


}

