package com.huake.erp.system.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysBankAccountReqVo;
import com.huake.erp.model.system.vo.req.SysBankAccountVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysBankAccountPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysBankAccountMapper;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.ICommonPrintService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 银行账户信息表(SysBankAccount)表服务实现类
 *
 * @author kimi
 * @since 2022-11-24
 */
@Service
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.NONE, dataCode = "commonBankAccount")
@FileObjTypeData(objType = {FileObjTypeEnum.BANK_QR_CODE})
public class SysBankAccountService extends ServiceImpl<SysBankAccountMapper, SysBankAccount> implements ICommonPrintService, IFileObjService {
    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysFileRelatedService fileRelatedService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Transactional(rollbackFor = Exception.class)
    public void physicsDeleteByModuleIds(List<Long> moduleIds) {
        log.info("physics delete bank data by moduleIds，moduleIds:{}", moduleIds);
        List<SysBankAccount> bankAccounts = list(new LambdaQueryWrapper<SysBankAccount>()
                .in(SysBankAccount::getModuleId, moduleIds));
        baseMapper.physicsDeleteByModuleIds(moduleIds);
        if (CollUtil.isNotEmpty(bankAccounts)) {
            List<Long> ids = bankAccounts.stream().map(SysBankAccount::getAccountId).toList();
            fileRelatedService.deleteFileRelatedByObjIds(ids);
        }
    }

    /**
     * 查询列表
     *
     * @param bankAccountReqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<SysBankAccountPageVo>> getBpBankAccountList(SysBankAccountReqVo bankAccountReqVo) {
        log.info("get bank account list，reqVo:{}", bankAccountReqVo);
        List<SysBankAccountPageVo> bankAccountPageVos = queryList(bankAccountReqVo).getData();
        if (CollUtil.isEmpty(bankAccountPageVos)) {
            return BaseResult.ofSuccess();
        }
        FileObjTypeEnum objTypeEnum = null;
        if (CharSequenceUtil.equals(bankAccountReqVo.getModuleName(), ModuleConstants.SUPPLIER)) {
            objTypeEnum = FileObjTypeEnum.SUPPLIER_CERTIFICATION;
        } else if (CharSequenceUtil.equals(bankAccountReqVo.getModuleName(), ModuleConstants.CARRIER)) {
            objTypeEnum = FileObjTypeEnum.CARRIER_CERTIFICATION;
        } else if (CharSequenceUtil.equals(bankAccountReqVo.getModuleName(), ModuleConstants.DEALING_COMPANY)) {
            objTypeEnum = FileObjTypeEnum.DEALINGS_CERTIFICATION;
        }
        if (objTypeEnum == null) {
            return BaseResult.ofSuccess();
        }
        // 填充营业执照和账户确认书
        List<BizFileResp> bankAccountConfirm = fileRelatedSearchService.getFilesByObjIdAndAuxName(bankAccountReqVo.getModuleId(),
                objTypeEnum.getObjType(),
                FileObjTypeEnum.BANK_ACCOUNT_CONFIRM.getObjLabel());
        List<BizFileResp> bankAccountBusinessLicense = fileRelatedSearchService.getFilesByObjIdAndAuxName(bankAccountReqVo.getModuleId(), objTypeEnum.getObjType(),
                FileObjTypeEnum.BANK_ACCOUNT_BUSINESS_LICENSE.getObjLabel());

        bankAccountPageVos.forEach(bankAccount -> {
            if (CollUtil.isNotEmpty(bankAccountConfirm)) {
                bankAccount.setAccountConfirmPath((bankAccountConfirm.get(0).getFilePath()));
            }
            if (CollUtil.isNotEmpty(bankAccountBusinessLicense)) {
                bankAccount.setBusinessLicensePath(bankAccountBusinessLicense.get(0).getFilePath());
            }
        });

        return BaseResult.ofSuccess(bankAccountPageVos);

    }

    /**
     * 分页查询
     *
     * @param bankAccountReqVo 筛选条件
     * @return 查询结果
     */

