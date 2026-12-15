package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeLevelMapper;
import com.huake.erp.hr.entity.HrGradeChannel;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.HrGradeLevelPost;
import com.huake.erp.hr.entity.HrGradePostStandard;
import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.entity.HrGradeStandardDimensionLib;
import com.huake.erp.hr.entity.HrGradeStandardItemLib;
import com.huake.erp.hr.entity.HrOperationRecord;
import com.huake.erp.hr.enums.HrGradeSettingTypeEnum;
import com.huake.erp.hr.enums.HrGradeSnapshotSourceEnum;
import com.huake.erp.hr.enums.HrLevelRankEnum;
import com.huake.erp.hr.vo.dto.HrGradeApplicationBasisSettingDto;
import com.huake.erp.hr.vo.req.HrEnableOrDisableReqVo;
import com.huake.erp.hr.vo.req.HrGradeLevelCheckNameVo;
import com.huake.erp.hr.vo.req.HrGradeLevelEditVo;
import com.huake.erp.hr.vo.req.HrGradeLevelListReqVo;
import com.huake.erp.hr.vo.req.HrGradeLevelModifyFieldVo;
import com.huake.erp.hr.vo.req.HrGradeLevelReqVo;
import com.huake.erp.hr.vo.req.HrGradeLevelSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveLevelVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelLibRespVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelPostRespVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelRespVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.HrOperationLog;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.HrModuleTypeEnum;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class HrGradeLevelService extends ServiceImpl<HrGradeLevelMapper, HrGradeLevel> {

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private HrGradeLevelPostService hrGradeLevelPostService;
    @Resource
    private HrGradeChannelService hrGradeChannelService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private HrOperationRecordService hrOperationRecordService;
    @Resource
    private SysPostService sysPostService;
    @Resource
    private HrGradeStandardItemLibService hrGradeStandardItemLibService;
    @Resource
    private HrGradeStandardDimensionLibService hrGradeStandardDimensionLibService;
    @Resource
    private HrGradeStandardService hrGradeStandardService;
    @Resource
    private HrGradePostStandardService hrGradePostStandardService;
    @Resource
    private HrGradeSettingService hrGradeSettingService;

    /**
     * 获取职级分页列表
     *
     * @param reqVo
     * @return {@link BaseResult }<{@link Page }<{@link HrGradeLevelRespVo }>>
     */
    public BaseResult<Page<HrGradeLevelRespVo>> getPage(HrGradeLevelReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        reqVo.setOrgId(orgId);
        Page<HrGradeLevelRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrGradeLevelRespVo> resultPage = baseMapper.getPage(page, reqVo);
        List<HrGradeLevelRespVo> records = resultPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> ids = records.stream().map(HrGradeLevelRespVo::getId).collect(Collectors.toList());
            // 适用岗位查询
            List<HrGradeLevelPostRespVo> hrGradeLevelPosts = hrGradeLevelPostService.selectPostsByLevelId(ids);
            Map<Long, List<HrGradeLevelPostRespVo>> hrGradeLevelPostMap = new HashMap<>();
            if (CollUtil.isNotEmpty(hrGradeLevelPosts)) {
                hrGradeLevelPostMap = hrGradeLevelPosts.stream().collect(Collectors.groupingBy(HrGradeLevelPostRespVo::getLevelId));
            }
            for (HrGradeLevelRespVo record : records) {
                if (hrGradeLevelPostMap.containsKey(record.getId())) {
                    List<HrGradeLevelPostRespVo> postRespVos = hrGradeLevelPostMap.get(record.getId());
                    record.setPostCount(CollUtil.size(postRespVos));
                    record.setApplicablePost(postRespVos.stream().map(HrGradeLevelPostRespVo::getPostName).collect(Collectors.joining(",")));
                }
            }
        }
        return BaseResult.ofSuccess(resultPage);
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(HrGradeLevelReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        reqVo.setOrgId(orgId);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelCreateBy(page, reqVo));
    }

    public BaseResult<List<HrGradeLevelRespVo>> getList(HrGradeLevelListReqVo reqVo) {
        List<HrGradeLevelRespVo> list = baseMapper.getList(reqVo);
        return BaseResult.ofSuccess(list);
    }

    public void syncChannelMark(Long channelId, String newMark) {
        baseMapper.updateChannelMark(channelId, newMark);
    }

    public BaseResult<HrGradeLevelDetailRespVo> detail(Long id) {
        HrGradeLevel entity = baseMapper.selectById(id);
        // 数据属于其它组织时按无数据处理，避免用其它组织的编号查看职级
        if (entity == null
                || !Objects.equals(entity.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        HrGradeLevelDetailRespVo detailVo = new HrGradeLevelDetailRespVo();
        BeanUtil.copyProperties(entity, detailVo);

        // 适用岗位
        List<HrGradeLevelPostRespVo> postRespVos = hrGradeLevelPostService.selectPostsByLevelId(Collections.singletonList(id));
        if (CollUtil.isNotEmpty(postRespVos)) {
            detailVo.setPosts(postRespVos);
        }
        // 通道名称
        HrGradeChannel gradeChannel = hrGradeChannelService.getById(entity.getChannelId());
        if (Objects.nonNull(gradeChannel)) {
            detailVo.setChannelName(gradeChannel.getChannelName());
            detailVo.setChannelEnable(gradeChannel.getEnable());
        }
        // 创建人名称
        if (entity.getCreateBy().equals(CommonConstants.SYSTEM_CREATE_BY)) {
            detailVo.setCreateName("系统创建");
        } else {
            SysUser sysUser = sysUserQueryService.selectUserByUserId(entity.getCreateBy());
            if (Objects.nonNull(sysUser)) {
                detailVo.setCreateName(sysUser.getRealName());
            }
        }
        return BaseResult.ofSuccess(detailVo);
    }

    public HrGradeLevelEditVo getEditData(Long id) {
        BaseResult<HrGradeLevelDetailRespVo> detailResult = detail(id);
        if (!detailResult.isSuccess() || detailResult.getData() == null) {
            return null;
        }
        HrGradeLevelDetailRespVo detail = detailResult.getData();
        HrGradeLevelEditVo editVo = new HrGradeLevelEditVo();
        editVo.setId(detail.getId());
        editVo.setLevelCode(detail.getLevelCode());
        editVo.setLevelName(detail.getLevelName());

        if (detail.getChannelId() != null) {
            editVo.setChannelName(detail.getChannelName());
        }
        if (detail.getLevelRank() != null) {
            editVo.setLevelRankName(HrLevelRankEnum.getDescByVal(detail.getLevelRank()));
        }
        if (detail.getEnable() != null) {
            editVo.setEnableName(EnableDisableEnum.getDesc(detail.getEnable()));
        }

        if (CollUtil.isNotEmpty(detail.getPosts())) {
            editVo.setPostNames(detail.getPosts().stream()
                    .map(HrGradeLevelPostRespVo::getPostName)
                    .collect(Collectors.joining(",")));
        }
        editVo.setLevelFullMark(detail.getLevelFullMark());
        return editVo;
    }

    public BaseResult<Object> checkName(HrGradeLevelCheckNameVo checkNameVo, SecurityUserInfo user) {
        // 同通道下名称唯一
        LambdaQueryWrapper<HrGradeLevel> queryWrapper = new LambdaQueryWrapper<HrGradeLevel>()
                .eq(HrGradeLevel::getOrgId, user.getOrgId())
                .eq(HrGradeLevel::getChannelId, checkNameVo.getChannelId())
                .eq(HrGradeLevel::getLevelName, checkNameVo.getLevelName())
                .eq(HrGradeLevel::getDeleteFlag, 0);
        if (!BizCommonCheckUtils.isNewOrder(checkNameVo.getId())) {
            queryWrapper.ne(HrGradeLevel::getId, checkNameVo.getId());
        }
        long existName = count(queryWrapper);
        if (existName > 0) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_LEVEL_NAME_EXISTS);
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> checkChannelStatus(Long channelId) {
        // 同通道下名称唯一
        HrGradeChannel gradeChannel = hrGradeChannelService.getById(channelId);
        if (Objects.isNull(gradeChannel)) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_NOT_EXIST);
        }
        if (gradeChannel.getEnable().equals(EnableDisableEnum.DISABLE.getValue())) {
            return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_CHANNEL_DISABLED, gradeChannel.getChannelName());
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    @HrOperationLog(operateType = OperateTypeEnum.ADD, moduleType = HrModuleTypeEnum.LEVEL)
    public BaseResult<Object> add(HrGradeLevelSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();

        // 验证 markNum 范围
        if (saveVo.getMarkNum() != null && (saveVo.getMarkNum() < 0 || saveVo.getMarkNum() > 100)) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_LEVEL_MARK_NUM_INVALID);
        }
        BaseResult<Object> checkChannelStatusResult = checkChannelStatus(saveVo.getChannelId());
        if (!checkChannelStatusResult.isSuccess()) {
            return checkChannelStatusResult;
        }
        HrGradeLevelCheckNameVo checkNameVo = new HrGradeLevelCheckNameVo();
        checkNameVo.setId(saveVo.getId());
        checkNameVo.setLevelName(saveVo.getLevelName());
        checkNameVo.setChannelId(saveVo.getChannelId());
        BaseResult<Object> checkNameResult = checkName(checkNameVo, user);
        if (!checkNameResult.isSuccess()) {
            return checkNameResult;
        }
        // 同通道下代码+数字唯一
        if (StrUtil.isNotBlank(saveVo.getLevelMark()) && saveVo.getMarkNum() != null) {
            long existCode = count(new LambdaQueryWrapper<HrGradeLevel>()
                    .eq(HrGradeLevel::getOrgId, orgId)
                    .eq(HrGradeLevel::getChannelId, saveVo.getChannelId())
                    .eq(HrGradeLevel::getLevelMark, saveVo.getLevelMark())
                    .eq(HrGradeLevel::getMarkNum, saveVo.getMarkNum())
                    .eq(HrGradeLevel::getDeleteFlag, 0));
            if (existCode > 0) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_LEVEL_MARK_EXISTS);
            }
        }

        HrGradeLevel entity = new HrGradeLevel();
        entity.setId(IdWorker.getId());
        entity.setLevelCode(saveVo.getLevelCode());
        entity.setLevelName(saveVo.getLevelName());
        entity.setLevelMark(saveVo.getLevelMark());
        entity.setMarkNum(saveVo.getMarkNum());
        if (StrUtil.isNotBlank(saveVo.getLevelMark()) && saveVo.getMarkNum() != null) {
            entity.setLevelFullMark(saveVo.getLevelMark() + saveVo.getMarkNum());
        }
        entity.setChannelId(saveVo.getChannelId());
        entity.setLevelRank(saveVo.getLevelRank());
        entity.setEnable(saveVo.getEnable() != null ? saveVo.getEnable() : 0);
        entity.setOrgId(orgId);
        entity.setTenantId(user.getTenantId());
        entity.setCreateBy(user.getUserId());
        entity.setCreateTime(new Date());
        entity.setUpdateBy(user.getUserId());
        entity.setUpdateTime(new Date());

        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.GRADE_LEVEL, BizSourceBillTypeEnum.GRADE_LEVEL,
                entity.getId(), entity.getLevelCode(), entity.getOrgId(), entity.getTenantId());
        entity.setLevelCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        saveVo.setLevelCode(entity.getLevelCode());

        super.save(entity);

        // 绑定适用岗位
        if (CollUtil.isNotEmpty(saveVo.getPostIds())) {
            hrGradeLevelPostService.bindPostToLevel(entity.getId(), saveVo.getPostIds());
        }

        return BaseResult.ofSuccess(entity.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    @HrOperationLog(operateType = OperateTypeEnum.EDIT, moduleType = HrModuleTypeEnum.LEVEL,
            beanClass = HrGradeLevelService.class, method = "getEditData")
    public BaseResult<Object> edit(HrGradeLevelSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();

        HrGradeLevel dbEntity = super.getById(saveVo.getId());
        if (dbEntity == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        BaseResult<Object> checkChannelStatusResult = checkChannelStatus(saveVo.getChannelId());
        if (!checkChannelStatusResult.isSuccess()) {
            return checkChannelStatusResult;
        }

        // 验证 markNum 范围
        if (saveVo.getMarkNum() != null && (saveVo.getMarkNum() < 0 || saveVo.getMarkNum() > 100)) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_LEVEL_MARK_NUM_INVALID);
        }

        // 同通道下名称唯一
        HrGradeLevelCheckNameVo checkNameVo = new HrGradeLevelCheckNameVo();
        checkNameVo.setId(saveVo.getId());
        checkNameVo.setLevelName(saveVo.getLevelName());
        checkNameVo.setChannelId(saveVo.getChannelId());
        BaseResult<Object> checkNameResult = checkName(checkNameVo, user);
        if (!checkNameResult.isSuccess()) {
            return checkNameResult;
        }

        // 同通道下代码+数字唯一
        if (StrUtil.isNotBlank(saveVo.getLevelMark()) && saveVo.getMarkNum() != null) {
            long existCode = count(new LambdaQueryWrapper<HrGradeLevel>()
                    .eq(HrGradeLevel::getOrgId, orgId)
                    .eq(HrGradeLevel::getChannelId, saveVo.getChannelId())
                    .eq(HrGradeLevel::getLevelMark, saveVo.getLevelMark())
                    .eq(HrGradeLevel::getMarkNum, saveVo.getMarkNum())
                    .eq(HrGradeLevel::getDeleteFlag, 0)
                    .ne(HrGradeLevel::getId, saveVo.getId()));
            if (existCode > 0) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_LEVEL_MARK_EXISTS);
            }
        }

        dbEntity.setLevelName(saveVo.getLevelName());
        dbEntity.setLevelMark(saveVo.getLevelMark());
        dbEntity.setMarkNum(saveVo.getMarkNum());
        if (StrUtil.isNotBlank(saveVo.getLevelMark()) && saveVo.getMarkNum() != null) {
            dbEntity.setLevelFullMark(saveVo.getLevelMark() + saveVo.getMarkNum());
        } else {
            dbEntity.setLevelFullMark(null);
        }
        dbEntity.setChannelId(saveVo.getChannelId());
        dbEntity.setLevelRank(saveVo.getLevelRank());
        if (saveVo.getEnable() != null) {
            dbEntity.setEnable(saveVo.getEnable());
        }
        dbEntity.setUpdateBy(user.getUserId());
        dbEntity.setUpdateTime(new Date());

        super.updateById(dbEntity);

        // 同步适用岗位
        hrGradeLevelPostService.remove(new LambdaQueryWrapper<HrGradeLevelPost>()
                .eq(HrGradeLevelPost::getLevelId, dbEntity.getId())
                .eq(HrGradeLevelPost::getTenantId, user.getTenantId()));
        if (CollUtil.isNotEmpty(saveVo.getPostIds())) {
            hrGradeLevelPostService.bindPostToLevel(dbEntity.getId(), saveVo.getPostIds());
        }

        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    @HrOperationLog(operateType = OperateTypeEnum.DEL, moduleType = HrModuleTypeEnum.LEVEL, beanClass = HrGradeLevelService.class, method = "getById", codeField = "levelCode", nameField = "levelName")
    public BaseResult<Boolean> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        boolean removed = removeBatchByIds(ids);
        return BaseResult.ofSuccess(removed);
    }

    @Transactional(rollbackFor = Exception.class)
    @HrOperationLog(operateType = OperateTypeEnum.EDIT, moduleType = HrModuleTypeEnum.LEVEL,
            beanClass = HrGradeLevelService.class, method = "getEditData", codeField = "levelCode", nameField = "levelName")
    public BaseResult<Object> enableOrDisable(HrEnableOrDisableReqVo reqVo) {
        if (CollUtil.isEmpty(reqVo.getIdList()) || ObjectUtil.isNull(reqVo.getStatus())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (!EnableDisableEnum.checkValue(reqVo.getStatus())) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        if (reqVo.getStatus().equals(EnableDisableEnum.DISABLE.getValue())) {
            BaseResult<Object> result = checkDisable(reqVo);
            if (!result.isSuccess()) {
                return result;
            }
        }
        super.update(new LambdaUpdateWrapper<HrGradeLevel>()
                .set(HrGradeLevel::getEnable, reqVo.getStatus())
                .in(HrGradeLevel::getId, reqVo.getIdList()));
        return BaseResult.ofSuccess();
    }

    /**
     * 校验职级是否可以禁用（是否存在启用的通用标准或岗位标准）
     *
     * @param reqVo 职级ID
     * @return 存在启用标准则返回错误
     */
    public BaseResult<Object> checkDisable(HrEnableOrDisableReqVo reqVo) {
        if (reqVo.getStatus().equals(EnableDisableEnum.ENABLE.getValue())) {
            return BaseResult.ofSuccess();
        }
        BaseResult<Object> checkLevelRelationStandardResult = checkLevelRelationStandard(reqVo.getIdList(), true);
        if (!checkLevelRelationStandardResult.isSuccess()) {
            return checkLevelRelationStandardResult;
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> checkLevelRelationStandard(List<Long> idList, boolean enable) {
        long standardCount = hrGradeStandardService.count(Wrappers.<HrGradeStandard>lambdaQuery()
                .in(HrGradeStandard::getLevelId, idList)
                .eq(enable, HrGradeStandard::getStatus, 0)
                .eq(HrGradeStandard::getDeleteFlag, 0));
        if (standardCount > 0) {
            if (enable) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_LEVEL_HAS_ENABLED_STANDARD);
            } else {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_DRAFT_CANNOT_ENABLE);
            }
        }
        long postStandardCount = hrGradePostStandardService.count(Wrappers.<HrGradePostStandard>lambdaQuery()
                .in(HrGradePostStandard::getLevelId, idList)
                .eq(enable, HrGradePostStandard::getStatus, 0)
                .eq(HrGradePostStandard::getDeleteFlag, 0));
        if (postStandardCount > 0) {
            if (enable) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_LEVEL_HAS_ENABLED_STANDARD);
            } else {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_DRAFT_CANNOT_ENABLE);
            }
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Long> batchModifyFieldCount(HrGradeLevelReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(orgId);
        }
        if (Objects.equals(reqVo.getEditType(), NumberConstants.INTEGER_TWO)) {
            reqVo.setLevelIds(null);
        }
        List<Long> levelIds = baseMapper.selectLevelIds(reqVo);
        if (CollUtil.isEmpty(levelIds)) {
            return BaseResult.ofFail(HrErrorCode.DATA_CHANGED);
        }
        if (ObjectUtil.equals(reqVo.getEditType(), NumberConstants.INTEGER_ONE)
                && !CollUtil.isEmpty(reqVo.getLevelIds())
                && reqVo.getLevelIds().size() != levelIds.size()) {
            return BaseResult.ofFail(HrErrorCode.DATA_CHANGED);
        }
        RedisDataKeyEnum redisDataKeyEnum = RedisDataKeyEnum.HR_GRADE_LEVEL_BATCH_UPDATE;
        String key = redisDataKeyEnum.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), reqVo.getEditId());
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_GRADE_LEVEL_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(HrErrorCode.DOING_BATCH_MODIFYING);
        }
        try {
            if (RedisUtil.hasKey(key)) {
                RedisUtil.delete(key);
            }
            RedisUtil.listRightPushAll(key, levelIds);
            RedisUtil.setExpireByKey(key, redisDataKeyEnum.getExpire());
            return BaseResult.ofSuccess((long) levelIds.size());
        } catch (Exception e) {
            log.error("保存批量修改职级数据到Redis失败", e);
            return BaseResult.ofFail(CommonErrorCode.OPERATION_ERROR);
        } finally {
            RedisUtil.unlock(lockKey, 1);
        }
    }

    public List<HrGradeLevelEditVo> getEditDataBatch(List<HrGradeLevel> levels) {
        if (CollUtil.isEmpty(levels)) {
            return new ArrayList<>();
        }
        List<Long> levelIds = levels.stream().map(HrGradeLevel::getId).collect(Collectors.toList());

        List<HrGradeLevelEditVo> vos = new ArrayList<>();

        Set<Long> channelIds = levels.stream().map(HrGradeLevel::getChannelId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> channelNameMap = new HashMap<>();
        if (CollUtil.isNotEmpty(channelIds)) {
            List<HrGradeChannel> channels = hrGradeChannelService.listByIds(channelIds);
            channelNameMap = channels.stream().collect(Collectors.toMap(HrGradeChannel::getId, HrGradeChannel::getChannelName));
        }

        List<HrGradeLevelPostRespVo> allLevelPosts = hrGradeLevelPostService.selectPostsByLevelId(levelIds);
        Map<Long, String> postNamesMap = new HashMap<>();
        if (CollUtil.isNotEmpty(allLevelPosts)) {
            Map<Long, List<HrGradeLevelPostRespVo>> postGroup = allLevelPosts.stream().collect(Collectors.groupingBy(HrGradeLevelPostRespVo::getLevelId));
            for (Map.Entry<Long, List<HrGradeLevelPostRespVo>> entry : postGroup.entrySet()) {
                String names = entry.getValue().stream().map(HrGradeLevelPostRespVo::getPostName).collect(Collectors.joining(","));
                postNamesMap.put(entry.getKey(), names);
            }
        }

        for (HrGradeLevel level : levels) {
            HrGradeLevelEditVo vo = new HrGradeLevelEditVo();
            vo.setId(level.getId());
            vo.setLevelName(level.getLevelName());
            vo.setChannelName(channelNameMap.get(level.getChannelId()));
            vo.setPostNames(postNamesMap.get(level.getId()));
            vo.setLevelFullMark(level.getLevelFullMark());
            vos.add(vo);
        }
        return vos;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> modifyField(HrGradeLevelModifyFieldVo modifyFieldVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String lockKey = RedisLockKeyEnum.BATCH_MODIFY_GRADE_LEVEL_LOCK.getRealKey(user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!tryLock) {
            return BaseResult.ofFail(HrErrorCode.DOING_BATCH_MODIFYING);
        }
        RedisDataKeyEnum redisDataKeyEnum = RedisDataKeyEnum.HR_GRADE_LEVEL_BATCH_UPDATE;
        String key = redisDataKeyEnum.getRealKey(user.getTenantId(), user.getOrgId(), user.getUserId(), modifyFieldVo.getEditId());
        try {
            if (Objects.nonNull(modifyFieldVo.getChannelId())) {
                BaseResult<Object> result = checkChannelStatus(modifyFieldVo.getChannelId());
                if (!result.isSuccess()) {
                    return result;
                }
            }
            if (!RedisUtil.hasKey(key)) {
                return BaseResult.ofFail(HrErrorCode.E72409);
            }
            List<Long> levelIds = new ArrayList<>();
            List<Long> element;
            while (CollUtil.isNotEmpty(element = RedisUtil.listLeftPop(key, NumberConstants.ONE_THOUSAND))) {
                levelIds.addAll(element);
            }

            if (CollUtil.isEmpty(levelIds)) {
                return BaseResult.ofFail(HrErrorCode.E72409);
            }

            List<HrGradeLevel> levels = listByIds(levelIds);
            if (CollUtil.isEmpty(levels)) {
                return BaseResult.ofFail(HrErrorCode.E72409);
            }

            // --- 1. 获取旧数据快照 ---
            List<HrGradeLevelEditVo> oldVoList = this.getEditDataBatch(levels);
            Map<Long, HrGradeLevelEditVo> oldVoMap = oldVoList.stream().collect(Collectors.toMap(HrGradeLevelEditVo::getId, v -> v, (v1, v2) -> v1));
            // 组装旧数据的rank字典（Vo没有rank字段，直接从entities获取）
            Map<Long, Integer> oldRankMap = levels.stream().collect(Collectors.toMap(HrGradeLevel::getId, HrGradeLevel::getLevelRank));

            // --- 2. 获取新名称 ---
            String newChannelName = "";
            if (modifyFieldVo.getChannelId() != null) {
                HrGradeChannel channel = hrGradeChannelService.getById(modifyFieldVo.getChannelId());
                if (channel != null) {
                    newChannelName = channel.getChannelName();
                }
            }
            String newPostNames = modifyFieldVo.getPostNames();
            if (CollUtil.isNotEmpty(modifyFieldVo.getPostIds())) {
                List<SysPost> postList = sysPostService.listByIds(modifyFieldVo.getPostIds());
                newPostNames = CollUtil.isNotEmpty(postList) ? postList.stream().map(SysPost::getPostName).collect(Collectors.joining(",")) : "";
            } else {
                newPostNames = "";
            }

            // --- 3. 内存比对及日志生成 ---
            List<HrGradeLevel> updateLevelList = new ArrayList<>();
            List<HrOperationRecord> logList = new ArrayList<>();
            List<HrGradeLevelPost> newLevelPosts = new ArrayList<>();

            for (HrGradeLevel level : levels) {
                boolean modified = false;
                StringBuilder diff = new StringBuilder();
                HrGradeLevelEditVo oldVo = oldVoMap.getOrDefault(level.getId(), new HrGradeLevelEditVo());

                if (modifyFieldVo.getChannelId() != null) {
                    level.setChannelId(modifyFieldVo.getChannelId());
                    modified = true;
                    String oldChannel = StrUtil.isNotBlank(oldVo.getChannelName()) ? oldVo.getChannelName() : "";
                    if (!oldChannel.equals(newChannelName)) {
                        diff.append("所属通道: ").append(oldChannel).append("\u2192").append(newChannelName).append(";");
                    }
                }
                if (modifyFieldVo.getLevelRank() != null) {
                    level.setLevelRank(modifyFieldVo.getLevelRank());
                    modified = true;
                    Integer oldRank = oldRankMap.get(level.getId());
                    if (!modifyFieldVo.getLevelRank().equals(oldRank)) {
                        // 如果无法获取具体的职级层级名称，就用数字显示
                        diff.append("职级层级: ").append(oldRank == null ? "" : HrLevelRankEnum.getDescByVal(oldRank)).append("\u2192")
                                .append(HrLevelRankEnum.getDescByVal(modifyFieldVo.getLevelRank())).append(";");
                    }
                }
                if (modifyFieldVo.getPostIds() != null) {
                    String oldPosts = StrUtil.isNotBlank(oldVo.getPostNames()) ? oldVo.getPostNames() : "";
                    if (!oldPosts.equals(newPostNames)) {
                        diff.append("适用岗位: ").append(oldPosts).append("\u2192").append(newPostNames).append(";");
                    }
                    modified = true;

                    modifyFieldVo.getPostIds().forEach(postId -> {
                        HrGradeLevelPost lp = new HrGradeLevelPost();
                        lp.setLevelId(level.getId());
                        lp.setPostId(postId);
                        lp.setTenantId(user.getTenantId());
                        newLevelPosts.add(lp);
                    });
                }

                if (modified) {
                    level.setUpdateBy(user.getUserId());
                    level.setUpdateTime(new Date());
                    updateLevelList.add(level);

                    if (diff.length() > 0) {
                        HrOperationRecord record = new HrOperationRecord();
                        record.setModuleId(level.getId());
                        record.setModuleCode(level.getLevelCode());
                        record.setModuleType(HrModuleTypeEnum.LEVEL.getCode());
                        record.setOperationId(user.getUserId());
                        record.setOperationName(user.getRealName());
                        record.setTypeValue(OperateTypeEnum.EDIT.getValue());
                        record.setType(OperateTypeEnum.EDIT.getOperateType());
                        String diffStr = diff.toString();
                        if (diffStr.endsWith(";")) {
                            diffStr = diffStr.substring(0, diffStr.length() - 1);
                        }
                        record.setReason(diffStr);
                        record.setOperationTime(new Date());
                        record.setOrgId(user.getOrgId());
                        record.setTenantId(user.getTenantId());
                        record.setId(IdWorker.getId(record));
                        logList.add(record);
                    }
                }
            }

            // --- 4. 批量执行持久化 ---
            if (CollUtil.isNotEmpty(updateLevelList)) {
                this.updateBatchById(updateLevelList, 1000);
            }
            if (modifyFieldVo.getPostIds() != null) {
                hrGradeLevelPostService.remove(new LambdaQueryWrapper<HrGradeLevelPost>()
                        .in(HrGradeLevelPost::getLevelId, levelIds)
                        .eq(HrGradeLevelPost::getTenantId, user.getTenantId()));
                if (CollUtil.isNotEmpty(newLevelPosts)) {
                    hrGradeLevelPostService.saveBatch(newLevelPosts, 1000);
                }
            }
            if (CollUtil.isNotEmpty(logList)) {
                hrOperationRecordService.saveBatch(logList, 1000);
            }

        } finally {
            RedisUtil.delete(key);
            RedisUtil.unlock(lockKey, 1);
        }
        return BaseResult.ofSuccess();
    }

    public void insertBatch(List<HrGradeLevel> levelBatchList) {
        baseMapper.insertBatch(levelBatchList);
    }

    /**
     * 根据职级ID列表查询职级信息
     *
     * @param ids 职级ID列表
     * @return 职级实体列表
     */
    public List<HrGradeLevel> listLevelByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return listByIds(ids);
    }

    /**
     * 根据职级ID查询职级信息及其关联的标准库
     *
     * @param levelId 职级ID
     * @return 职级关联标准库信息
     */
    public BaseResult<HrGradeLevelLibRespVo> getLevelLibInfo(Long levelId) {
        // 1. 查询职级信息
        HrGradeLevel level = getById(levelId);
        // 组织参与查询条件，其它组织的职级查不到即按无数据处理
        if (level == null || !Objects.equals(level.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        // 组装响应VO
        HrGradeLevelLibRespVo respVo = new HrGradeLevelLibRespVo();
        BeanUtil.copyProperties(level, respVo);

        // 通道名称
        HrGradeChannel gradeChannel = hrGradeChannelService.getById(level.getChannelId());
        if (Objects.nonNull(gradeChannel)) {
            respVo.setChannelName(gradeChannel.getChannelName());
        }

        // 适用岗位
        List<HrGradeLevelPostRespVo> postRespVos = hrGradeLevelPostService.selectPostsAndStandardByLevelId(Collections.singletonList(level.getId()));
        if (CollUtil.isNotEmpty(postRespVos)) {
            respVo.setPosts(postRespVos);
        }

        // 2. Mapper SQL JOIN hr_grade_lib_level 直接查询入围标准库（type=1）
        List<HrGradeStandardItemLib> itemLibs = hrGradeStandardItemLibService.selectEnabledByLevelId(levelId);
        if (CollUtil.isNotEmpty(itemLibs)) {
            respVo.setItemLibs(itemLibs);
        }

        // 3. Mapper SQL JOIN hr_grade_lib_level 直接查询关键维度库（type=2）
        List<HrGradeStandardDimensionLib> dimensionLibs = hrGradeStandardDimensionLibService.selectEnabledByLevelId(levelId);
        if (CollUtil.isNotEmpty(dimensionLibs)) {
            respVo.setDimensionLibs(dimensionLibs);
        }

        return BaseResult.ofSuccess(respVo);
    }

    public List<HrGradeLevel> getEnableByIds(List<Long> levelIds) {
        return list(new LambdaQueryWrapper<HrGradeLevel>().eq(HrGradeLevel::getEnable, EnableDisableEnum.ENABLE.getValue())
                .in(HrGradeLevel::getId, levelIds).eq(HrGradeLevel::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
    }

    public BaseResult<List<HrGradeLevelRespVo>> getLevelsByPostIdAndType(Long postId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        HrGradeApplicationBasisSettingDto applicationBasisSettingDto = hrGradeSettingService.getSettingDtoByTypeAndOrgId(HrGradeSettingTypeEnum.APPLICATION_BASIS.getVal(), user.getOrgId());
        List<HrGradeLevelRespVo> gradeLevelRespVos = new ArrayList<>();
        if (applicationBasisSettingDto.getApplicationBasis().equals(HrGradeSnapshotSourceEnum.UNIVERSAL.getVal())) {
            gradeLevelRespVos = hrGradeStandardService.getLevelsByPostId(postId);
        } else if (applicationBasisSettingDto.getApplicationBasis().equals(HrGradeSnapshotSourceEnum.POST.getVal())) {
            gradeLevelRespVos = hrGradePostStandardService.getLevelsByPostId(postId);
        }
        return BaseResult.ofSuccess(gradeLevelRespVos);
    }

    /**
     * 根据职级ID查询职级信息及通道类别
     *
     * @param levelId 职级ID
     * @return 职级档案关联的职级标准信息（levelFullMark、levelName、channelCategory）
     */
    public HrGradeArchiveLevelVo getArchiveLevelVoByLevelId(Long levelId) {
        return baseMapper.getArchiveLevelVoByLevelId(levelId);
    }
}
