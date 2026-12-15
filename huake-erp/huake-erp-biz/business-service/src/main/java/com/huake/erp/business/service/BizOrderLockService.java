package com.huake.erp.business.service;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.business.vo.req.BizOrderLockReqVo;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 业务中心锁单服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-25
 */
@Slf4j
@Service
public class BizOrderLockService {

    /**
     * 锁单校验
     *
     * @param id       单据id
     * @param createBy 制单人id
     * @param typeEnum 单据类型
     */
    public static void verifyLock(Long id, Long createBy, BizSourceBillTypeEnum typeEnum) {
        if (ObjectUtil.isNotNull(createBy)
                && CommonConstants.SYSTEM_BY.equals(createBy) && (lockBelongTo(id, typeEnum.getValue()))) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
    }

    /**
     * 锁单流程方法 默认时间为20min
     *
     * @param reqVo 锁单参数
     *              see:BizSourceBillTypeEnum
     * @return 成功-true 失败-false-响应提示信息
     */
    public BaseResult<Object> orderLock(BizOrderLockReqVo reqVo) {
        if (!CommonConstants.SYSTEM_BY.equals(reqVo.getCreateBy())) {
            // 如果不是系统制单则不进行锁单操作
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        if (ObjectUtil.isNull(reqVo.getSeconds())) {
            // 如果没有传锁的过期时间默认20分钟
            reqVo.setSeconds((long) RedisLockKeyEnum.BUSINESS_ORDER_LOCK.getLeaseTime());
        }
        return orderLock(reqVo.getBillId(), reqVo.getBillType(), reqVo.getSeconds());
    }

    /**
     * 锁单流程方法
     *
     * @param billId   单据id
     * @param billType 单据类型 see:BizSourceBillTypeEnum
     * @param seconds  锁单时间 单位秒
     * @return 成功-true 失败-false-响应提示信息
     */
    public BaseResult<Object> orderLock(Long billId, Integer billType, Long seconds) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        String key = buildLockKey(billType, billId);
        String val = RedisUtil.strGet(key);
        // 判断单据是否已有锁
        if (CharSequenceUtil.isNotBlank(val)) {
            // 如果存在锁，判断是否是当前操作人持有的锁
            String[] userInfo = val.split(":");
            if (userInfo[0].equals(user.getUserId().toString())) {
                // 如果是当前操作人持有的锁，则放行
                return BaseResult.ofSuccess(Boolean.TRUE);
            }
            // 如果不是当前操作人持有的锁，则不允许操作
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_LOCK_BE_EDITING.getCode(),
                    userInfo[1] + BusinessCenterErrorCode.BIZ_ORDER_LOCK_BE_EDITING.getMessage(),
                    Boolean.FALSE);
        }
        // 如果不存在锁，放行并锁单
        try {
            lock(key, seconds);
        } catch (Exception e) {
            log.info("锁单失败，单据id:{}", billId);
            // 锁单失败, 不允许继续操作
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_LOCK_FALSE.getCode(),
                    BusinessCenterErrorCode.BIZ_ORDER_LOCK_FALSE.getMessage(), Boolean.FALSE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 点击保存后，判断是否有锁
     * 如果有判断当前锁是否属于当前操作人
     *
     * @param key 锁key
     * @return false-没锁 或 有锁且是当前人持有的锁，放行
     * true-有锁且不是当前操作人持有的锁，不允许操作
     */
    public static boolean lockBelongTo(String key) {
        String val = RedisUtil.strGet(key);
        if (CharSequenceUtil.isBlank(val)) {
            // 没锁，放行
            return false;
        }
        String[] userInfo = val.split(":");
        return !userInfo[0].equals(SecurityUtil.getUser().getOriginalUser().getUserId().toString());
    }

    /**
     * 点击保存后，判断是否有锁
     * 如果有判断当前锁是否属于当前操作人
     *
     * @param billId   单据id
     * @param billType 单据类型 see:BizSourceBillTypeEnum
     * @return false-锁单可操作或没锁 true-锁单但不可操作
     */
    public static boolean lockBelongTo(Long billId, Integer billType) {
        if (ObjectUtil.isNull(billId)) {
            // 新增单据，没有id，无需锁单放行
            return false;
        }
        String key = buildLockKey(billType, billId);
        return lockBelongTo(key);
    }

    /**
     * 根据单据id和单据类型获取订单锁状态
     *
     * @param billId   单据id
     * @param billType 单据类型 see:BizSourceBillTypeEnum
     * @return true-没有锁 false-已锁
     */
    public Boolean getLockState(Long billId, Integer billType) {
        String key = buildLockKey(billType, billId);
        return getLockState(key);
    }

    /**
     * 根据key获取订单锁状态
     *
     * @return true-没有锁 false-已锁
     */
    public Boolean getLockState(String key) {
        // 判断是否上锁
        if (Boolean.TRUE.equals(RedisUtil.hasKey(key))) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }

    /**
     * 根据单据id和单据类型获取锁
     *
     * @param billId   单据id
     * @param billType 单据类型 see:BizSourceBillTypeEnum
     * @return redis锁信息
     */
    public String getLock(Long billId, Integer billType) {
        String key = buildLockKey(billType, billId);
        return getLock(key);
    }

    /**
     * 根据key获取锁
     *
     * @param key redis key
     * @return redis锁信息
     */
    public String getLock(String key) {
        return RedisUtil.strGet(key);
    }

    /**
     * 锁单
     *
     * @param key redisKey
     */
    public void lock(String key, Long seconds) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        String val = user.getUserId().toString() + ":" + user.getRealName();
        RedisUtil.strSet(key, val, seconds);
    }

