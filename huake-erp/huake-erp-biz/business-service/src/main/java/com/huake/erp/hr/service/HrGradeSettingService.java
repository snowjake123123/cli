package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeSettingMapper;
import com.huake.erp.hr.entity.HrGradeSetting;
import com.huake.erp.hr.enums.HrGradeScoreTypeEnum;
import com.huake.erp.hr.enums.HrGradeSettingTypeEnum;
import com.huake.erp.hr.enums.HrGradeSnapshotSourceEnum;
import com.huake.erp.hr.vo.dto.HrGradeApplicationBasisSettingDto;
import com.huake.erp.hr.vo.dto.HrGradeBasicSettingDto;
import com.huake.erp.hr.vo.dto.HrGradeReviewSettingDto;
import com.huake.erp.hr.vo.dto.HrGradeRuleSettingDto;
import com.huake.erp.hr.vo.dto.HrGradeScoreSettingDto;
import com.huake.erp.hr.vo.req.HrGradeSettingVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysOrganizationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 职级设置 服务实现类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Slf4j
@Service
public class HrGradeSettingService extends ServiceImpl<HrGradeSettingMapper, HrGradeSetting> {

    @Resource
    private SysOrganizationService sysOrganizationService;

    /**
     * 根据设置类型反序列化JSON为对应的DTO类
     *
     * @param settingType 设置类型
     * @param json        JSON字符串
     * @return DTO对象，类型不匹配返回null
     */
    private static Serializable deserializeByType(Integer settingType, String json) {
        return switch (HrGradeSettingTypeEnum.fromVal(settingType)) {
            case BASIC -> JSONUtil.toBean(json, HrGradeBasicSettingDto.class);
            case RULE -> JSONUtil.toBean(json, HrGradeRuleSettingDto.class);
            case SCORE -> JSONUtil.toBean(json, HrGradeScoreSettingDto.class);
            case REVIEW -> JSONUtil.toBean(json, HrGradeReviewSettingDto.class);
            case APPLICATION_BASIS -> JSONUtil.toBean(json, HrGradeApplicationBasisSettingDto.class);
            default -> null;
        };
    }

    /**
     * 查询当前组织的职级设置
     *
     * @return 职级设置VO（含基础设置、评估周期、评委设置、评估参数、申请依据）
     */
    public BaseResult<HrGradeSettingVo> get() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<HrGradeSetting> settings = baseMapper.selectList(
                Wrappers.<HrGradeSetting>lambdaQuery()
                        .eq(HrGradeSetting::getOrgId, user.getOrgId()));

