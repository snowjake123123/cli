package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeArchiveLevelMapper;
import com.huake.erp.hr.dao.HrGradePostStandardMapper;
import com.huake.erp.hr.dao.HrGradeStandardMapper;
import com.huake.erp.hr.entity.HrGradeArchiveLevel;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.HrGradePostStandard;
import com.huake.erp.hr.entity.HrGradePostStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.util.HrGradeVersionUtil;
import com.huake.erp.hr.vo.req.HrGradePostStandardReqVo;
import com.huake.erp.hr.vo.req.HrGradePostStandardSaveVo;
import com.huake.erp.hr.vo.req.HrGradeStandardDimensionSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelRespVo;
import com.huake.erp.hr.vo.resp.HrGradePostStandardDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradePostStandardRespVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 岗位职级标准 服务实现类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Service
public class HrGradePostStandardService extends ServiceImpl<HrGradePostStandardMapper, HrGradePostStandard> {

    @Resource
    private HrGradePostStandardDimensionService postStandardDimensionService;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private HrGradeLevelService hrGradeLevelService;

    @Resource
    private HrGradeArchiveLevelMapper archiveLevelMapper;

    @Resource
    private HttpServletRequest servletRequest;

    @Resource
    private HrGradeStandardMapper standardMapper;

    @Resource
    private HrGradeStandardPostScopeService gradeStandardPostScopeService;

