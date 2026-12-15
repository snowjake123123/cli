package com.huake.erp.co.service;


import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoWorkTimeMapper;
import com.huake.erp.co.entity.CoWorkTime;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Objects;

/**
 * 工作时间设置信息
 *
 * @author lw
 * @since 2024-07-04
 */
@Service
public class CoWorkTimeService extends ServiceImpl<CoWorkTimeMapper, CoWorkTime> {

    public CoWorkTime detail() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return getWorkTimeByOrgId(user.getOrgId());
    }

    public CoWorkTime getWorkTimeByOrgId(Long orgId) {
        LambdaQueryWrapper<CoWorkTime> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(CoWorkTime::getOrgId, orgId)
                .eq(CoWorkTime::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        return this.getOne(queryWrapper);
    }

    /**
     * 新增/修改
     *
     * @param coWorkTime
     * @return {@link CoWorkTime }
     */
    public BaseResult<Object> insertAndUpdate(CoWorkTime coWorkTime) {
        BaseResult<Object> checkResult = checkWorkTime(coWorkTime);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        CoWorkTime existsWorkTime = getWorkTimeByOrgId(user.getOrgId());
        if (Objects.isNull(existsWorkTime)) {
            coWorkTime.setId(IdWorker.getId());
            coWorkTime.setOrgId(user.getOrgId());
            this.save(coWorkTime);
        } else {
            if (Objects.isNull(coWorkTime.getRest()) || !coWorkTime.getRest()) {
                coWorkTime.setStartWorkTime(null);
                coWorkTime.setEndWorkTime(null);
            }
            coWorkTime.setOrgId(user.getOrgId());
            this.baseMapper.updateByCondition(coWorkTime);
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> checkWorkTime(CoWorkTime coWorkTime) {
        if (Objects.isNull(coWorkTime.getStartWorkTime())) {
            return BaseResult.ofFail(CoErrorCode.WORKING_HOURS_CANNOT_BE_EMPTY);
        }
        if (Objects.isNull(coWorkTime.getEndWorkTime())) {
            return BaseResult.ofFail(CoErrorCode.OFF_WORK_TIME_CANNOT_BE_EMPTY);
        }
        if (coWorkTime.getStartWorkTime().after(coWorkTime.getEndWorkTime())) {
            return BaseResult.ofFail(CoErrorCode.WORKING_HOURS_CANNOT_BE_LATER_THAN_THE_OFF_WORK_TIME);
        }
        if (Objects.nonNull(coWorkTime.getRest()) && coWorkTime.getRest()) {
            if (Objects.isNull(coWorkTime.getStartRestTime())) {
                return BaseResult.ofFail(CoErrorCode.REST_START_TIME_CANNOT_BE_EMPTY);
            }
            if (coWorkTime.getStartRestTime().before(coWorkTime.getStartWorkTime())) {
                return BaseResult.ofFail(CoErrorCode.REST_START_TIME_CANNOT_BE_EARLIER_THAN_THE_WORK_END_TIME);
            }
            if (Objects.isNull(coWorkTime.getEndRestTime())) {
                return BaseResult.ofFail(CoErrorCode.REST_END_TIME_CANNOT_BE_EMPTY);
            }
            if (coWorkTime.getEndRestTime().after(coWorkTime.getEndWorkTime())) {
                return BaseResult.ofFail(CoErrorCode.REST_END_TIME_CANNOT_BE_LATER_THAN_THE_WORK_END_TIME);
            }
            if (coWorkTime.getStartRestTime().after(coWorkTime.getEndRestTime())) {
                return BaseResult.ofFail(CoErrorCode.REST_START_TIME_CANNOT_BE_LATER_THAN_THE_REST_END_TIME);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 新建组织时初始化的数据
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    @ReflectionMethod
    public void initData(Long tenantId, Long orgId) {
        CoWorkTime coWorkTime = new CoWorkTime();
        coWorkTime.setId(IdWorker.getId());
        coWorkTime.setStartWorkTime(DateUtil.parse("09:00:00", DatePattern.NORM_TIME_PATTERN));
        coWorkTime.setEndWorkTime(DateUtil.parse("18:00:00", DatePattern.NORM_TIME_PATTERN));
        coWorkTime.setRest(true);
        coWorkTime.setStartRestTime(DateUtil.parse("12:00:00", DatePattern.NORM_TIME_PATTERN));
        coWorkTime.setEndRestTime(DateUtil.parse("13:00:00", DatePattern.NORM_TIME_PATTERN));
        coWorkTime.setHoliday(true);
        coWorkTime.setOrgId(orgId);
        coWorkTime.setTenantId(tenantId);
        coWorkTime.setCreateBy(CommonConstants.SYSTEM_BY);
        coWorkTime.setCreateTime(new Date());
        coWorkTime.setUpdateBy(CommonConstants.SYSTEM_BY);
        coWorkTime.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        this.save(coWorkTime);
    }
}