    public BaseResult<Page<SysBankAccountPageVo>> queryPage(
            SysBankAccountReqVo bankAccountReqVo) {
        log.info("query bankAccount page，reqVo:{}", bankAccountReqVo);
        List<SysBankAccountPageVo> bankAccountPageVos = queryList(bankAccountReqVo).getData();
        return BaseResult.ofSuccess(PageUtil.getPage(bankAccountPageVos, bankAccountReqVo.getPageNum(), bankAccountReqVo.getPageSize()));
    }

    /**
     * 查询列表
     *
     * @param bankAccountReqVo 筛选条件
     * @return 查询结果
     */

    public BaseResult<List<SysBankAccountPageVo>> queryList(
            SysBankAccountReqVo bankAccountReqVo) {
        log.info("query bankAccount list，reqVo:{}", bankAccountReqVo);
        if (Objects.equals(bankAccountReqVo.getModuleName(), ModuleConstants.SYSTEM)) {
            bankAccountReqVo.setModuleId(SecurityUtil.getUser().getOrgId());
        }
        List<SysBankAccountPageVo> bankAccountPageVos = baseMapper.getBankAccountList(bankAccountReqVo);
        Map<Long, SysFileRelated> relatedIdMap = fileRelatedSearchService.getFileRelatedIdMap(bankAccountPageVos.stream().map(SysBankAccountPageVo::getRelatedId).toList());
        bankAccountPageVos.forEach(bankAccount -> {
            SysFileRelated sysFileRelated = relatedIdMap.get(bankAccount.getRelatedId());
            if (Objects.nonNull(sysFileRelated)) {
                bankAccount.setFile(sysFileRelated.getFilePath());
            }
        });
        return BaseResult.ofSuccess(bankAccountPageVos);
    }

