package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmBillingInfoMapper;
import com.huake.erp.crm.entity.CrmBillingInfo;
import com.huake.erp.crm.vo.req.CrmBillingInfoAddVo;
import com.huake.erp.crm.vo.req.CrmBillingInfoEditVo;
import com.huake.erp.crm.vo.req.CrmBillingInfoReqVo;
import com.huake.erp.crm.vo.resp.CrmBillingInfoPageVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 客户开票信息管理实现类
 *
 * @author yuan.y
 * @since 2022-11-28
 */
@Service
public class CrmBillingInfoService extends ServiceImpl<CrmBillingInfoMapper, CrmBillingInfo> {

    /**
     * 新增客户开票信息
     *
     * @param crmBillingInfoAddVo 新增参数对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(CrmBillingInfoAddVo crmBillingInfoAddVo) {
        // 校验纳税人识别号
        CrmBillingInfo byTaxpayerNo = baseMapper.selectOne(new QueryWrapper<CrmBillingInfo>()
                .eq("taxpayer_no", crmBillingInfoAddVo.getTaxpayerNo().trim()).last("limit 1"));
        if (ObjectUtil.isNotNull(byTaxpayerNo)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_TAXPAYER_NO_EXIST);
        }
        // 校验银行账号信息
        CrmBillingInfo byBankAccount = baseMapper.selectOne(new LambdaQueryWrapper<CrmBillingInfo>()
                .eq(CrmBillingInfo::getBankAccount, crmBillingInfoAddVo.getBankAccount().trim()).last("limit 1"));
        if (ObjectUtil.isNotNull(byBankAccount)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_BANK_ACCOUNT_NO_EXIST);
        }
        // 设置为默认开票信息
        if (DefaultStatusEnum.THE_DEFAULT.getKey().equals(crmBillingInfoAddVo.getDefaultStatus())) {
            setDefaultStatus(crmBillingInfoAddVo.getCustomerId());
        }
        // 保存信息
        CrmBillingInfo crmBillingInfo = new CrmBillingInfo();
        BeanUtil.copyProperties(crmBillingInfoAddVo, crmBillingInfo);
        baseMapper.insert(crmBillingInfo);
        return BaseResult.ofSuccess(CommonErrorCode.ADDED_SUCCESSFULLY);
    }

    /**
     * 批量删除客户开票信息
     *
     * @param idList 开票信息id集合
     * @return 是否成功
     */
    public BaseResult<Object> remove(List<Long> idList) {
        // 校验参数
        if (ObjectUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // todo 删除时要判断是否以此开票信息开具过发票，如果用过此开票信息，则该条数据不能删除，需要根据开票信息查询对应开具过的发票数据
        baseMapper.deleteByIds(idList);
        return BaseResult.ofSuccess(CommonErrorCode.DELETED_SUCCESSFULLY);
    }

    /**
     * 修改客户开票信息
     *
     * @param id                   开票信息id
     * @param crmBillingInfoEditVo 修改参数对象
     * @return 修改后的开票信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<CrmBillingInfo> update(String id, CrmBillingInfoEditVo crmBillingInfoEditVo) {
        // 校验参数
        CrmBillingInfo crmBillingInfo = baseMapper.selectById(id);
        if (ObjectUtil.isNull(crmBillingInfo)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_BILLING_INFO_NOT_EXIST);
        }
        // 校验纳税人识别号
        CrmBillingInfo byTaxpayerNo = baseMapper.selectOne(new QueryWrapper<CrmBillingInfo>()
                .eq("taxpayer_no", crmBillingInfoEditVo.getTaxpayerNo())
                .ne("billing_id", id).last("limit 1"));
        if (ObjectUtil.isNotNull(byTaxpayerNo)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_TAXPAYER_NO_EXIST);
        }
        // 设置新的默认开票信息，将其他默认修改为非默认
        if (DefaultStatusEnum.THE_DEFAULT.getKey().equals(crmBillingInfoEditVo.getDefaultStatus())) {
            setDefaultStatus(crmBillingInfo.getCustomerId());
        }
        BeanUtil.copyProperties(crmBillingInfoEditVo, crmBillingInfo);
        // 如果该条信息未启用，设置为默认则自动启用
        if (DefaultStatusEnum.THE_DEFAULT.getKey().equals(crmBillingInfoEditVo.getDefaultStatus())
                && crmBillingInfo.getBillingStatus().equals(EnableDisableEnum.DISABLE.getValue())) {
            crmBillingInfo.setBillingStatus(EnableDisableEnum.ENABLE.getValue());
        }
        crmBillingInfo.setUpdateBy(SecurityUtil.getUser().getUserId());
        crmBillingInfo.setUpdateTime(new Date());
        baseMapper.updateById(crmBillingInfo);
        return BaseResult.ofSuccess(crmBillingInfo);
    }

    /**
     * 根据条件查询客户开票信息
     *
     * @param reqVo 查询参数对象
     * @return 客户开票信息列表
     */
    public BaseResult<Page<CrmBillingInfoPageVo>> findList(CrmBillingInfoReqVo reqVo) {
        Page<CrmBillingInfoPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CrmBillingInfoPageVo> iPage = baseMapper.findList(page, reqVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 根据id查询客户开票信息
     *
     * @param id 客户开票信息id
     * @return 客户开票信息
     */
    public BaseResult<CrmBillingInfoPageVo> getById(Long id) {
        CrmBillingInfoPageVo crmBillingInfo = baseMapper.findById(id);
        return BaseResult.ofSuccess(crmBillingInfo);
    }

    /**
     * 批量操作客户开票信息启用或禁用
     *
     * @return 操作是否成功
     */
    public BaseResult<Object> enableOrDisable(EnableOrDisableReqVo req) {

        List<Long> idList = req.getIdList();
        Integer status = req.getStatus();
        if (Boolean.FALSE.equals(NormalDeleteEnum.checkValue(status))) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        baseMapper.enableOrDisable(idList, status);
        return BaseResult.ofSuccess(CommonErrorCode.OPERATION_SUCCEEDED);
    }

    /**
     * 根据条件查询全部客户开票信息
     *
     * @param crmBillingInfoReqVo 查询条件对象
     * @return 客户开票信息列表
     */
    public BaseResult<List<CrmBillingInfoPageVo>> findAll(CrmBillingInfoReqVo crmBillingInfoReqVo) {
        List<CrmBillingInfoPageVo> crmBillingInfoList = baseMapper.findAll(crmBillingInfoReqVo);
        return BaseResult.ofSuccess(crmBillingInfoList);
    }

    /**
     * 设置默认开票信息
     */
    private void setDefaultStatus(Long customerId) {
        LambdaUpdateWrapper<CrmBillingInfo> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(CrmBillingInfo::getDefaultStatus, DefaultStatusEnum.THE_DEFAULT.getKey())
                .eq(CrmBillingInfo::getCustomerId, customerId)
                .eq(CrmBillingInfo::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .set(CrmBillingInfo::getDefaultStatus, DefaultStatusEnum.NOT_DEFAULT.getKey());
        baseMapper.update(updateWrapper);
    }

    /**
     * 批量根据客户id删除客户开票信息
     *
     * @param customerIds 客户ids
     * @return 是否成功
     */
    public BaseResult<Object> deleteByCustomerId(List<Long> customerIds) {
        if (ObjectUtil.isEmpty(customerIds)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        baseMapper.batchDeleteByCustomerId(customerIds);
        return BaseResult.ofSuccess(CommonErrorCode.OPERATION_SUCCEEDED);
    }

    /**
     * 获取默认的开票信息 如果没有默认的按照时间倒序选择最新的
     *
     * @return 返回开票信息
     */
    public BaseResult<CrmBillingInfoPageVo> getDefaultBillingInfoByCustomer(Long customerId) {
        CrmBillingInfoReqVo crmBillingInfoReqVo = new CrmBillingInfoReqVo();
        crmBillingInfoReqVo.setCustomerId(customerId);
        crmBillingInfoReqVo.setBillingStatus(EnableDisableEnum.ENABLE.getValue());

        List<CrmBillingInfoPageVo> all = baseMapper.findAll(crmBillingInfoReqVo);
        if (CollUtil.isEmpty(all)) {
            return BaseResult.ofSuccess(new CrmBillingInfoPageVo());
        }

        all = all.stream().sorted(Comparator.comparing(CrmBillingInfoPageVo::getDefaultStatus)
                        .thenComparing((con1, con2) -> con2.getBillingId().compareTo(con1.getBillingId())))
                .toList();

        return BaseResult.ofSuccess(all.get(0));
    }

    /**
     * 通过客户id获取开票信息
     *
     * @param customerIds 客户id集合
     * @return {@link BaseResult }<{@link CrmBillingInfoPageVo }>
     */
    public List<CrmBillingInfo> getBillingInfosByCustomerIds(List<Long> customerIds) {
        List<CrmBillingInfo> all = baseMapper.findAllByCustomerIds(customerIds);
        if (CollUtil.isEmpty(all)) {
            return Lists.newArrayList();
        }
        return all;
    }

    /**
     * 批量新增开票信息数据校验
     *
     * @param customerId         客户id
     * @param crmBillingInfoList 开票信息数据校验
     * @return 是否有误
     */
    public BaseResult<Object> checkUpsertBatch(Long customerId, List<CrmBillingInfoAddVo> crmBillingInfoList) {
        if (CollUtil.isEmpty(crmBillingInfoList)) {
            return null;
        }

        // 判断本次提交的纳税人识别号是否存在重复
        Map<String, Long> taxpayerNoMap = crmBillingInfoList.stream().map(CrmBillingInfoAddVo::getTaxpayerNo)
                .map(String::trim)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        if (taxpayerNoMap.entrySet().stream()
                .anyMatch(entry -> !Objects.equals(entry.getValue(), NumberConstants.LONG_ONE))) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_TAXPAYER_NO_EXIST);
        }

        // 校验纳税人识别号
        List<String> taxpayerNoList = crmBillingInfoList.stream().map(CrmBillingInfoAddVo::getTaxpayerNo)
                .map(String::trim).toList();

        // 校验银行账号
        List<String> bankAccountList = crmBillingInfoList.stream().map(CrmBillingInfoAddVo::getBankAccount)
                .map(String::trim).toList();

        if (CollUtil.isNotEmpty(taxpayerNoList) || CollUtil.isNotEmpty(bankAccountList)) {
            List<CrmBillingInfoPageVo> countTaxpayerList = baseMapper.countTaxpayerNo(customerId,
                    SecurityUtil.getUser().getOrgId(), taxpayerNoList, bankAccountList);
            if (countTaxpayerList.stream().map(CrmBillingInfoPageVo::getTaxpayerNo)
                    .anyMatch(StringUtils::isNotBlank)) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_TAXPAYER_NO_EXIST);
            }
            if (countTaxpayerList.stream().map(CrmBillingInfoPageVo::getBankAccount)
                    .anyMatch(StringUtils::isNotBlank)) {
                return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_BANK_ACCOUNT_NO_EXIST);
            }
        }
        return null;
    }

