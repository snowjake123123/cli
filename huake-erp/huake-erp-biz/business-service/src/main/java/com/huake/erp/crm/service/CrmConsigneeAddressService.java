package com.huake.erp.crm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmConsigneeAddressMapper;
import com.huake.erp.crm.entity.CrmConsigneeAddress;
import com.huake.erp.crm.vo.req.CrmConsigneeAddressReqVo;
import com.huake.erp.crm.vo.req.CrmConsigneeAddressVo;
import com.huake.erp.crm.vo.resp.CrmConsigneeAddressPageVo;
import com.huake.erp.crm.vo.resp.CrmConsigneeOrderAddressVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 客户收件地址表(CrmConsigneeAddress)表服务实现类
 *
 * @author kimi
 * @since 2022-11-28
 */
@Service
public class CrmConsigneeAddressService extends ServiceImpl<CrmConsigneeAddressMapper, CrmConsigneeAddress> {

    /**
     * 通过ID查询单条数据
     *
     * @param addressId 主键
     * @return 实例对象
     */
    public BaseResult<CrmConsigneeAddressPageVo> queryById(Long addressId) {
        return BaseResult.ofSuccess(baseMapper.getConsigneeAddressOne(addressId));
    }

    /**
     * 分页查询所有
     *
     * @param consigneeAddress 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<CrmConsigneeAddressPageVo>> getConsigneeAddressListByPage(
            CrmConsigneeAddressReqVo consigneeAddress) {
        Page<CrmConsigneeAddressPageVo> page =
                new Page<>(consigneeAddress.getPageNum(), consigneeAddress.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getCrmConsigneeAddressList(page, consigneeAddress));
    }

    /**
     * 全部列表
     *
     * @param consigneeAddress 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<CrmConsigneeAddressPageVo>> getConsigneeAddressList(
            CrmConsigneeAddressReqVo consigneeAddress) {
        return BaseResult.ofSuccess(baseMapper.getCrmConsigneeAddressList(consigneeAddress));
    }

    /**
     * 分页查询一个客户的收件地址
     *
     * @param customerId 筛选条件
     * @param pageNum    当前分页
     * @param pageSize   分页大小
     * @return 查询结果
     */
    public BaseResult<Page<CrmConsigneeAddressPageVo>> getCrmConsigneeAddressListPageByCustomerId(
            Long customerId, Integer pageNum, Integer pageSize) {
        Page<CrmConsigneeAddressPageVo> page = new Page<>(pageNum, pageSize);
        return BaseResult.ofSuccess(baseMapper.getCrmConsigneeAddressListByCustomerId(page, customerId));
    }

    /**
     * 查询一个客户的收件地址列表
     *
     * @param customerId 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<CrmConsigneeAddressPageVo>> getCrmConsigneeAddressListByCustomerId(Long customerId) {
        return BaseResult.ofSuccess(baseMapper.getCrmConsigneeAddressListByCustomerId(customerId));
    }

    /**
     * 查询多个客户的收件地址列表
     *
     * @param customerIds 客户ID列表
     * @return 查询结果
     */
    public List<CrmConsigneeAddress> getCrmConsigneeAddressListByCustomerIds(List<Long> customerIds) {
        return baseMapper.getCrmConsigneeAddressListByCustomerIds(customerIds);
    }

    /**
     * 新增数据
     *
     * @param consigneeAddressVo 实例对象
     * @return 实例对象
     */
    public BaseResult<Integer> insert(CrmConsigneeAddressVo consigneeAddressVo) {
        //校验合法性
        if (Boolean.FALSE.equals(DefaultStatusEnum.checkValue(consigneeAddressVo.getIsDefault()))) {
            return BaseResult.ofFail(CommonErrorCode.DEFAULT_STATUS_INVALID);
        }
        //判断是否为默认，0默认1不默认
        if (Objects.equals(consigneeAddressVo.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey())) {
            //将原有默认改为非默认
            updateOtherNotDefault(consigneeAddressVo.getCustomerId(), consigneeAddressVo.getAddressType());
        }
        CrmConsigneeAddress crmConsigneeAddress = new CrmConsigneeAddress();
        BeanUtil.copyProperties(consigneeAddressVo, crmConsigneeAddress);
        crmConsigneeAddress.setAddressStatus(EnableDisableEnum.ENABLE.getValue());
        crmConsigneeAddress.setAddressId(IdWorker.getId());
        return BaseResult.ofSuccess(baseMapper.insert(crmConsigneeAddress));
    }