    /**
     * 将原有默认改为非默认
     */
    public void updateOtherNotDefault(Long moduleId) {
        LambdaUpdateWrapper<SysBankAccount> luw = new LambdaUpdateWrapper<>();
        luw.eq(SysBankAccount::getIsDefault, DefaultStatusEnum.THE_DEFAULT.getKey())
                .eq(SysBankAccount::getModuleId, moduleId)
                .eq(SysBankAccount::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        luw.set(SysBankAccount::getIsDefault, DefaultStatusEnum.NOT_DEFAULT.getKey());
        baseMapper.update(luw);
    }


    /**
     * 批量新增数据
     *
     * @param insertDatas 联系人集合
     * @param moduleId    moduleId
     */
    public void saveAll(Long moduleId, List<SysBankAccountVo> insertDatas) {
        log.info("save all bank account，insertDatas:{}", insertDatas);
        if (CollUtil.isEmpty(insertDatas)) {
            return;
        }
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        List<BizFileReq> fileReqs = CollUtil.newArrayList();
        List<SysBankAccount> accounts = CollUtil.newArrayList();
        for (SysBankAccountVo insertData : insertDatas) {
            SysBankAccount account = new SysBankAccount();
            BeanUtil.copyProperties(insertData, account);
            account.setModuleId(moduleId);
            long accountId = IdWorker.getId();
            account.setAccountId(accountId);
            account.setTenantId(loginUser.getTenantId());
            account.setOrgId(loginUser.getOrgId());
            account.setCreateBy(loginUser.getUserId());
            account.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            account.setCreateTime(new Date());
            if (Objects.nonNull(insertData.getFileReq())) {
                BizFileReq fileReq = insertData.getFileReq()
                        .withObjType(FileObjTypeEnum.BANK_QR_CODE.getObjType())
                        .withObjId(accountId);
                fileReqs.add(fileReq);
            }
            accounts.add(account);
        }
        sysFileService.updateFileRelated(fileReqs);
        Map<Long, List<BizFileResp>> files = fileRelatedSearchService.getFullFileMapByObjId(accounts.stream()
                .map(SysBankAccount::getAccountId).toList(), FileObjTypeEnum.BANK_QR_CODE.getObjType());
        if (MapUtil.isNotEmpty(files)) {
            accounts.forEach(account -> {
                List<BizFileResp> bizFileResps = files.get(account.getAccountId());
                if (CollUtil.isNotEmpty(bizFileResps)) {
                    account.setRelatedId(bizFileResps.get(0).getRelatedId());
                }
            });
        }
        baseMapper.insertBatch(accounts);
    }

    /**
     * 批量修改
     *
     * @param datas    联系人集合
     * @param moduleId moduleId
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateBatch(Long moduleId, @Valid List<SysBankAccountVo> datas) {
        log.info("update bank account batch，datas:{}", datas);
        List<Long> upIds = new ArrayList<>();
        List<SysBankAccountPageVo> oldDatas = baseMapper.getBankAccountList(new SysBankAccountReqVo(moduleId));
        List<Long> oldIds = oldDatas.stream().map(SysBankAccountPageVo::getAccountId).toList();
        if (CollUtil.isNotEmpty(datas)) {
            List<SysBankAccountVo> insertDatas = datas.stream().filter(d -> Objects.isNull(d.getAccountId())
                                                                            || Objects.equals(d.getAccountId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                this.saveAll(moduleId, insertDatas);
            }
            List<SysBankAccountVo> updateDatas = datas.stream().filter(d -> Objects.nonNull(d.getAccountId())
                                                                            && !Objects.equals(d.getAccountId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(updateDatas)) {
                updateDatas.forEach(u -> {
                    update(u);
                    upIds.add(u.getAccountId());
                });
            }
        }
        deleteDatas(CollUtil.isNotEmpty(oldIds), oldIds, upIds);
    }

    private void deleteDatas(boolean oldExist, List<Long> oldIds, List<Long> updIds) {
        // 存在需要操作的数据
        if (oldExist) {
            // 删除数据
            List<Long> removeIds =
                    // 在被保留模块的联系人信息集合中筛选掉未删除的联系人信息id，剩余的是已删除的
                    oldIds.stream().filter(o -> !updIds.contains(o)).toList();
            if (CollUtil.isNotEmpty(removeIds)) {
                deleteBankAccount(removeIds);
            }
        }
    }

    /**
     * 新增数据
     *
     * @param bankAccountVo 实例对象
     * @return 实例对象
     */
    public BaseResult<Integer> insert(SysBankAccountVo bankAccountVo) {
        log.info("insert bank account，bankAccountVo:{}", bankAccountVo);
        if (Objects.equals(DefaultStatusEnum.THE_DEFAULT.getKey(), bankAccountVo.getIsDefault())) {
            updateOtherNotDefault(bankAccountVo.getModuleId());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.equals(bankAccountVo.getModuleName(), ModuleConstants.SYSTEM)) {
            bankAccountVo.setModuleId(user.getOrgId());
        }
        if (Boolean.TRUE.equals(checkBankUnionPayNo(bankAccountVo))) {
            return BaseResult.ofFail(AdminErrorCode.BANK_UNION_PAY_NO_EXIST);
        }
        SysBankAccount bankAccount = new SysBankAccount();
        BeanUtil.copyProperties(bankAccountVo, bankAccount);
        bankAccount.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
        bankAccount.setAccountId(IdWorker.getId());
        bankAccount.setOrgId(user.getOrgId());
        // 附件处理
        sysFileService.updateFileRelated(bankAccountVo.getFileReq(), bankAccount.getAccountId());
        List<BizFileResp> file = fileRelatedSearchService.getFullFileByObjId(bankAccount.getAccountId());
        if (CollUtil.isNotEmpty(file)) {
            bankAccount.setRelatedId(file.get(0).getRelatedId());
        }
        int insert = baseMapper.insert(bankAccount);
        return BaseResult.ofSuccess(insert);
    }

    private Boolean checkBankUnionPayNo(SysBankAccountVo bankAccountVo) {
        if (CharSequenceUtil.isBlank(bankAccountVo.getUnionPayNo())) {
            return false;
        }
        LambdaQueryWrapper<SysBankAccount> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysBankAccount::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysBankAccount::getUnionPayNo, bankAccountVo.getUnionPayNo());
        if (ObjectUtil.isNotNull(bankAccountVo.getModuleId())) {
            wrapper.eq(SysBankAccount::getModuleId, bankAccountVo.getModuleId());
        }
        if (ObjectUtil.isNotNull(bankAccountVo.getAccountId())) {
            wrapper.ne(SysBankAccount::getAccountId, bankAccountVo.getAccountId());
        }
        Long count = baseMapper.selectCount(wrapper);
        return count > 0;
    }