    public BaseResult<Page<HrGradePostStandardRespVo>> getPage(HrGradePostStandardReqVo reqVo) {
        buildPageReq(reqVo);
        Page<HrGradePostStandardRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrGradePostStandardRespVo> result = baseMapper.getPage(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(HrGradePostStandardReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelCreateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelUpdateBy(HrGradePostStandardReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelUpdateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelLevelCode(HrGradePostStandardReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelLevelCode(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelVersionCode(HrGradePostStandardReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelVersionCode(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<HrGradePostStandardDetailRespVo> detail(Long id) {
        // 组织参与查询条件，其它组织的数据查不到即按无数据处理
        HrGradePostStandardRespVo respVo = baseMapper.getDetail(id, SecurityUtil.getUser().getOrgId());
        if (respVo == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return buildDetailResp(respVo);
    }

    /**
     * 通过岗位ID和职级ID查询岗位标准详情（取最新版本）
     *
     * @param postId  岗位ID
     * @param levelId 职级ID
     * @return 标准详情
     */
    public BaseResult<HrGradePostStandardDetailRespVo> detailByPostAndLevel(Long postId, Long levelId) {
        HrGradePostStandardRespVo respVo = baseMapper.getDetailByPostAndLevel(postId, levelId, SecurityUtil.getUser().getOrgId());
        if (respVo == null) {
            return BaseResult.ofSuccess();
        }
        return buildDetailResp(respVo);
    }

    private BaseResult<HrGradePostStandardDetailRespVo> buildDetailResp(HrGradePostStandardRespVo respVo) {
        HrGradePostStandardDetailRespVo detailVo = new HrGradePostStandardDetailRespVo();
        detailVo.setId(respVo.getId());
        detailVo.setStandardCode(respVo.getStandardCode());
        detailVo.setPostId(respVo.getPostId());
        detailVo.setLevelId(respVo.getLevelId());
        detailVo.setVersionCode(respVo.getVersionCode());
        detailVo.setStatus(respVo.getStatus());
        detailVo.setOrgId(respVo.getOrgId());
        detailVo.setCreateBy(respVo.getCreateBy());
        detailVo.setCreateTime(respVo.getCreateTime());
        detailVo.setUpdateBy(respVo.getUpdateBy());
        detailVo.setUpdateTime(respVo.getUpdateTime());
        detailVo.setPostName(respVo.getPostName());
        detailVo.setPostSeqName(respVo.getPostSeqName());
        detailVo.setLevelFullMark(respVo.getLevelFullMark());
        detailVo.setLevelEnable(respVo.getLevelEnable());
        detailVo.setDeptName(respVo.getDeptName());
        detailVo.setCreateName(respVo.getCreateName());
        detailVo.setUpdateName(respVo.getUpdateName());

        List<HrGradePostStandardDimension> dimensions = postStandardDimensionService.listByStandardId(respVo.getId());
        detailVo.setStandardDimensions(dimensions);
        // 查询职级的通用标准
        HrGradeStandard hrGradeStandard = standardMapper.selectEnableByLevelId(detailVo.getLevelId());
        if (Objects.nonNull(hrGradeStandard)) {
            detailVo.setStandardId(hrGradeStandard.getId());
        }
        return BaseResult.ofSuccess(detailVo);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(HrGradePostStandardSaveVo saveVo) {
        BaseResult<Object> validateResult = validatePostStandardSaveVo(saveVo);
        if (!validateResult.isSuccess()) {
            return validateResult;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        HrGradePostStandard entity;

        if (saveVo.getId() != null) {
            entity = baseMapper.selectById(saveVo.getId());
            if (entity == null || entity.getDeleteFlag() == 1) {
                return BaseResult.ofFail(HrErrorCode.E72406);
            }
            entity.setPostId(saveVo.getPostId());
            entity.setLevelId(saveVo.getLevelId());
            baseMapper.updateById(entity);
        } else {
            entity = createNewPostStandard(saveVo, user);
            saveVo.setId(entity.getId());
        }
        postStandardDimensionService.batchSave(entity.getId(), saveVo.getStandardDimensions(), user.getOrgId(), user.getTenantId());
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> publish(HrGradePostStandardSaveVo saveVo) {
        // 1. 先走保存逻辑（新增或修改）
        BaseResult<Object> saveResult = save(saveVo);
        if (!saveResult.isSuccess()) {
            return saveResult;
        }
        Long standardId = saveVo.getId();
        // 2. 禁用同岗位+职级下其他启用标准
        updateOtherStatus(saveVo.getPostId(), saveVo.getLevelId(), Lists.newArrayList(standardId), EnableDisableEnum.DISABLE.getValue());
        // 3. 查询同岗位+职级最新版本号，版本号+1，状态启用
        HrGradePostStandard latestStd = getOne(new LambdaQueryWrapper<HrGradePostStandard>()
                .eq(HrGradePostStandard::getLevelId, saveVo.getLevelId())
                .eq(HrGradePostStandard::getPostId, saveVo.getPostId())
                .eq(HrGradePostStandard::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .isNotNull(HrGradePostStandard::getVersionCode)
                .orderByDesc(HrGradePostStandard::getVersionCode)
                .last("LIMIT 1"));
        String baseVersionCode = latestStd != null ? latestStd.getVersionCode() : null;
        HrGradePostStandard entity = baseMapper.selectById(standardId);
        entity.setVersionCode(HrGradeVersionUtil.generateVersionCode("G", baseVersionCode));
        entity.setStatus(EnableDisableEnum.ENABLE.getValue());
        baseMapper.updateById(entity);
        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> validatePostStandardSaveVo(HrGradePostStandardSaveVo saveVo) {
        if (CollUtil.isEmpty(saveVo.getStandardDimensions())) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_NO_DIMENSIONS);
        }
        int totalWeight = saveVo.getStandardDimensions().stream()
                .mapToInt(HrGradeStandardDimensionSaveVo::getWeight)
                .sum();
        if (totalWeight != 100) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_WEIGHT_NOT_100);
        }
        return checkLevelEnable(saveVo.getLevelId());
    }

    private HrGradePostStandard createNewPostStandard(HrGradePostStandardSaveVo saveVo, SecurityUserInfo user) {
        HrGradePostStandard entity = new HrGradePostStandard();
        entity.setId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.POSITION_RANK_STANDARDS,
                BizSourceBillTypeEnum.POSITION_RANK_STANDARDS, entity.getId(), saveVo.getStandardCode(), user.getOrgId(), user.getTenantId());
        entity.setStandardCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        entity.setPostId(saveVo.getPostId());
        entity.setLevelId(saveVo.getLevelId());
        entity.setOrgId(user.getOrgId());
        entity.setTenantId(user.getTenantId());
        entity.setCreateBy(user.getUserId());
        entity.setCreateTime(new Date());
        entity.setDeleteFlag(0);
        entity.setStatus(-1);
        entity.setUpdateBy(user.getUserId());
        entity.setUpdateTime(new Date());
        baseMapper.insert(entity);
        return entity;
    }

    public void buildPageReq(HrGradePostStandardReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getOrgId() == null) {
            reqVo.setOrgId(user.getOrgId());
        }
        String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
        List<Long> visiblePostIds = gradeStandardPostScopeService.getVisiblePostIds(user, menuKey);
        reqVo.setVisiblePostIds(visiblePostIds);
    }

    /**
     * 预校验删除岗位职级标准
     *
     * @param ids 待删除的ID集合
     * @return true=存在关联不可删除, false=可删除
     */
    public BaseResult<Boolean> checkDelete(List<Long> ids) {
        List<HrGradePostStandard> entitys = list(new LambdaQueryWrapper<HrGradePostStandard>()
                .in(HrGradePostStandard::getId, ids)
                .eq(HrGradePostStandard::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(entitys) || entitys.size() != ids.size()) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        List<Long> levelIds = entitys.stream().filter(e -> e.getStatus().equals(EnableDisableEnum.ENABLE.getValue())).map(HrGradePostStandard::getLevelId).distinct().toList();
        if (CollUtil.isNotEmpty(levelIds)) {
            long archiveCount = archiveLevelMapper.selectCount(new LambdaQueryWrapper<HrGradeArchiveLevel>()
                    .in(HrGradeArchiveLevel::getLevelId, levelIds));
            return BaseResult.ofSuccess(archiveCount > 0);
        }
        return BaseResult.ofSuccess(false);
    }

    /**
     * 删除岗位职级标准（逻辑删除）
     *
     * @param ids 待删除的ID集合
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        // 删除子表
        postStandardDimensionService.remove(new LambdaQueryWrapper<HrGradePostStandardDimension>().in(HrGradePostStandardDimension::getStandardId, ids));
        // 删除主表
        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验岗位标准是否可以发布（关联职级是否存在且启用）
     *
     * @param reqVo 发布停用Vo
     * @return 校验结果
     */
    public BaseResult<Object> checkPublish(EnableOrDisableReqVo reqVo) {
        List<Long> idList = reqVo.getIdList();
        List<HrGradePostStandard> entitys = baseMapper.selectByIds(idList);
        return doCheckPublish(reqVo, entitys);
    }

    public BaseResult<Object> doCheckPublish(EnableOrDisableReqVo reqVo, List<HrGradePostStandard> entitys) {
        List<Long> idList = reqVo.getIdList();
        if (CollUtil.isEmpty(entitys) || entitys.size() != idList.size()) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 发布操作校验
        if (reqVo.getStatus().equals(EnableDisableEnum.ENABLE.getValue())) {
            // 1. 按职级分组，数量>1则报错
            Map<String, Long> countMap = entitys.stream()
                    .collect(Collectors.groupingBy(e -> e.getPostId() + ":" + e.getLevelId(), Collectors.counting()));
            boolean hasDuplicate = countMap.entrySet().stream().anyMatch(e -> e.getValue() > 1);
            if (hasDuplicate) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_POST_STANDARD_DUPLICATE_ENABLED);
            }
            // 2. 批量校验职级是否存在且启用
            List<Long> levelIds = entitys.stream().map(HrGradePostStandard::getLevelId).distinct().collect(Collectors.toList());
            BaseResult<Object> result = batchCheckLevelEnable(levelIds);
            if (!result.isSuccess()) {
                return result;
            }
            for (HrGradePostStandard entity : entitys) {
                // 3.判断职级是否存在启用状态的岗位标准
                long enableCount = count(new LambdaQueryWrapper<HrGradePostStandard>()
                        .eq(HrGradePostStandard::getLevelId, entity.getLevelId())
                        .eq(HrGradePostStandard::getPostId, entity.getPostId())
                        .eq(HrGradePostStandard::getStatus, EnableDisableEnum.ENABLE.getValue())
                        .eq(HrGradePostStandard::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
                if (enableCount > 0) {
                    return BaseResult.ofSuccess(true);
                }
            }
        }
        return BaseResult.ofSuccess(false);
    }

    /**
     * 校验职级是否启用
     *
     * @param levelIds 职级id集合
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> batchCheckLevelEnable(List<Long> levelIds) {
        List<HrGradeLevel> levels = hrGradeLevelService.getEnableByIds(levelIds);
        if (CollUtil.isEmpty(levels) || levels.size() != levelIds.size()) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_LEVEL_NOT_ENABLED);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验职级是否启用
     *
     * @param levelId 职级id
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> checkLevelEnable(Long levelId) {
        HrGradeLevel level = hrGradeLevelService.getById(levelId);
        if (Objects.isNull(level) || level.getEnable().equals(EnableDisableEnum.DISABLE.getValue())) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_LEVEL_NOT_ENABLED);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 发布或停用岗位职级标准
     *
     * @param reqVo 发布/停用请求参数
     * @return 操作结果
     */
    public BaseResult<Object> publishOrDeactivate(EnableOrDisableReqVo reqVo) {
        if (!EnableDisableEnum.checkValue(reqVo.getStatus())) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        List<Long> idList = reqVo.getIdList();
        List<HrGradePostStandard> entitys = baseMapper.selectByIds(idList);
        BaseResult<Object> checkResult = doCheckPublish(reqVo, entitys);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        List<HrGradePostStandard> disabledStandards = new ArrayList<>();
        // 发布时停用同岗位+职级其他标准
        for (HrGradePostStandard entity : entitys) {
            if (reqVo.getStatus().equals(EnableDisableEnum.ENABLE.getValue())) {
                // 3. 查询同职级最新版本号，版本号+1，状态启用
                HrGradePostStandard latestStd = getOne(new LambdaQueryWrapper<HrGradePostStandard>()
                        .eq(HrGradePostStandard::getLevelId, entity.getLevelId())
                        .eq(HrGradePostStandard::getPostId, entity.getPostId())
                        .eq(HrGradePostStandard::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                        .isNotNull(HrGradePostStandard::getVersionCode)
                        .orderByDesc(HrGradePostStandard::getVersionCode)
                        .last("LIMIT 1"));
                String baseVersionCode = null;
                if (Objects.nonNull(latestStd)) {
                    baseVersionCode = latestStd.getVersionCode();
                    latestStd.setStatus(EnableDisableEnum.DISABLE.getValue());
                    disabledStandards.add(latestStd);
                }
                entity.setVersionCode(HrGradeVersionUtil.generateVersionCode("G", baseVersionCode));
            }
            entity.setStatus(reqVo.getStatus());
        }
        if (CollUtil.isNotEmpty(disabledStandards)) {
            baseMapper.updateById(disabledStandards);
        }
        // 更新岗位标准状态
        baseMapper.updateById(entitys);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验同岗位+职级下是否存在其他启用标准
     *
     * @param saveVo 保存参数（id为空时不排除自身）
     * @return List<HrGradePostStandard> 已启用的标准
     */
    public BaseResult<List<HrGradePostStandard>> checkOtherEnabled(HrGradePostStandardSaveVo saveVo) {
        List<HrGradePostStandard> list = list(Wrappers.<HrGradePostStandard>lambdaQuery()
                .eq(HrGradePostStandard::getPostId, saveVo.getPostId())
                .eq(HrGradePostStandard::getLevelId, saveVo.getLevelId())
                .eq(HrGradePostStandard::getStatus, EnableDisableEnum.ENABLE.getValue())
                .ne(Objects.nonNull(saveVo.getId()), HrGradePostStandard::getId, saveVo.getId()));
        return BaseResult.ofSuccess(list);
    }

    /**
     * 更新同岗位+职级其他启用的标准的状态
     *
     * @param postId             岗位id
     * @param levelId            职级id
     * @param excludeStandardIds 排除的标准id
     * @param status             修改后的状态
     */
    public void updateOtherStatus(Long postId, Long levelId, List<Long> excludeStandardIds, Integer status) {
        LambdaUpdateWrapper<HrGradePostStandard> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        if (CollUtil.isNotEmpty(excludeStandardIds)) {
            lambdaUpdateWrapper.notIn(HrGradePostStandard::getId, excludeStandardIds);
        }
        lambdaUpdateWrapper.set(HrGradePostStandard::getStatus, status)
                .set(HrGradePostStandard::getUpdateTime, new Date())
                .set(HrGradePostStandard::getUpdateBy, SecurityUtil.getSimpleUser().getUserId())
                .eq(HrGradePostStandard::getPostId, postId)
                .eq(HrGradePostStandard::getLevelId, levelId)
                .eq(HrGradePostStandard::getStatus, EnableDisableEnum.ENABLE.getValue());
        baseMapper.update(lambdaUpdateWrapper);
    }

    public List<HrGradeLevelRespVo> getLevelsByPostId(Long postId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
        List<Long> visiblePostIds = gradeStandardPostScopeService.getVisiblePostIds(user, menuKey);
        return baseMapper.getLevelsByPostId(postId, visiblePostIds);
    }
}
