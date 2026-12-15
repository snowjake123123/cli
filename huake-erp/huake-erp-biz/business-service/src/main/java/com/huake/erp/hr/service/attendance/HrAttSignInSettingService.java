package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttSignInSettingMapper;
import com.huake.erp.hr.entity.attendance.HrAttSignInSetting;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInSettingSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInSettingRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 行政考勤-工作签到设置服务（单行 CAS 更新：GET 无记录返回空数据，首存 INSERT，后续按 version_no 条件更新）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Service
public class HrAttSignInSettingService extends ServiceImpl<HrAttSignInSettingMapper, HrAttSignInSetting> {

    /**
     * 拜访地点偏差阈值下限（米）
     */
    private static final int LOCATION_DEVIATION_MIN = 50;
    /**
     * 拜访地点偏差阈值上限（米）
     */
    private static final int LOCATION_DEVIATION_MAX = 5000;
    /**
     * 签退时限下限（小时）
     */
    private static final int SIGN_OUT_LIMIT_MIN = 1;
    /**
     * 签退时限上限（小时）
     */
    private static final int SIGN_OUT_LIMIT_MAX = 24;
    /**
     * 持续时长下限（分钟）
     */
    private static final int DURATION_LIMIT_MIN = 1;
    /**
     * 持续时长上限（分钟）
     */
    private static final int DURATION_LIMIT_MAX = 1440;
    /**
     * 拜访地点偏差阈值默认值（米）
     */
    private static final int DEFAULT_LOCATION_DEVIATION_METERS = 500;
    /**
     * 签到签退偏差阈值默认值（米）
     */
    private static final int DEFAULT_SIGN_DEVIATION_METERS = 500;
    /**
     * 签退时限默认值（小时）
     */
    private static final int DEFAULT_SIGN_OUT_LIMIT_HOURS = 8;
    /**
     * 持续时长默认值（分钟）
     */
    private static final int DEFAULT_DURATION_LIMIT_MINUTES = 30;

    @Resource
    private HrAttSignInPermissionService signInPermissionService;

    /**
     * 查询签到设置（无记录时返回空数据，默认值由前端按 PRD §3.3.1 展示）。
     *
     * @return 签到设置响应
     */
    public BaseResult<HrAttSignInSettingRespVo> getSetting() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttSignInSetting current = baseMapper.selectCurrentByOrg(user.getOrgId());
        if (current != null) {
            HrAttSignInSettingRespVo respVo = new HrAttSignInSettingRespVo();
            BeanUtil.copyProperties(current, respVo);
            return BaseResult.ofSuccess(respVo);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 保存签到设置（首次初始化或按版本号 CAS 就地更新）。
     *
     * @param reqVo 保存请求
     * @return 设置行ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(HrAttSignInSettingSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        signInPermissionService.checkSettingMaintain();
        Long orgId = user.getOrgId();
        Date now = new Date();
        validateFields(reqVo);

        HrAttSignInSetting current = baseMapper.selectCurrentByOrg(orgId);
        if (current == null) {
            // 首次初始化：组织无记录时插入首版，后端生成 ID；组织级唯一由数据库约束兜底。
            Long id = IdWorker.getId();
            HrAttSignInSetting setting = new HrAttSignInSetting();
            BeanUtil.copyProperties(reqVo, setting);
            setting.setId(id);
            setting.setVersionNo(NumberConstants.INTEGER_ONE);
            setting.setCreateBy(user.getUserId());
            setting.setCreateTime(now);
            setting.setUpdateBy(user.getUserId());
            setting.setUpdateTime(now);
            setting.setOrgId(orgId);
            setting.setTenantId(user.getTenantId());
            try {
                baseMapper.insert(setting);
            } catch (DuplicateKeyException e) {
                // 并发首存由唯一索引兜底，后到者按版本冲突处理。
                throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_VERSION_CONFLICT);
            }
            return BaseResult.ofSuccess(setting.getId());
        }

        if (!orgId.equals(current.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_VERSION_CONFLICT);
        }
        // 版本号 CAS：打开页面时的版本号必填，仅当仍为当前值时允许保存（并发后到者此处失败）
        if (reqVo.getVersionNo() == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Integer locationDeviationMeters = effectiveThreshold(reqVo.getLocationDeviationFlag(),
                reqVo.getLocationDeviationMeters(), current.getLocationDeviationMeters(),
                DEFAULT_LOCATION_DEVIATION_METERS);
        Integer signDeviationMeters = effectiveThreshold(reqVo.getSignDeviationFlag(),
                reqVo.getSignDeviationMeters(), current.getSignDeviationMeters(),
                DEFAULT_SIGN_DEVIATION_METERS);
        Integer signOutLimitHours = effectiveThreshold(reqVo.getSignOutLimitFlag(),
                reqVo.getSignOutLimitHours(), current.getSignOutLimitHours(),
                DEFAULT_SIGN_OUT_LIMIT_HOURS);
        Integer durationLimitMinutes = effectiveThreshold(reqVo.getDurationLimitFlag(),
                reqVo.getDurationLimitMinutes(), current.getDurationLimitMinutes(),
                DEFAULT_DURATION_LIMIT_MINUTES);
        int updatedRows = baseMapper.update(null, new LambdaUpdateWrapper<HrAttSignInSetting>()
                .eq(HrAttSignInSetting::getId, current.getId())
                .eq(HrAttSignInSetting::getVersionNo, reqVo.getVersionNo())
                .set(HrAttSignInSetting::getLocationDeviationFlag, reqVo.getLocationDeviationFlag())
                .set(HrAttSignInSetting::getLocationDeviationMeters, locationDeviationMeters)
                .set(HrAttSignInSetting::getSignDeviationFlag, reqVo.getSignDeviationFlag())
                .set(HrAttSignInSetting::getSignDeviationMeters, signDeviationMeters)
                .set(HrAttSignInSetting::getSignOutLimitFlag, reqVo.getSignOutLimitFlag())
                .set(HrAttSignInSetting::getSignOutLimitHours, signOutLimitHours)
                .set(HrAttSignInSetting::getDurationLimitFlag, reqVo.getDurationLimitFlag())
                .set(HrAttSignInSetting::getDurationLimitMinutes, durationLimitMinutes)
                .set(HrAttSignInSetting::getRequireObjectFlag, reqVo.getRequireObjectFlag())
                .set(HrAttSignInSetting::getRequireImageFlag, reqVo.getRequireImageFlag())
                .set(HrAttSignInSetting::getImageUploadType, reqVo.getImageUploadType())
                .set(HrAttSignInSetting::getImageUploadTiming, reqVo.getImageUploadTiming())
                .set(HrAttSignInSetting::getRequireFollowUpFlag, reqVo.getRequireFollowUpFlag())
                .set(HrAttSignInSetting::getRemark, reqVo.getRemark())
                .set(HrAttSignInSetting::getVersionNo, current.getVersionNo() + 1)
                .set(HrAttSignInSetting::getUpdateBy, user.getUserId())
                .set(HrAttSignInSetting::getUpdateTime, now));
        if (updatedRows == 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_VERSION_CONFLICT);
        }
        return BaseResult.ofSuccess(current.getId());
    }

