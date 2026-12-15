package com.huake.erp.edm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.EdmOuterCustomerMapper;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmCustomerGroup;
import com.huake.erp.model.edm.entity.EdmMailAccount;
import com.huake.erp.model.edm.entity.EdmOuterCustomer;
import com.huake.erp.model.edm.vo.EdmOuterCustomerPageVo;
import com.huake.erp.model.edm.vo.resp.EdmOuterCustomerImportVo;
import com.huake.erp.model.edm.vo.resp.EdmOuterCustomerUpsertVo;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2024-07-05
 */
@Service
@Slf4j
public class EdmOuterCustomerService extends ServiceImpl<EdmOuterCustomerMapper, EdmOuterCustomer> {

    private static final Integer MAX_LIMIT_SIZE = 5000;

    @Resource
    private EdmCustomerGroupService edmCustomerGroupService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    TransactionDefinition transactionDefinition;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private ImportProgressService importProgressService;

    /**
     * 分页获取外部客户列表
     *
     * @param edmOuterCustomerPageVo 查询参数
     * @return 满足条件的分页数据
     */
    public Page<EdmOuterCustomer> getPage(EdmOuterCustomerPageVo edmOuterCustomerPageVo) {
        Page<EdmMailAccount> page = new Page<>(edmOuterCustomerPageVo.getPageNum(), edmOuterCustomerPageVo.getPageSize());
        edmOuterCustomerPageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return baseMapper.getPage(edmOuterCustomerPageVo, page);
    }