    /**
     * 锁单
     *
     * @param billType 单据类型 see:BizSourceBillTypeEnum
     * @param billId   单据id
     */
    public void lock(Integer billType, Long billId, Long seconds) {
        String key = buildLockKey(billType, billId);
        lock(key, seconds);
    }

    /**
     * key：单据类型:组织id:单据id   val：K:userId（当前操作人id）V:当前操作人姓名
     *
     * @param billType 单据类型 see:BizSourceBillTypeEnum
     * @param billId   单据id
     * @return redis锁的key
     */
    public static String buildLockKey(Integer billType, Long billId) {
        return RedisLockKeyEnum.BUSINESS_ORDER_LOCK
                .getRealKey(billType, SecurityUtil.getUser().getOrgId(), billId);
    }

    /**
     * 释放锁操作
     *
     * @param reqVo 锁参数
     * @return 是否成功
     */
    public BaseResult<Object> orderUnlock(BizOrderLockReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        String key = buildLockKey(reqVo.getBillType(), reqVo.getBillId());
        if (!CommonConstants.SYSTEM_BY.equals(reqVo.getCreateBy())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        String val = RedisUtil.strGet(key);
        if (CharSequenceUtil.isBlank(val)) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        String[] userInfo = val.split(":");
        if (!userInfo[0].equals(user.getUserId().toString())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        return Boolean.TRUE.equals(RedisUtil.delete(key)) ?
                BaseResult.ofSuccess(Boolean.TRUE) :
                BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_LOCK_RELEASE_FALSE);
    }

    /**
     * 判断单据当前登录人是否可以编辑
     *
     * @param billId      单据id
     * @param billType    单据类型 see:BizSourceBillTypeEnum
     * @param operationId 单据操作人id
     * @return true 可以编辑 FALSE 不可编辑
     */
    public boolean billCanBeEdit(Long billId, Integer billType, Long operationId) {
        // 如果单据是系统制单
        if (Objects.equals(operationId, CommonConstants.SYSTEM_BY)) {
            return !lockBelongTo(billId, billType);
        }
        return true;
    }

}
