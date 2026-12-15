package com.huake.erp.user.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.entity.SysUserBankAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户银行账户信息
 *
 * @author xiaokang
 * @since 2024-10-26
 */
@Mapper
public interface SysUserBankAccountMapper extends JhBaseMapper<SysUserBankAccount> {


    List<SysUserBankAccount> getByUserIdLimit3(@Param("userId") Long userId);
}