    /**
     * 批量新增/修改开票信息
     *
     * @param customerId      客户id
     * @param billingInfoList 开票信息
     */
    public void upsertBatch(Long customerId, List<CrmBillingInfoAddVo> billingInfoList) {
        List<CrmBillingInfo> addresses = Lists.newArrayList();
        if (Objects.nonNull(customerId)) {
            LambdaUpdateWrapper<CrmBillingInfo> lambdaUpdateWrapper =
                    new LambdaUpdateWrapper<CrmBillingInfo>()
                            .eq(CrmBillingInfo::getCustomerId, customerId);
            addresses = list(lambdaUpdateWrapper);
        }
        // 数据库存储数据
        List<Long> removeIds = addresses.stream().map(CrmBillingInfo::getBillingId).collect(Collectors.toList());
        // 新增
        List<CrmBillingInfo> insertBatch = Lists.newArrayList();
        // 修改
        List<CrmBillingInfo> updateBatch = Lists.newArrayList();
        for (CrmBillingInfoAddVo crmBillingInfoAddVo : billingInfoList) {
            CrmBillingInfo crmBillingInfo = new CrmBillingInfo();
            BeanUtil.copyProperties(crmBillingInfoAddVo, crmBillingInfo);
            crmBillingInfo.setCustomerId(customerId);
            if (Objects.isNull(crmBillingInfoAddVo.getBillingId())) {
                crmBillingInfo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                crmBillingInfo.setCreateBy(SecurityUtil.getUser().getUserId());
                crmBillingInfo.setUpdateBy(SecurityUtil.getUser().getUserId());
                crmBillingInfo.setCreateTime(new Date());
                crmBillingInfo.setUpdateTime(new Date());
                crmBillingInfo.setTenantId(SecurityUtil.getUser().getTenantId());
                crmBillingInfo.setBillingId(IdWorker.getId(crmBillingInfo));
                insertBatch.add(crmBillingInfo);
                continue;
            }
            removeIds.remove(crmBillingInfo.getBillingId());
            updateBatch.add(crmBillingInfo);
        }

        // 数据处理
        handlerData(insertBatch, updateBatch, removeIds);
    }