    /**
     * 将原有默认改为非默认
     */
    public void updateOtherNotDefault(Long customerId, String addressType) {
        LambdaUpdateWrapper<CrmConsigneeAddress> luw = new LambdaUpdateWrapper<>();
        luw.eq(CrmConsigneeAddress::getIsDefault, DefaultStatusEnum.THE_DEFAULT.getKey())
                .eq(CrmConsigneeAddress::getCustomerId, customerId)
                .eq(CrmConsigneeAddress::getAddressType, addressType)
                .eq(CrmConsigneeAddress::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        luw.set(CrmConsigneeAddress::getIsDefault, DefaultStatusEnum.NOT_DEFAULT.getKey());
        baseMapper.update(luw);
    }

    /**
     * 修改数据
     *
     * @param consigneeAddressVo 实例对象
     * @return 实例对象
     */
    public BaseResult<Integer> update(CrmConsigneeAddressVo consigneeAddressVo) {
        CrmConsigneeAddress crmConsigneeAddress = getById(consigneeAddressVo.getAddressId());
        if (Objects.isNull(crmConsigneeAddress)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CONSIGNEE_ADDRESS_NOT_EXIST);
        }
        //校验合法性
        if (Boolean.FALSE.equals(DefaultStatusEnum.checkValue(consigneeAddressVo.getIsDefault()))) {
            return BaseResult.ofFail(CommonErrorCode.DEFAULT_STATUS_INVALID);
        }
        //判断是否为默认，0默认1不默认
        if (Objects.equals(consigneeAddressVo.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey())) {
            //将原有默认改为非默认
            updateOtherNotDefault(consigneeAddressVo.getCustomerId(), consigneeAddressVo.getAddressType());
        }
        BeanUtil.copyProperties(consigneeAddressVo, crmConsigneeAddress);
        return BaseResult.ofSuccess(baseMapper.updateById(crmConsigneeAddress));
    }