    /**
     * 跨字段校验：开启偏离量/时限校验时对应阈值必填且在范围内；remark 不超校验。
     *
     * @param reqVo 保存请求
     */
    private void validateFields(HrAttSignInSettingSaveReqVo reqVo) {
        validateEnumFields(reqVo);
        // 拜访地点偏差：开启 → 偏离量必填且在 50~5000
        if (NumberConstants.INTEGER_ONE.equals(reqVo.getLocationDeviationFlag())
                && (reqVo.getLocationDeviationMeters() == null
                || reqVo.getLocationDeviationMeters() < LOCATION_DEVIATION_MIN
                || reqVo.getLocationDeviationMeters() > LOCATION_DEVIATION_MAX)) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_THRESHOLD_REQUIRED);
        }
        // 签到签退偏差：同上
        if (NumberConstants.INTEGER_ONE.equals(reqVo.getSignDeviationFlag())
                && (reqVo.getSignDeviationMeters() == null
                || reqVo.getSignDeviationMeters() < LOCATION_DEVIATION_MIN
                || reqVo.getSignDeviationMeters() > LOCATION_DEVIATION_MAX)) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_THRESHOLD_REQUIRED);
        }
        // 签退时限：开启 → 时限必填且在 1~24
        if (NumberConstants.INTEGER_ONE.equals(reqVo.getSignOutLimitFlag())
                && (reqVo.getSignOutLimitHours() == null
                || reqVo.getSignOutLimitHours() < SIGN_OUT_LIMIT_MIN
                || reqVo.getSignOutLimitHours() > SIGN_OUT_LIMIT_MAX)) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_THRESHOLD_REQUIRED);
        }
        // 持续时长：开启 → 分钟数必填且在 1~1440
        if (NumberConstants.INTEGER_ONE.equals(reqVo.getDurationLimitFlag())
                && (reqVo.getDurationLimitMinutes() == null
                || reqVo.getDurationLimitMinutes() < DURATION_LIMIT_MIN
                || reqVo.getDurationLimitMinutes() > DURATION_LIMIT_MAX)) {
            throw new ServiceException(HrErrorCode.HR_ATT_SIGN_IN_SETTING_THRESHOLD_REQUIRED);
        }
    }

    /**
     * 校验开关和图片上传枚举值域，避免非法编码落库。
     *
     * @param reqVo 保存请求
     */
    private void validateEnumFields(HrAttSignInSettingSaveReqVo reqVo) {
        requireFlag(reqVo.getLocationDeviationFlag());
        requireFlag(reqVo.getSignDeviationFlag());
        requireFlag(reqVo.getSignOutLimitFlag());
        requireFlag(reqVo.getDurationLimitFlag());
        requireFlag(reqVo.getRequireObjectFlag());
        requireFlag(reqVo.getRequireImageFlag());
        requireFlag(reqVo.getRequireFollowUpFlag());
        requireRange(reqVo.getImageUploadType(), 1, 2);
        requireRange(reqVo.getImageUploadTiming(), 1, 3);
    }

    /**
     * 校验 0/1 开关。
     *
     * @param value 开关值
     */
    private void requireFlag(Integer value) {
        requireRange(value, 0, 1);
    }

    /**
     * 校验整数枚举值域。
     *
     * @param value 枚举值
     * @param min   最小值
     * @param max   最大值
     */
    private void requireRange(Integer value, int min, int max) {
        if (value == null || value < min || value > max) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    /**
     * 关闭开关时沿用原非空阈值；首次保存无原值时使用请求值或默认值。
     *
     * @param flag         开关值
     * @param requested    请求阈值
     * @param current      当前阈值
     * @param defaultValue 默认阈值
     * @return 落库阈值
     */
    private Integer effectiveThreshold(Integer flag, Integer requested, Integer current, int defaultValue) {
        if (NumberConstants.INTEGER_ONE.equals(flag)) {
            return requested;
        }
        if (current != null) {
            return current;
        }
        return requested != null ? requested : defaultValue;
    }
}