    /**
     * 新增/修改/删除
     *
     * @param insertBatch 批量新增
     * @param updateBatch 批量修改
     * @param removeIds   批量删除
     */
    private void handlerData(List<CrmBillingInfo> insertBatch, List<CrmBillingInfo> updateBatch, List<Long> removeIds) {
        // 新增
        if (CollUtil.isNotEmpty(insertBatch)) {
            baseMapper.insertBatch(insertBatch);
        }
        // 修改
        if (CollUtil.isNotEmpty(updateBatch)) {
            updateBatchById(updateBatch);
        }
        // 删除
        if (CollUtil.isNotEmpty(removeIds)) {
            removeBatchByIds(removeIds);
        }
    }

    public void updateBillingInfo(List<Long> addBillingInfoIds, List<CrmBillingInfo> allBillingInfos,
                                  List<Long> removeBillingInfoIds, Long retainCustomerId) {
        if (CollUtil.isNotEmpty(addBillingInfoIds)) {
            List<CrmBillingInfo> addBillingInfos = allBillingInfos.stream().filter(o -> addBillingInfoIds.contains(o.getBillingId()))
                    .peek(o -> {
                        o.setBillingId(IdWorker.getId());
                        o.setCustomerId(retainCustomerId);
                        o.setDefaultStatus(DefaultStatusEnum.NOT_DEFAULT.getKey());
                    }).toList();
            baseMapper.insertBatch(addBillingInfos);
        }
        if (CollUtil.isNotEmpty(removeBillingInfoIds)) {
            remove(removeBillingInfoIds);
        }
    }
}