    /**
     * 快捷新增or修改外部客群
     *
     * @param upsertVo 入参
     * @return 无
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> upsert(EdmOuterCustomerUpsertVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        String groupName = upsertVo.getGroupName();
        List<EdmCustomerGroup> edmCustomerGroups = edmCustomerGroupService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<EdmCustomerGroup>()
                        .eq(EdmCustomerGroup::getName, groupName)
                        .eq(EdmCustomerGroup::getType, 1L)
                        .eq(EdmCustomerGroup::getDeleteFlag, 0)
                        .eq(EdmCustomerGroup::getOrgId, user.getOrgId()));
        long emailLengthErrorCount = upsertVo.getEmailList().stream().filter(str -> str.length() > 100).count();
        if (emailLengthErrorCount > 0) {
            return BaseResult.ofFail(EdmErrorCode.EMAIL_LENGTH_ERROR);
        }

        if (ObjectUtil.isNull(upsertVo.getGroupId())) {
            //客群名称重名校验
            if (!edmCustomerGroups.isEmpty()) {
                return BaseResult.ofFail(EdmErrorCode.CUSTOMER_NAME_ALREADY_EXIST);
            }

            EdmCustomerGroup group = new EdmCustomerGroup();
            long groupId = IdWorker.getId();
            group.setId(groupId);
            group.setName(upsertVo.getGroupName());
            group.setType(1);
            group.setDescription(upsertVo.getDescription());
            group.setEmailNum(CollUtil.isEmpty(upsertVo.getEmailList()) ? 0 : upsertVo.getEmailList().stream().distinct().toList().size());
            group.setOrgId(user.getOrgId());

            List<String> emailList = upsertVo.getEmailList();
            if (CollUtil.isNotEmpty(emailList)) {
                List<String> insertEmailList = emailList.stream().distinct().toList();
                if (insertEmailList.size() > MAX_LIMIT_SIZE) {
                    return BaseResult.ofFail(EdmErrorCode.MAX_LIMIT_CUSTOMER);
                }
                List<EdmOuterCustomer> insertEntityList = new ArrayList<>(insertEmailList.size());
                for (String email : insertEmailList) {
                    EdmOuterCustomer outerCustomer = buildOutCustomer(email, groupId, user);
                    insertEntityList.add(outerCustomer);
                }
                baseMapper.batchInsert(insertEntityList);
            }

            edmCustomerGroupService.insert(group);
        } else {
            //客群名称重名校验
            long count = edmCustomerGroups.stream().filter(item -> !ObjectUtil.equals(item.getId(), upsertVo.getGroupId())).count();
            if (count > 0) {
                return BaseResult.ofFail(EdmErrorCode.CUSTOMER_NAME_ALREADY_EXIST);
            }
            EdmCustomerGroup group = edmCustomerGroupService.getById(upsertVo.getGroupId());
            if (ObjectUtil.isEmpty(group)) {
                return BaseResult.ofFail(EdmErrorCode.CHOOSE_GROUP_NOT_EXIST);
            }
            if (!ObjectUtil.equals(group.getName(), upsertVo.getGroupName())
                    || !ObjectUtil.equals(group.getDescription(), upsertVo.getDescription())) {
                group.setName(upsertVo.getGroupName());
                group.setDescription(upsertVo.getDescription());
            }

            //群组下的外部客户新增（仅新增未存在该邮箱的外部客户）
            List<EdmOuterCustomer> edmOuterCustomers = baseMapper.selectList(new LambdaQueryWrapper<EdmOuterCustomer>()
                    .eq(EdmOuterCustomer::getGroupId, upsertVo.getGroupId())
                    .eq(EdmOuterCustomer::getDeleteFlag, 0));
            List<String> existedEmails = edmOuterCustomers.stream().map(EdmOuterCustomer::getEmail).toList();
            List<String> insertEmails = upsertVo.getEmailList().stream().filter(item -> !existedEmails.contains(item)).toList();
            if (existedEmails.size() + insertEmails.size() > MAX_LIMIT_SIZE) {
                return BaseResult.ofFail(EdmErrorCode.MAX_LIMIT_CUSTOMER);
            }
            if (CollUtil.isNotEmpty(insertEmails)) {
                List<String> insertEmailList = insertEmails.stream().distinct().toList();
                List<EdmOuterCustomer> insertEntityList = new ArrayList<>(insertEmailList.size());
                for (String email : insertEmailList) {
                    EdmOuterCustomer outerCustomer = buildOutCustomer(email, upsertVo.getGroupId(), user);
                    insertEntityList.add(outerCustomer);
                }
                baseMapper.batchInsert(insertEntityList);
                group.setEmailNum(insertEmails.size() + group.getEmailNum());
            }
            edmCustomerGroupService.updateById(group);
        }

        return BaseResult.ofSuccess();
    }

    @NotNull
    private static EdmOuterCustomer buildOutCustomer(String email, long groupId, SecurityUserInfo user) {
        EdmOuterCustomer outerCustomer = new EdmOuterCustomer();
        outerCustomer.setId(IdWorker.getId());
        outerCustomer.setEmail(email.trim());
        outerCustomer.setGroupId(groupId);
        outerCustomer.setCreateBy(user.getUserId());
        outerCustomer.setUpdateBy(user.getUserId());
        outerCustomer.setCreateTime(new Date());
        outerCustomer.setUpdateTime(new Date());
        outerCustomer.setOrgId(user.getOrgId());
        outerCustomer.setTenantId(user.getTenantId());
        outerCustomer.setDeleteFlag(0);
        return outerCustomer;
    }

    /**
     * 批量删除
     *
     * @param ids 客群下的客户id集合
     * @return
     */
    public BaseResult<Integer> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        List<EdmOuterCustomer> edmOuterCustomers = baseMapper.selectList(new LambdaQueryWrapper<EdmOuterCustomer>()
                .in(EdmOuterCustomer::getId, ids));
        if (edmOuterCustomers.size() != ids.size()) {
            return BaseResult.ofFail(EdmErrorCode.CONTAIN_DIRTY_DATA);
        }
        List<Long> groupIds = edmOuterCustomers.stream().map(EdmOuterCustomer::getGroupId).distinct().toList();
        if (groupIds.size() > 1) {
            return BaseResult.ofFail(EdmErrorCode.NOT_SAME_GROUP_CUSTOMER);
        }