    /**
     * 修改数据
     *
     * @param bankAccountVo 实例对象
     * @return 实例对象
     */
    public BaseResult<Integer> update(SysBankAccountVo bankAccountVo) {
        log.info("update bank account，bankAccountVo:{}", bankAccountVo);
        SysBankAccount oldBankAccount = super.getById(bankAccountVo.getAccountId());
        if (Objects.isNull(oldBankAccount) || Objects.equals(oldBankAccount.getDeleteFlag(),
                NormalDeleteEnum.DELETED.getKey())) {
            return BaseResult.ofFail(AdminErrorCode.BANK_ACCOUNT_NOT_EXIST);
        }
        if (!Objects.equals(ModuleConstants.SYSTEM, bankAccountVo.getModuleName())
            && (Objects.equals(DefaultStatusEnum.THE_DEFAULT.getKey(), bankAccountVo.getIsDefault()))) {
            updateOtherNotDefault(bankAccountVo.getModuleId());
        }
        if (Boolean.TRUE.equals(checkBankUnionPayNo(bankAccountVo))) {
            return BaseResult.ofFail(AdminErrorCode.BANK_UNION_PAY_NO_EXIST);
        }
        BeanUtil.copyProperties(bankAccountVo, oldBankAccount);
        // 附件处理
        sysFileService.updateFileRelated(bankAccountVo.getFileReq(), bankAccountVo.getAccountId());
        List<BizFileResp> file = fileRelatedSearchService.getFullFileByObjId(oldBankAccount.getAccountId());
        if (CollUtil.isNotEmpty(file)) {
            oldBankAccount.setRelatedId(file.get(0).getRelatedId());
        } else {
            oldBankAccount.setRelatedId(null);
        }
        oldBankAccount.setOrgId(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(baseMapper.updateById(oldBankAccount));
    }


    /**
     * 批量删除数据
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    public BaseResult<Integer> deleteBankAccount(List<Long> idList) {
        log.info("delete bank account，idList:{}", idList);
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        fileRelatedService.deleteFileRelatedByObjIds(idList);
        return BaseResult.ofSuccess(baseMapper.deleteBankAccount(idList));
    }

    /**
     * 禁用和启用
     *
     * @param reqVo 启用禁用视图对象
     * @return 是否成功
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        log.info("enable or disable bank account，reqVo:{}", reqVo);
        return QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "account_status");
    }

    /**
     * 查询单条银行账户
     *
     * @param bankAccountId 银行账户id
     * @return 查询结果
     */
    public BaseResult<SysBankAccountPageVo> getBankAccountById(Long bankAccountId) {
        log.info("get bank account by id，bankAccountId:{}", bankAccountId);
        SysBankAccountPageVo bankAccountPageVo = baseMapper.getBankAccountById(bankAccountId);
        if (Objects.isNull(bankAccountPageVo)) {
            return BaseResult.ofFail(AdminErrorCode.BANK_ACCOUNT_NOT_EXIST);
        }
        // 附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(bankAccountId);
        bankAccountPageVo.setFileResp(fileRespList);
        return BaseResult.ofSuccess(bankAccountPageVo);
    }


    /**
     * 根据模块id批量删除数据
     *
     * @param moduleIdList 模块id集合
     * @return 是否成功
     */
    public BaseResult<List<Integer>> deleteByModuleIdList(List<Long> moduleIdList) {
        log.info("delete bank account by module id list，moduleIdList:{}", moduleIdList);
        List<Integer> integerList = new ArrayList<>();
        LambdaUpdateWrapper<SysBankAccount> lambdaUpdateWrapper =
                new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.in(SysBankAccount::getModuleId, moduleIdList);
        lambdaUpdateWrapper.set(SysBankAccount::getDeleteFlag, 1);
        integerList.add(baseMapper.update(lambdaUpdateWrapper));
        return BaseResult.ofSuccess(integerList);
    }

    /**
     * 银行批量增加数据校验
     *
     * @param sysBankAccountList 银行账户信息
     * @return 是否有误
     */
    public BaseResult<Object> checkUpsertBatch(List<SysBankAccountVo> sysBankAccountList) {
        log.info("check bank account upsert batch，sysBankAccountList:{}", sysBankAccountList);
        if (CollUtil.isEmpty(sysBankAccountList)) {
            return null;
        }
        // 判断传递的数据中账号是否唯一
        Map<String, Long> bankAccountMap = sysBankAccountList.stream()
                .collect(Collectors.groupingBy(SysBankAccountVo::getBankAccount, Collectors.counting()));
        if (bankAccountMap.entrySet().stream()
                .anyMatch(entry -> !Objects.equals(entry.getValue(), NumberConstants.LONG_ONE))) {
            return BaseResult.ofFail(AdminErrorCode.BANK_ACCOUNT_EXIST);
        }
        return null;
    }


    @Override
    public Object getPrintData(PrintModel model) {
        if (Objects.nonNull(model.getAccountId())) {
            return getBankAccountById(model.getAccountId()).getData();
        } else {
            return new SysBankAccountPageVo();
        }
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<SysBankAccount> manages = this.list(new LambdaQueryWrapper<SysBankAccount>()
                .in(SysBankAccount::getAccountId, ids));
        for (SysBankAccount info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getAccountCode());
            model.setObjId(info.getAccountId());
            codes.add(model);
        }
        return codes;
    }