        HrGradeSettingVo respVo = new HrGradeSettingVo();
        if (settings != null) {
            for (HrGradeSetting setting : settings) {
                parseSetting(setting, respVo);
            }
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 根据设置类型和组织ID查询设置DTO（泛型版本）
     *
     * @param settingType 设置类型（对应HrGradeSettingTypeEnum的val）
     * @param orgId       组织ID
     * @return 设置DTO对象，未找到返回null
     */
    @SuppressWarnings("unchecked")
    public <T> T getSettingDtoByTypeAndOrgId(Integer settingType, Long orgId) {
        HrGradeSetting setting = baseMapper.selectOne(
                Wrappers.<HrGradeSetting>lambdaQuery()
                        .eq(HrGradeSetting::getSettingType, settingType)
                        .eq(HrGradeSetting::getOrgId, orgId)
                        .last("LIMIT 1"));
        if (setting == null || setting.getSettingJson() == null) {
            return null;
        }
        try {
            return (T) deserializeByType(settingType, setting.getSettingJson());
        } catch (Exception e) {
            log.error("解析职级设置JSON失败, type={}, json={}", settingType, setting.getSettingJson(), e);
        }
        return null;
    }

    /**
     * 保存职级设置（先删除原有设置，再批量插入新设置）
     *
     * @param saveVo 职级设置保存请求VO
     * @return 是否保存成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> save(HrGradeSettingVo saveVo) {
        validateSaveParam(saveVo);

        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();

        // 删除原有设置
        baseMapper.delete(Wrappers.<HrGradeSetting>lambdaQuery()
                .eq(HrGradeSetting::getOrgId, orgId));

        // 保存新设置
        List<HrGradeSetting> settingList = new ArrayList<>();
        addSettingIfNotNull(settingList, HrGradeSettingTypeEnum.BASIC, saveVo.getBasicSetting(), orgId, user);
        addSettingIfNotNull(settingList, HrGradeSettingTypeEnum.RULE, saveVo.getRuleSetting(), orgId, user);
        addSettingIfNotNull(settingList, HrGradeSettingTypeEnum.SCORE, saveVo.getScoreSetting(), orgId, user);
        addSettingIfNotNull(settingList, HrGradeSettingTypeEnum.REVIEW, saveVo.getReviewSetting(), orgId, user);
        addSettingIfNotNull(settingList, HrGradeSettingTypeEnum.APPLICATION_BASIS, saveVo.getApplicationBasisSetting(), orgId, user);

        if (!settingList.isEmpty()) {
            this.saveBatch(settingList);
        }
        return BaseResult.ofSuccess(true);
    }

    /**
     * 校验保存参数
     */
    private void validateSaveParam(HrGradeSettingVo saveVo) {
        // 1. 基础设置校验
        if (saveVo.getBasicSetting() != null) {
            HrGradeBasicSettingDto basic = saveVo.getBasicSetting();
            if (basic.getScoreType() == null) {
                throw new ServiceException(HrErrorCode.HR_GRADE_SETTING_SCORE_TYPE_REQUIRED);
            }
            if (HrGradeScoreTypeEnum.CUSTOM.getVal().equals(basic.getScoreType())) {
                if (basic.getCustomTotalScore() == null) {
                    throw new ServiceException(HrErrorCode.HR_GRADE_SETTING_CUSTOM_TOTAL_SCORE_INVALID);
                }
            }
            if (basic.getPassLine() == null) {
                throw new ServiceException(HrErrorCode.HR_GRADE_SETTING_PASS_LINE_INVALID);
            }
            BigDecimal maxScore = HrGradeScoreTypeEnum.FIVE_POINT.getVal().equals(basic.getScoreType())
                    ? BigDecimal.valueOf(5) : basic.getCustomTotalScore();
            if (basic.getPassLine().compareTo(BigDecimal.ZERO) < 0
                    || basic.getPassLine().compareTo(maxScore) > 0) {
                throw new ServiceException(HrErrorCode.HR_GRADE_SETTING_PASS_LINE_INVALID);
            }
        }

        // 2. 评估周期校验
        if (saveVo.getRuleSetting() != null) {
            HrGradeRuleSettingDto rule = saveVo.getRuleSetting();
            if (rule.getSelectedCycle() != null) {
                if (rule.getRequireAdjust() != null
                        && !rule.getRequireAdjust().equals(1)
                        && !rule.getRequireAdjust().equals(2)) {
                    throw new ServiceException(HrErrorCode.HR_GRADE_SETTING_CYCLE_CONFLICT);
                }
                if (rule.getRequireAdjust() != null && rule.getRequireAdjust().equals(1)) {
                    if (rule.getWindowDays() == null || rule.getWindowDays() <= 0) {
                        throw new ServiceException(HrErrorCode.HR_GRADE_SETTING_CYCLE_CONFLICT);
                    }
                }
            }
        }

        // 3. 评委设置校验
        if (saveVo.getScoreSetting() != null) {
            if (CollUtil.isEmpty(saveVo.getScoreSetting().getResponsibleIds())
                    || CollUtil.isEmpty(saveVo.getScoreSetting().getCommitteeIds())) {
                throw new ServiceException(HrErrorCode.HR_GRADE_SETTING_COMMITTEE_REQUIRED);
            }
        }

        // 4. 申请依据校验
        if (saveVo.getApplicationBasisSetting() != null) {
            HrGradeApplicationBasisSettingDto basis = saveVo.getApplicationBasisSetting();
            if (basis.getApplicationBasis() == null
                    || (!basis.getApplicationBasis().equals(HrGradeSnapshotSourceEnum.UNIVERSAL.getVal())
                    && !basis.getApplicationBasis().equals(HrGradeSnapshotSourceEnum.POST.getVal()))) {
                throw new ServiceException(HrErrorCode.HR_GRADE_SETTING_APPLICATION_BASIS_INVALID);
            }
        }
    }

    /**
     * 解析设置记录到响应VO
     */
    private void parseSetting(HrGradeSetting setting, HrGradeSettingVo respVo) {
        try {
            Integer type = setting.getSettingType();
            String json = setting.getSettingJson();
            if (type == null || json == null) {
                return;
            }
            switch (HrGradeSettingTypeEnum.fromVal(type)) {
                case BASIC -> respVo.setBasicSetting(JSONUtil.toBean(json, HrGradeBasicSettingDto.class));
                case RULE -> respVo.setRuleSetting(JSONUtil.toBean(json, HrGradeRuleSettingDto.class));
                case SCORE -> respVo.setScoreSetting(JSONUtil.toBean(json, HrGradeScoreSettingDto.class));
                case REVIEW -> respVo.setReviewSetting(JSONUtil.toBean(json, HrGradeReviewSettingDto.class));
                case APPLICATION_BASIS ->
                        respVo.setApplicationBasisSetting(JSONUtil.toBean(json, HrGradeApplicationBasisSettingDto.class));
                default -> {
                }
            }
        } catch (Exception e) {
            log.error("解析职级设置JSON失败, type={}, json={}", setting.getSettingType(), setting.getSettingJson(), e);
        }
    }

    /**
     * DTO对象非空时序列化并加入设置列表
     */
    private void addSettingIfNotNull(List<HrGradeSetting> settingList, HrGradeSettingTypeEnum typeEnum,
                                     Serializable dto, Long orgId, SecurityUserInfo user) {
        if (dto != null) {
            String json = JSONUtil.toJsonStr(dto);
            settingList.add(createSetting(typeEnum.getVal(), json, orgId, user));
        }
    }

    private HrGradeSetting createSetting(Integer type, String json, Long orgId, SecurityUserInfo user) {
        HrGradeSetting setting = new HrGradeSetting();
        setting.setId(IdWorker.getId());
        setting.setSettingType(type);
        setting.setSettingJson(json);
        setting.setOrgId(orgId);
        setting.setTenantId(user.getTenantId());
        setting.setCreateBy(SecurityUtil.getCurrentUserId());
        setting.setCreateTime(new Date());
        setting.setUpdateBy(SecurityUtil.getCurrentUserId());
        setting.setUpdateTime(new Date());
        return setting;
    }

    /**
     * 预置职级设置数据
     * 为每个没有设置的组织预置基础设置、评估参数、申请依据
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> initPresetSettings() {
        // 1. 获取所有组织
        List<SysOrganization> allOrgs = sysOrganizationService.getAllOrganization();
        if (CollUtil.isEmpty(allOrgs)) {
            return BaseResult.ofSuccess(true);
        }

        // 2. 定义预置配置
        // 基础设置：5分制，合格线3.75
        String basicJson = "{\"passLine\": 3.75, \"scoreType\": 1}";
        // 评估参数：评委互看+员工可见评分明细
        String reviewJson = "{\"enabledParams\": [1, 2]}";
        // 申请依据：岗位标准
        String basisJson = "{\"applicationBasis\": 2}";

        // 3. 遍历组织
        for (SysOrganization org : allOrgs) {
            // 检查是否已有设置，有则跳过
            long count = count(Wrappers.<HrGradeSetting>lambdaQuery()
                    .eq(HrGradeSetting::getOrgId, org.getOrgId()));
            if (count > 0) {
                continue;
            }

            // 4. 批量插入预置数据
            List<HrGradeSetting> settings = new ArrayList<>();
            Date now = new Date();

            // 基础设置 (type=1)
            HrGradeSetting basicSetting = new HrGradeSetting();
            basicSetting.setId(IdWorker.getId());
            basicSetting.setSettingType(HrGradeSettingTypeEnum.BASIC.getVal());
            basicSetting.setSettingJson(basicJson);
            basicSetting.setOrgId(org.getOrgId());
            basicSetting.setTenantId(org.getTenantId());
            basicSetting.setCreateBy(-1L);
            basicSetting.setCreateTime(now);
            basicSetting.setUpdateBy(-1L);
            basicSetting.setUpdateTime(now);
            settings.add(basicSetting);

            // 评估参数 (type=4)
            HrGradeSetting reviewSetting = new HrGradeSetting();
            reviewSetting.setId(IdWorker.getId());
            reviewSetting.setSettingType(HrGradeSettingTypeEnum.REVIEW.getVal());
            reviewSetting.setSettingJson(reviewJson);
            reviewSetting.setOrgId(org.getOrgId());
            reviewSetting.setTenantId(org.getTenantId());
            reviewSetting.setCreateBy(-1L);
            reviewSetting.setCreateTime(now);
            reviewSetting.setUpdateBy(-1L);
            reviewSetting.setUpdateTime(now);
            settings.add(reviewSetting);

            // 申请依据 (type=5)
            HrGradeSetting basisSetting = new HrGradeSetting();
            basisSetting.setId(IdWorker.getId());
            basisSetting.setSettingType(HrGradeSettingTypeEnum.APPLICATION_BASIS.getVal());
            basisSetting.setSettingJson(basisJson);
            basisSetting.setOrgId(org.getOrgId());
            basisSetting.setTenantId(org.getTenantId());
            basisSetting.setCreateBy(-1L);
            basisSetting.setCreateTime(now);
            basisSetting.setUpdateBy(-1L);
            basisSetting.setUpdateTime(now);
            settings.add(basisSetting);

            saveBatch(settings);
            log.info("已为组织 {} 预置职级设置数据", org.getOrgId());
        }
        return BaseResult.ofSuccess(true);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> initSettings(Long tenantId, Long orgId) {
        // 2. 定义预置配置
        // 基础设置：5分制，合格线3.75
        String basicJson = "{\"passLine\": 3.75, \"scoreType\": 1}";
        // 评估参数：评委互看+员工可见评分明细
        String reviewJson = "{\"enabledParams\": [1, 2]}";
        // 申请依据：岗位标准
        String basisJson = "{\"applicationBasis\": 2}";

        // 4. 批量插入预置数据
        List<HrGradeSetting> settings = new ArrayList<>();
        Date now = new Date();

        // 基础设置 (type=1)
        HrGradeSetting basicSetting = new HrGradeSetting();
        basicSetting.setId(IdWorker.getId());
        basicSetting.setSettingType(HrGradeSettingTypeEnum.BASIC.getVal());
        basicSetting.setSettingJson(basicJson);
        basicSetting.setOrgId(orgId);
        basicSetting.setTenantId(tenantId);
        basicSetting.setCreateBy(-1L);
        basicSetting.setCreateTime(now);
        basicSetting.setUpdateBy(-1L);
        basicSetting.setUpdateTime(now);
        settings.add(basicSetting);

        // 评估参数 (type=4)
        HrGradeSetting reviewSetting = new HrGradeSetting();
        reviewSetting.setId(IdWorker.getId());
        reviewSetting.setSettingType(HrGradeSettingTypeEnum.REVIEW.getVal());
        reviewSetting.setSettingJson(reviewJson);
        reviewSetting.setOrgId(orgId);
        reviewSetting.setTenantId(tenantId);
        reviewSetting.setCreateBy(-1L);
        reviewSetting.setCreateTime(now);
        reviewSetting.setUpdateBy(-1L);
        reviewSetting.setUpdateTime(now);
        settings.add(reviewSetting);

        // 申请依据 (type=5)
        HrGradeSetting basisSetting = new HrGradeSetting();
        basisSetting.setId(IdWorker.getId());
        basisSetting.setSettingType(HrGradeSettingTypeEnum.APPLICATION_BASIS.getVal());
        basisSetting.setSettingJson(basisJson);
        basisSetting.setOrgId(orgId);
        basisSetting.setTenantId(tenantId);
        basisSetting.setCreateBy(-1L);
        basisSetting.setCreateTime(now);
        basisSetting.setUpdateBy(-1L);
        basisSetting.setUpdateTime(now);
        settings.add(basisSetting);

        saveBatch(settings);
        return BaseResult.ofSuccess();
    }
}