    /**
     * 批量删除数据
     *
     * @param addressIds 主键集合
     * @return 是否成功
     */
    public BaseResult<Integer> delete(List<Long> addressIds) {
        if (CollUtil.isEmpty(addressIds)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        return BaseResult.ofSuccess(baseMapper.delete(addressIds));
    }

    /**
     * 根据客户id批量删除数据
     *
     * @param customerIdList 客户id集合
     * @return 是否成功
     */
    public BaseResult<List<Integer>> deleteByCustomerId(List<Long> customerIdList) {
        List<Integer> integerList = new ArrayList<>();
        for (Long customerId : customerIdList) {
            LambdaUpdateWrapper<CrmConsigneeAddress> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
            lambdaUpdateWrapper.eq(CrmConsigneeAddress::getCustomerId, customerId);
            lambdaUpdateWrapper.set(CrmConsigneeAddress::getDeleteFlag, 1);
            integerList.add(baseMapper.update(lambdaUpdateWrapper));
        }
        return BaseResult.ofSuccess(integerList);
    }

    /**
     * 启用禁用
     *
     * @param req 启用禁用视图
     * @return 是否成功
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo req) {
        return QuickSqlUtil.enableOrDisable(req, getBaseMapper(), "address_status");
    }

    /**
     * 订单获取客户地址信息 先取默认地址 后取最新的地址
     *
     * @param customerId 客户id
     * @return 返回客户信息
     */
    public BaseResult<List<CrmConsigneeOrderAddressVo>> getConsigneeOrderAddressByCustomerId(Long customerId) {
        return BaseResult.ofSuccess(baseMapper.getConsigneeOrderAddressByCustomerId(customerId));
    }

    /**
     * 批量数据校验
     *
     * @param crmConsigneeAddressList 客户收货地址
     * @return 是否有误
     */
    public BaseResult<Object> checkUpsertBatch(List<CrmConsigneeAddressVo> crmConsigneeAddressList) {
        if (CollUtil.isEmpty(crmConsigneeAddressList)) {
            return null;
        }

        //校验合法性
        boolean defaultValue = crmConsigneeAddressList.stream()
                .anyMatch(contact -> Boolean.FALSE.equals(DefaultStatusEnum.checkValue(contact.getIsDefault())));
        if (defaultValue) {
            return BaseResult.ofFail(CommonErrorCode.DEFAULT_STATUS_INVALID);
        }
        return null;
    }

    /**
     * 数据批量处理
     *
     * @param customerId           客户id
     * @param consigneeAddressList 收货地址信息
     */
    public void upsertBatch(Long customerId, List<CrmConsigneeAddressVo> consigneeAddressList) {
        List<CrmConsigneeAddress> addresses = Lists.newArrayList();
        if (Objects.nonNull(customerId)) {
            LambdaUpdateWrapper<CrmConsigneeAddress> lambdaUpdateWrapper =
                    new LambdaUpdateWrapper<CrmConsigneeAddress>()
                            .eq(CrmConsigneeAddress::getCustomerId, customerId);
            addresses = list(lambdaUpdateWrapper);
        }
        // 数据库存储数据
        List<Long> removeIds = addresses.stream().map(CrmConsigneeAddress::getAddressId).collect(Collectors.toList());
        // 新增
        List<CrmConsigneeAddress> insertBatch = Lists.newArrayList();
        // 修改
        List<CrmConsigneeAddress> updateBatch = Lists.newArrayList();
        // 删除
        for (CrmConsigneeAddressVo crmConsigneeAddressVo : consigneeAddressList) {
            CrmConsigneeAddress crmConsigneeAddress = new CrmConsigneeAddress();
            BeanUtil.copyProperties(crmConsigneeAddressVo, crmConsigneeAddress);
            crmConsigneeAddress.setAddressStatus(EnableDisableEnum.ENABLE.getValue());
            crmConsigneeAddress.setCustomerId(customerId);
            if (Objects.isNull(crmConsigneeAddress.getAddressId())) {
                insertBatch.add(crmConsigneeAddress);
                continue;
            }
            removeIds.remove(crmConsigneeAddress.getAddressId());
            updateBatch.add(crmConsigneeAddress);
        }

        // 数据处理
        handlerData(insertBatch, updateBatch, removeIds);
    }

    /**
     * 批量新增数据
     *
     * @param insertDatas 联系人集合
     * @param customerId  customerId
     */
    public void saveAll(Long customerId, List<CrmConsigneeAddressVo> insertDatas) {
        if (CollUtil.isEmpty(insertDatas)) {
            return;
        }
        SecurityUserInfo loginUser = SecurityUtil.getUser();
        List<CrmConsigneeAddress> addresss = CollUtil.trans(insertDatas, c -> {
            CrmConsigneeAddress address = new CrmConsigneeAddress();
            BeanUtil.copyProperties(c, address);
            address.setCustomerId(customerId);
            address.setAddressId(IdWorker.getId());
            address.setTenantId(loginUser.getTenantId());
            address.setCreateBy(loginUser.getUserId());
            address.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            address.setCreateTime(new Date());
            return address;
        }).stream().collect(Collectors.toList());

        baseMapper.insertBatch(addresss);

    }

    /**
     * 批量修改
     *
     * @param datas      联系人集合
     * @param customerId customerId
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateBatch(Long customerId, @Validated List<CrmConsigneeAddressVo> datas) {
        List<Long> upIds = new ArrayList<>();
        List<CrmConsigneeAddressPageVo> oldDatas = baseMapper.getCrmConsigneeAddressListByCustomerId(customerId);
        List<Long> oldIds = oldDatas.stream().map(CrmConsigneeAddressPageVo::getAddressId).toList();
        if (CollUtil.isNotEmpty(datas)) {
            List<CrmConsigneeAddressVo> insertDatas = datas.stream().filter(d -> Objects.isNull(d.getAddressId())
                            || Objects.equals(d.getAddressId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                this.saveAll(customerId, insertDatas);
            }
            List<CrmConsigneeAddressVo> updateDatas = datas.stream().filter(d -> Objects.nonNull(d.getAddressId())
                            && !Objects.equals(d.getAddressId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(updateDatas)) {
                updateDatas.forEach(u -> {
                    update(u);
                    upIds.add(u.getAddressId());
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
                delete(removeIds);
            }
        }
    }

    /**
     * 新增/修改/删除
     *
     * @param insertBatch 批量新增
     * @param updateBatch 批量修改
     * @param removeIds   批量删除
     */
    private void handlerData(List<CrmConsigneeAddress> insertBatch, List<CrmConsigneeAddress> updateBatch,
                             List<Long> removeIds) {
        // 新增
        if (CollUtil.isNotEmpty(insertBatch)) {
            saveBatch(insertBatch);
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

    @Transactional(rollbackFor = Exception.class)
    public void updateMergeAddress(List<Long> addAddressesIds, List<CrmConsigneeAddress> allCrmConsigneeAddresses,
                                   List<Long> removeAddressesIds, Long retainCustomerId) {
        if (CollUtil.isNotEmpty(addAddressesIds)) {
            List<CrmConsigneeAddress> addAddresses = allCrmConsigneeAddresses.stream().filter(o -> addAddressesIds.contains(o.getAddressId()))
                    .peek(o -> {
                        o.setAddressId(IdWorker.getId());
                        o.setCustomerId(retainCustomerId);
                        o.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
                    }).toList();
            saveBatch(addAddresses);
        }
        if (CollUtil.isNotEmpty(removeAddressesIds)) {
            delete(removeAddressesIds);
        }
    }
}