        //
        update(new LambdaUpdateWrapper<EdmOuterCustomer>()
                .set(EdmOuterCustomer::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(CollUtil.isNotEmpty(ids), EdmOuterCustomer::getId, ids));

        //修改客群下的邮箱数量
        updateGroupEmailCount(groupIds.get(0));

        return BaseResult.ofSuccess();
    }

    private void updateGroupEmailCount(Long groupId) {
        Long emailCount = baseMapper.selectCount(new LambdaQueryWrapper<EdmOuterCustomer>()
                .eq(EdmOuterCustomer::getGroupId, groupId)
                .eq(EdmOuterCustomer::getDeleteFlag, 0));
        edmCustomerGroupService.update(new LambdaUpdateWrapper<EdmCustomerGroup>()
                .set(EdmCustomerGroup::getEmailNum, emailCount)
                .eq(EdmCustomerGroup::getId, groupId));
    }

    public List<EdmOuterCustomer> getEdmOuterCustomersByGroupIds(List<Long> groupIds) {
        LambdaQueryWrapper<EdmOuterCustomer> lqw = new LambdaQueryWrapper<>();
        lqw.in(EdmOuterCustomer::getGroupId, groupIds)
                .eq(EdmOuterCustomer::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        return baseMapper.selectList(lqw);
    }


    /**
     * 批量导入
     *
     * @param file        文件
     * @param type        导入类型 1：新增同时更新客户 2：仅新增客户 3:仅更新客户 （仅客群id存在的情况下起作用）
     * @param groupId     客群id
     * @param groupName   客群名称
     * @param description 客群描述
     * @return
     * @throws IOException
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> batchImport(MultipartFile file, Integer type, Long groupId,
                                          String groupName, String description) throws IOException {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<EdmCustomerGroup> edmCustomerGroups = edmCustomerGroupService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<EdmCustomerGroup>()
                        .eq(EdmCustomerGroup::getName, groupName)
                        .eq(EdmCustomerGroup::getType, 1L)
                        .eq(EdmCustomerGroup::getDeleteFlag, 0)
                        .eq(EdmCustomerGroup::getOrgId, user.getOrgId()));
        if (ObjectUtil.isNull(groupId)) {
            //客群名称重名校验
            if (!edmCustomerGroups.isEmpty()) {
                return BaseResult.ofFail(EdmErrorCode.CUSTOMER_NAME_ALREADY_EXIST);
            }
        } else {
            //客群名称重名校验
            long count = edmCustomerGroups.stream().filter(item -> !ObjectUtil.equals(item.getId(), groupId)).count();
            if (count > 0) {
                return BaseResult.ofFail(EdmErrorCode.CUSTOMER_NAME_ALREADY_EXIST);
            }
        }
        // 开启进度条任务
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();
        List<EdmOuterCustomerImportVo> dataList = readCustomerInfosFromExcel(file);
        if (dataList.isEmpty()) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_EMPTY);
        }
        importProcess.setProcessWithResult(5, Lists.newArrayList());
        importProgressService.setProgress(importProcess);
        // 必填项校验
        for (EdmOuterCustomerImportVo customerImportVo : dataList) {
            if (CharSequenceUtil.isBlank(customerImportVo.getEmail())) {
                return BaseResult.ofFail(EdmErrorCode.EMAIL_NOT_BE_NULL);
            }
            if (customerImportVo.getEmail().length() > 100) {
                return BaseResult.ofFail(EdmErrorCode.EMAIL_LENGTH_ERROR);
            }
            if (ObjectUtil.isNotNull(customerImportVo.getName()) && customerImportVo.getName().length() > 100) {
                return BaseResult.ofFail(EdmErrorCode.CUSTOMER_NAME_LENGTH_ERROR);
            }
            if (ObjectUtil.isNotNull(customerImportVo.getContactName()) && customerImportVo.getContactName().length() > 100) {
                return BaseResult.ofFail(EdmErrorCode.CONTACT_NAME_LENGTH_ERROR);
            }
            if (ObjectUtil.isNotNull(customerImportVo.getCountryName()) && customerImportVo.getCountryName().length() > 100) {
                return BaseResult.ofFail(EdmErrorCode.COUNTRY_LENGTH_ERROR);
            }
            if (ObjectUtil.isNotNull(customerImportVo.getPhone()) && customerImportVo.getPhone().length() > 100) {
                return BaseResult.ofFail(EdmErrorCode.PHONE_LENGTH_ERROR);
            }
            if (ObjectUtil.isNotNull(customerImportVo.getWebsite()) && customerImportVo.getWebsite().length() > 100) {
                return BaseResult.ofFail(EdmErrorCode.WEBSITE_LENGTH_ERROR);
            }
            if (ObjectUtil.isNotNull(customerImportVo.getRemarks()) && customerImportVo.getRemarks().length() > 100) {
                return BaseResult.ofFail(EdmErrorCode.REMARK_LENGTH_ERROR);
            }
            customerImportVo.setEmail(customerImportVo.getEmail().trim());
        }
        //对导入数据进行去重操作
        Map<String, EdmOuterCustomerImportVo> distinctUsersMap = dataList.stream()
                .collect(Collectors.toMap(
                        EdmOuterCustomerImportVo::getEmail,
                        Function.identity(),
                        (u1, u2) -> u1));
        List<EdmOuterCustomerImportVo> distinctList = new ArrayList<>(distinctUsersMap.values());
        //添加上限校验
        if (ObjectUtil.isNull(groupId)) {
            if (distinctList.size() > MAX_LIMIT_SIZE) {
                return BaseResult.ofFail(EdmErrorCode.MAX_LIMIT_CUSTOMER);
            }
        } else {
            if (ObjectUtil.equals(type, 1) || ObjectUtil.equals(type, NumberConstants.TWO)) {
                List<EdmOuterCustomer> edmOuterCustomers = baseMapper.selectList(new LambdaQueryWrapper<EdmOuterCustomer>()
                        .eq(EdmOuterCustomer::getGroupId, groupId).eq(EdmOuterCustomer::getDeleteFlag, 0));
                List<String> containsEmail = edmOuterCustomers.stream().map(EdmOuterCustomer::getEmail).toList();
                List<EdmOuterCustomerImportVo> insertList = dataList.stream().filter(item -> !containsEmail.contains(item.getEmail())).toList();
                if (containsEmail.size() + insertList.size() > MAX_LIMIT_SIZE) {
                    return BaseResult.ofFail(EdmErrorCode.MAX_LIMIT_CUSTOMER);
                }
            }
        }
        // 加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), "edm", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();
        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    doExcelDataImport(type, groupId, groupName, description, irList, distinctList, user, importMessageMap);
                    importProcess.setImportStatus(true);
                    importProcess.setProgress(100.0);
                    importProgressService.setProgress(importProcess);
                    transactionManager.commit(status);
                } catch (ServiceException e) {
                    log.error("外部客群批量导入失败", e);
                    transactionManager.rollback(status);
                    irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(e.getResultCode(), locale)));

                } catch (Exception e) {
                    throw new ServiceException(e);
                } finally {
                    HuakeSecurityContextHolder.clearContext();
                    RedisUtil.unlock(processKey, 1);
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            //没有拿到锁就返回
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    private static List<EdmOuterCustomerImportVo> readCustomerInfosFromExcel(MultipartFile file) throws IOException {
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(EdmOuterCustomerImportVo.class);
        importVo.setDataRowIndex(1);
        importVo.setHeadRowIndex(1);
        importVo.setFileName(file.getOriginalFilename());
        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());
        return ExcelImportUtil.read(inputStream, importVo);
    }

    /**
     * 外部客群批量导入用户
     *
     * @param type        导入类型 1：新增同时更新客户 2：仅新增客户 3:仅更新客户 （仅客群id存在的情况下起作用）
     * @param groupId     客群id 存在则更新，不存在则新增
     * @param groupName   客群名称
     * @param description 客群描述
     * @param irList      导入结果
     * @param dataList    导入数据
     * @param user        当前用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void doExcelDataImport(Integer type, Long groupId,
                                  String groupName, String description,
                                  List<ImportValidatorResult> irList,
                                  List<EdmOuterCustomerImportVo> dataList, SecurityUserInfo user, Map<String, String> importMessageMap) {
        // 执行方法
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));

        //判断客群新增 or 修改
        if (ObjectUtil.isNull(groupId)) {
            doFirstAdd(groupName, description, dataList, user);
        } else {
            //修改客群名称或描述
            EdmCustomerGroup group = edmCustomerGroupService.selectOneGroupById(groupId);
            if (!ObjectUtil.equals(group.getName(), groupName)
                    || !ObjectUtil.equals(group.getDescription(), description)) {
                group.setName(groupName);
                group.setDescription(description);
                edmCustomerGroupService.updateById(group);
            }

            //根据type 区分如何处理数据  1：新增同时更新客户 2：仅新增客户 3:仅更新客户
            if (ObjectUtil.equals(type, 1)) {
                doSaveNewAndUpdateOld(groupId, dataList, user);
            } else if (ObjectUtil.equals(type, NumberConstants.TWO)) {
                doJustSaveNew(groupId, dataList, user);
            } else if (ObjectUtil.equals(type, NumberConstants.THREE)) {
                doJustUpdateOld(groupId, dataList, user);
            }

            //更新群组客户数量
            updateGroupEmailCount(groupId);
        }
    }


    /**
     * 新增外部客群及客户信息
     *
     * @param groupName   客群名称
     * @param description 客群描述
     * @param dataList    导入数据
     * @param user        当前用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void doFirstAdd(String groupName, String description, List<EdmOuterCustomerImportVo> dataList, SecurityUserInfo user) {
        EdmCustomerGroup group = new EdmCustomerGroup();
        long newGroupId = IdWorker.getId();
        group.setId(newGroupId);
        group.setType(1);
        group.setName(groupName);
        group.setDescription(description);
        group.setEmailNum(dataList.stream().map(EdmOuterCustomerImportVo::getEmail).distinct().toList().size());
        group.setOrgId(user.getOrgId());
        edmCustomerGroupService.insert(group);

        //新增
        List<EdmOuterCustomer> list = new ArrayList<>();
        for (EdmOuterCustomerImportVo customerImportVo : dataList) {
            EdmOuterCustomer outerCustomer = new EdmOuterCustomer();
            BeanUtils.copyProperties(customerImportVo, outerCustomer);
            outerCustomer.setGroupId(newGroupId);
            outerCustomer.setOrgId(user.getOrgId());
            outerCustomer.setCreateBy(user.getUserId());
            outerCustomer.setCreateTime(new Date());
            outerCustomer.setTenantId(user.getTenantId());
            list.add(outerCustomer);
        }
        saveBatch(list);
    }

    /**
     * 仅更新当前客运下的存在的客户信息
     *
     * @param groupId  客群id
     * @param dataList 导入数据
     * @param user     当前用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void doJustUpdateOld(Long groupId, List<EdmOuterCustomerImportVo> dataList, SecurityUserInfo user) {
        List<String> emailList = dataList.stream().map(EdmOuterCustomerImportVo::getEmail).distinct().toList();
        List<EdmOuterCustomer> edmOuterCustomers = baseMapper
                .selectList(new LambdaQueryWrapper<EdmOuterCustomer>()
                        .eq(EdmOuterCustomer::getGroupId, groupId)
                        .in(EdmOuterCustomer::getEmail, emailList)
                        .eq(EdmOuterCustomer::getDeleteFlag, 0));
        List<String> containsEmail = edmOuterCustomers.stream().map(EdmOuterCustomer::getEmail).toList();
        Map<String, EdmOuterCustomerImportVo> importVoMap = dataList.stream()
                .filter(item -> containsEmail.contains(item.getEmail()))
                .collect(Collectors.toMap(EdmOuterCustomerImportVo::getEmail, p -> p, (a, b) -> a));
        if (CollUtil.isNotEmpty(edmOuterCustomers)) {
            //更新客户信息
            for (EdmOuterCustomer edmOuterCustomer : edmOuterCustomers) {
                EdmOuterCustomerImportVo customerImportVo = importVoMap.get(edmOuterCustomer.getEmail());
                if (ObjectUtil.isNotNull(customerImportVo)) {
                    edmOuterCustomer.setName(customerImportVo.getName());
                    edmOuterCustomer.setContactName(customerImportVo.getContactName());
                    edmOuterCustomer.setCountryName(customerImportVo.getCountryName());
                    edmOuterCustomer.setPhone(customerImportVo.getPhone());
                    edmOuterCustomer.setWebsite(customerImportVo.getWebsite());
                    edmOuterCustomer.setRemarks(customerImportVo.getRemarks());
                    edmOuterCustomer.setUpdateBy(user.getUserId());
                    edmOuterCustomer.setUpdateTime(new Date());
                }
                updateBatchById(edmOuterCustomers);
            }
        }
    }

    /**
     * 仅更新当前客群下的存在的客户信息
     *
     * @param groupId  客群id
     * @param dataList 导入数据
     * @param user     当前用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void doJustSaveNew(Long groupId, List<EdmOuterCustomerImportVo> dataList, SecurityUserInfo user) {
        List<EdmOuterCustomer> edmOuterCustomers = baseMapper
                .selectList(new LambdaQueryWrapper<EdmOuterCustomer>()
                        .eq(EdmOuterCustomer::getGroupId, groupId).eq(EdmOuterCustomer::getDeleteFlag, 0));
        List<String> containsEmail = edmOuterCustomers.stream().map(EdmOuterCustomer::getEmail).toList();
        List<EdmOuterCustomerImportVo> insertList = dataList.stream().filter(item -> !containsEmail.contains(item.getEmail())).toList();
        if (CollUtil.isNotEmpty(insertList)) {
            //重新导入所有用户信息
            List<EdmOuterCustomer> list = new ArrayList<>(insertList.size());
            for (EdmOuterCustomerImportVo customerImportVo : insertList) {
                EdmOuterCustomer outerCustomer = new EdmOuterCustomer();
                BeanUtils.copyProperties(customerImportVo, outerCustomer);
                outerCustomer.setGroupId(groupId);
                outerCustomer.setOrgId(user.getOrgId());
                outerCustomer.setCreateBy(user.getUserId());
                outerCustomer.setCreateTime(new Date());
                outerCustomer.setTenantId(user.getTenantId());
                list.add(outerCustomer);
            }
            saveBatch(list);
        }
    }


    /**
     * 新增同时更新客户
     *
     * @param groupId  客群id
     * @param dataList 导入数据
     * @param user     当前用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void doSaveNewAndUpdateOld(Long groupId, List<EdmOuterCustomerImportVo> dataList, SecurityUserInfo
            user) {
        //根据导入数据筛选对应的客户信息为新增还是修改
        List<String> emailList = dataList.stream().map(EdmOuterCustomerImportVo::getEmail).distinct().toList();
        List<EdmOuterCustomer> edmOuterCustomers = baseMapper
                .selectList(new LambdaQueryWrapper<EdmOuterCustomer>()
                        .eq(EdmOuterCustomer::getGroupId, groupId)
                        .in(EdmOuterCustomer::getEmail, emailList)
                        .eq(EdmOuterCustomer::getDeleteFlag, 0));

        if (CollUtil.isEmpty(edmOuterCustomers)) {
            //全部为新增操作
            List<String> insertedEmailList = new ArrayList<>();
            List<EdmOuterCustomer> list = new ArrayList<>();
            for (EdmOuterCustomerImportVo customerImportVo : dataList) {
                buildAddInfos(groupId, user, customerImportVo, insertedEmailList, list);
            }
            baseMapper.batchInsert(list);
        } else {
            Map<String, EdmOuterCustomer> excitedEmailMap = edmOuterCustomers.stream()
                    .collect(Collectors.toMap(EdmOuterCustomer::getEmail, p -> p, (a, b) -> a));
            List<String> insertedEmailList = new ArrayList<>();
            List<EdmOuterCustomer> addList = new ArrayList<>();
            List<EdmOuterCustomer> updateList = new ArrayList<>();
            for (EdmOuterCustomerImportVo customerImportVo : dataList) {
                if (excitedEmailMap.containsKey(customerImportVo.getEmail())) {
                    //修改
                    EdmOuterCustomer edmOuterCustomer = excitedEmailMap.get(customerImportVo.getEmail());
                    if (ObjectUtil.isNotNull(customerImportVo)) {
                        edmOuterCustomer.setName(customerImportVo.getName());
                        edmOuterCustomer.setContactName(customerImportVo.getContactName());
                        edmOuterCustomer.setCountryName(customerImportVo.getCountryName());
                        edmOuterCustomer.setPhone(customerImportVo.getPhone());
                        edmOuterCustomer.setWebsite(customerImportVo.getWebsite());
                        edmOuterCustomer.setRemarks(customerImportVo.getRemarks());
                        edmOuterCustomer.setUpdateBy(user.getUserId());
                        edmOuterCustomer.setUpdateTime(new Date());
                        updateList.add(edmOuterCustomer);
                    }
                } else {
                    buildAddInfos(groupId, user, customerImportVo, insertedEmailList, addList);
                }

            }
            if (CollUtil.isNotEmpty(addList)) {
                baseMapper.batchInsert(addList);
            }
            if (CollUtil.isNotEmpty(updateList)) {
                updateBatchById(updateList);
            }
        }
    }

    private static void buildAddInfos(Long groupId, SecurityUserInfo user,
                                      EdmOuterCustomerImportVo customerImportVo,
                                      List<String> insertedEmailList, List<EdmOuterCustomer> addList) {
        if (!insertedEmailList.contains(customerImportVo.getEmail())) {
            insertedEmailList.add(customerImportVo.getEmail());
            EdmOuterCustomer outerCustomer = new EdmOuterCustomer();
            BeanUtils.copyProperties(customerImportVo, outerCustomer);
            outerCustomer.setGroupId(groupId);
            outerCustomer.setOrgId(user.getOrgId());
            outerCustomer.setCreateBy(user.getUserId());
            outerCustomer.setCreateTime(new Date());
            outerCustomer.setUpdateBy(user.getUserId());
            outerCustomer.setUpdateTime(new Date());
            outerCustomer.setTenantId(user.getTenantId());
            outerCustomer.setDeleteFlag(0);
            addList.add(outerCustomer);
        }
    }

    /**
     * 通过客群id集合删除外部客户信息
     *
     * @param groupIds 客群id集合
     */
    public void deleteByGroupIds(List<Long> groupIds) {
        if (CollUtil.isEmpty(groupIds)) {
            throw new ServiceException(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaUpdateWrapper<EdmOuterCustomer> lambdaUpdateWrapper = new LambdaUpdateWrapper<EdmOuterCustomer>()
                .set(EdmOuterCustomer::getDeleteFlag, NormalDeleteEnum.DELETED.getKey())
                .in(EdmOuterCustomer::getGroupId, groupIds);
        update(lambdaUpdateWrapper);
    }

    /**
     * 批量新增外部客群
     *
     * @param edmOuterCustomers 外部客户信息
     * @return int
     */
    public int batchInsert(List<EdmOuterCustomer> edmOuterCustomers) {
        return baseMapper.batchInsert(edmOuterCustomers);
    }
}
