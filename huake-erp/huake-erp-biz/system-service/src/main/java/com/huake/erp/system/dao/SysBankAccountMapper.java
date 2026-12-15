package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.vo.req.SysBankAccountReqVo;
import com.huake.erp.model.system.vo.resp.SysBankAccountPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 银行账户信息表(SysBankAccount)表数据库访问层
 *
 * @author kimi
 * @since 2022-11-24
 */
@Mapper
public interface SysBankAccountMapper extends JhBaseMapper<SysBankAccount> {


    /**
     * 分页查询
     *
     * @param sysBankAccount 查询条件
     * @param page           分页对象
     * @return 对象列表
     */
    Page<SysBankAccountPageVo> getBankAccountList(@Param("page") Page<SysBankAccountPageVo> page, @Param("bankAccount") SysBankAccountReqVo sysBankAccount);

    /**
     * 列表查询
     *
     * @param sysBankAccount 筛选条件
     * @return 查询结果
     */
    List<SysBankAccountPageVo> getBankAccountList(@Param("bankAccount") SysBankAccountReqVo sysBankAccount);

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 影响行数
     */
    int deleteBankAccount(@Param("bankAccountIds") List<Long> idList);


    SysBankAccountPageVo getBankAccountById(@Param("bankAccountId") Long bankAccountId);


    /**
     * 批量新增
     *
     * @param accounts 实体
     * @return 是否成功
     */
    int insertBatch(@Param("accounts") List<SysBankAccount> accounts);

    int physicsDeleteByModuleIds(@Param("ids") List<Long> moduleIds);

    List<SysBankAccount> getBankAccountsByCustomerIds(@Param("customerIds") List<Long> customerIds);

    Page<SysBankAccount> paymentBillCheckListOfBankByModuleNames(Page<SysBankAccount> page,
                                                                 @Param("moduleNames") List<String> moduleNames,
                                                                 @Param("orgId") Long orgId,
                                                                 @Param("keyword") String keyword);

    Page<SysBankAccount> paymentBillCheckListOfBankByModuleId(Page<SysBankAccount> page,
                                                              @Param("moduleId") Long moduleId,
                                                              @Param("orgId") Long orgId,
                                                              @Param("keyword") String keyword);
}