    public List<SysBankAccount> getBankAccountsByCustomerIds(List<Long> customerIds) {
        List<SysBankAccount> bankAccountVos = baseMapper.getBankAccountsByCustomerIds(customerIds);
        if (CollUtil.isEmpty(bankAccountVos)) {
            return Lists.newArrayList();
        }
        return bankAccountVos;
    }

    public void updateBankAccount(List<Long> addBankAccountIds, List<SysBankAccount> allBankAccounts,
                                  List<Long> removeBankAccountIds, Long retainCustomerId) {
        removeBankAccountIds.removeIf(addBankAccountIds::contains);
        if (CollUtil.isNotEmpty(removeBankAccountIds)) {
            baseMapper.deleteBankAccount(removeBankAccountIds);
        }

        if (CollUtil.isNotEmpty(addBankAccountIds)) {
            LambdaUpdateWrapper<SysBankAccount> lambdaUpdateWrapper = new LambdaUpdateWrapper<SysBankAccount>()
                    .set(SysBankAccount::getModuleId, retainCustomerId)
                    .set(SysBankAccount::getIsDefault, DefaultStatusEnum.NOT_DEFAULT.getKey())
                    .in(SysBankAccount::getAccountId, addBankAccountIds);
            update(lambdaUpdateWrapper);
        }
    }

    /**
     * 付款申请单查询银行账户列表
     *
     * @param page     分页参数
     * @param moduleId 模块id
     * @return 银行账户列表
     */
    public Page<SysBankAccount> paymentBillCheckListOfBank(Page<SysBankAccount> page,
                                                           Long moduleId, Long orgId, String keyword) {
        return baseMapper.paymentBillCheckListOfBankByModuleId(page, moduleId, orgId, keyword);
    }

    /**
     * 付款申请单查询银行账户列表
     *
     * @param page        分页参数
     * @param moduleNames 模块名称
     * @return 银行账户列表
     */
    public Page<SysBankAccount> paymentBillCheckListOfBank(Page<SysBankAccount> page,
                                                           List<String> moduleNames, Long orgId, String keyword) {
        return baseMapper.paymentBillCheckListOfBankByModuleNames(page, moduleNames, orgId, keyword);
    }

    public BaseResult<Boolean> checkBankAccount(String bankAccount, String type) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验系统中是否存在相同银行卡号
        List<SysBankAccount> sysBankAccounts = list(new LambdaQueryWrapper<SysBankAccount>()
                .eq(SysBankAccount::getBankAccount, bankAccount)
                .eq(SysBankAccount::getOrgId, user.getOrgId()));
        if (CollUtil.isNotEmpty(sysBankAccounts)) {
            if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(Integer.valueOf(type))) {
                return BaseResult.ofSuccess(200, "供货商银行收款账户信息{" + bankAccount + "}已存在，是否需用更新？", Boolean.FALSE);
            }
            if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(Integer.valueOf(type))) {
                return BaseResult.ofSuccess(200, "承运商银行收款账户信息{" + bankAccount + "}已存在，是否需用更新？", Boolean.FALSE);
            }
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }
}
