package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeArchiveLevelMapper;
import com.huake.erp.hr.dao.HrGradeStandardMapper;
import com.huake.erp.hr.entity.HrGradeArchiveLevel;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.HrGradeStandard;
import com.huake.erp.hr.entity.HrGradeStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandardItem;
import com.huake.erp.hr.util.HrGradeVersionUtil;
import com.huake.erp.hr.vo.req.HrGradeStandardDimensionSaveVo;
import com.huake.erp.hr.vo.req.HrGradeStandardReqVo;
import com.huake.erp.hr.vo.req.HrGradeStandardSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelPostRespVo;
import com.huake.erp.hr.vo.resp.HrGradeLevelRespVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeStandardRespVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.PostIdName;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 通用职级标准 服务实现类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Service
public class HrGradeStandardService extends ServiceImpl<HrGradeStandardMapper, HrGradeStandard> {

    @Resource
    private HrGradeStandardItemService standardItemService;

    @Resource
    private HrGradeStandardDimensionService standardDimensionService;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private HrGradeLevelPostService hrGradeLevelPostService;

    @Resource
    private HrGradeLevelService hrGradeLevelService;

    @Resource
    private HrGradeArchiveLevelMapper archiveLevelMapper;

    @Resource
    private HttpServletRequest servletRequest;

    @Resource
    private HrGradeStandardPostScopeService gradeStandardPostScopeService;

    public BaseResult<Page<HrGradeStandardRespVo>> getPage(HrGradeStandardReqVo reqVo) {
        buildPageReq(reqVo);
        Page<HrGradeStandardRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrGradeStandardRespVo> result = baseMapper.getPage(page, reqVo);
        List<HrGradeStandardRespVo> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> levelIds = records.stream().map(HrGradeStandardRespVo::getLevelId).distinct().toList();
            // 适用岗位查询
            List<HrGradeLevelPostRespVo> hrGradeLevelPosts = hrGradeLevelPostService.selectPostsByLevelId(levelIds);
            Map<Long, List<HrGradeLevelPostRespVo>> hrGradeLevelPostMap = new HashMap<>();
            if (CollUtil.isNotEmpty(hrGradeLevelPosts)) {
                hrGradeLevelPostMap = hrGradeLevelPosts.stream().collect(Collectors.groupingBy(HrGradeLevelPostRespVo::getLevelId));
            }
            for (HrGradeStandardRespVo record : records) {
                if (hrGradeLevelPostMap.containsKey(record.getLevelId())) {
                    List<HrGradeLevelPostRespVo> postRespVos = hrGradeLevelPostMap.get(record.getLevelId());
                    if (CollUtil.isNotEmpty(postRespVos)) {
                        List<PostIdName> postNames = postRespVos.stream().map(p -> new PostIdName(p.getPostId(), p.getPostName())).collect(Collectors.toList());
                        record.setApplicablePosts(postNames);
                    }
                }
            }
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(HrGradeStandardReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelCreateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelUpdateBy(HrGradeStandardReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelUpdateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelVersionCode(HrGradeStandardReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelVersionCode(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<HrGradeStandardDetailRespVo> detail(Long id) {
        // 组织参与查询条件，其它组织的数据查不到即按无数据处理
        HrGradeStandardRespVo respVo = baseMapper.getDetail(id, SecurityUtil.getUser().getOrgId());
        if (respVo == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        HrGradeStandardDetailRespVo detailVo = new HrGradeStandardDetailRespVo();
        detailVo.setId(respVo.getId());
        detailVo.setStandardCode(respVo.getStandardCode());
        detailVo.setLevelId(respVo.getLevelId());
        detailVo.setVersionCode(respVo.getVersionCode());
        detailVo.setStatus(respVo.getStatus());
        detailVo.setOrgId(respVo.getOrgId());
        detailVo.setCreateBy(respVo.getCreateBy());
        detailVo.setCreateTime(respVo.getCreateTime());
        detailVo.setUpdateBy(respVo.getUpdateBy());
        detailVo.setUpdateTime(respVo.getUpdateTime());
        detailVo.setLevelFullMark(respVo.getLevelFullMark());
        detailVo.setLevelName(respVo.getLevelName());
        detailVo.setLevelRank(respVo.getLevelRank());
        detailVo.setLevelEnable(respVo.getLevelEnable());
        detailVo.setChannelName(respVo.getChannelName());
        detailVo.setCreateName(respVo.getCreateName());
        detailVo.setUpdateName(respVo.getUpdateName());

        // 适用岗位
        List<HrGradeLevelPostRespVo> postRespVos = hrGradeLevelPostService.selectPostsAndStandardByLevelId(Collections.singletonList(respVo.getLevelId()));
        if (CollUtil.isNotEmpty(postRespVos)) {
            detailVo.setApplicablePosts(postRespVos);
        }

        // 查询入围标准项
        List<HrGradeStandardItem> items = standardItemService.listByStandardId(id);
        detailVo.setStandardItems(items);

        // 查询关键维度
        List<HrGradeStandardDimension> dimensions = standardDimensionService.listByStandardId(id);
        detailVo.setStandardDimensions(dimensions);

        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 校验同职级下是否存在其他启用标准
     *
     * @param saveVo 保存参数（id为空时不排除自身）
     * @return List<HrGradeStandard> 已启用的标准
     */
    public BaseResult<List<HrGradeStandard>> checkOtherEnabled(HrGradeStandardSaveVo saveVo) {
        List<HrGradeStandard> list = list(Wrappers.<HrGradeStandard>lambdaQuery()
                .eq(HrGradeStandard::getLevelId, saveVo.getLevelId())
                .eq(HrGradeStandard::getStatus, 0)
                .ne(Objects.nonNull(saveVo.getId()), HrGradeStandard::getId, saveVo.getId()));
        return BaseResult.ofSuccess(list);
    }

    /**
     * 通过职级ID查询最新启用通用标准内容
     *
     * @param levelId 职级ID
     * @return 标准详情
     */
    public BaseResult<HrGradeStandardDetailRespVo> detailByLevelId(Long levelId) {
        HrGradeStandard std = baseMapper.selectEnableByLevelId(levelId);
        if (std == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return detail(std.getId());
    }

    /**
     * 通过职级ID查询最新启用通用标准的关键维度列表
     *
     * @param levelId 职级ID
     * @return 关键维度列表
     */
    public BaseResult<List<HrGradeStandardDimension>> listDimensionsByLevelId(Long levelId) {
        HrGradeStandard std = baseMapper.selectEnableByLevelId(levelId);
        if (std == null) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        return BaseResult.ofSuccess(standardDimensionService.listByStandardId(std.getId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(HrGradeStandardSaveVo saveVo) {
        BaseResult<Object> validateResult = validateStandardSaveVo(saveVo);
        if (!validateResult.isSuccess()) {
            return validateResult;
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        HrGradeStandard entity;

        if (saveVo.getId() != null) {
            entity = baseMapper.selectById(saveVo.getId());
            if (entity == null || entity.getDeleteFlag() == 1) {
                return BaseResult.ofFail(HrErrorCode.E72406);
            }
            entity.setLevelId(saveVo.getLevelId());
            baseMapper.updateById(entity);
        } else {
            entity = createNewStandard(saveVo, user);
            saveVo.setId(entity.getId());
        }
        saveSubTables(entity.getId(), saveVo, user);
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> publish(HrGradeStandardSaveVo saveVo) {
        // 1. 先走保存逻辑（新增或修改）
        BaseResult<Object> saveResult = save(saveVo);
        if (!saveResult.isSuccess()) {
            return saveResult;
        }
        Long standardId = saveVo.getId();
        // 2. 禁用同职级下其他启用标准
        updateOtherStatus(Lists.newArrayList(saveVo.getLevelId()), Lists.newArrayList(standardId), EnableDisableEnum.DISABLE.getValue());
        // 3. 查询同职级最新版本号，版本号+1，状态启用
        HrGradeStandard latestStd = getOne(new LambdaQueryWrapper<HrGradeStandard>()
                .eq(HrGradeStandard::getLevelId, saveVo.getLevelId())
                .eq(HrGradeStandard::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .isNotNull(HrGradeStandard::getVersionCode)
                .orderByDesc(HrGradeStandard::getVersionCode)
                .last("LIMIT 1"));
        String baseVersionCode = latestStd != null ? latestStd.getVersionCode() : null;
        HrGradeStandard entity = baseMapper.selectById(standardId);
        entity.setVersionCode(HrGradeVersionUtil.generateVersionCode("T", baseVersionCode));
        entity.setStatus(EnableDisableEnum.ENABLE.getValue());
        baseMapper.updateById(entity);
        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> validateStandardSaveVo(HrGradeStandardSaveVo saveVo) {
        if (CollUtil.isEmpty(saveVo.getStandardItems())) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_NO_ITEMS);
        }
        if (CollUtil.isEmpty(saveVo.getStandardDimensions())) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_NO_DIMENSIONS);
        }
        int totalWeight = saveVo.getStandardDimensions().stream()
                .mapToInt(HrGradeStandardDimensionSaveVo::getWeight)
                .sum();
        if (totalWeight != NumberConstants.ONE_HUNDRED) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_WEIGHT_NOT_100);
        }
        return checkLevelEnable(saveVo.getLevelId());
    }

    private HrGradeStandard createNewStandard(HrGradeStandardSaveVo saveVo, SecurityUserInfo user) {
        HrGradeStandard entity = new HrGradeStandard();
        entity.setId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.GENERAL_RANK_STANDARDS,
                BizSourceBillTypeEnum.GENERAL_RANK_STANDARDS, entity.getId(), saveVo.getStandardCode(), user.getOrgId(), user.getTenantId());
        entity.setStandardCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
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

    private void saveSubTables(Long standardId, HrGradeStandardSaveVo saveVo, SecurityUserInfo user) {
        standardItemService.batchSave(standardId, saveVo.getStandardItems(), user.getOrgId(), user.getTenantId());
        standardDimensionService.batchSave(standardId, saveVo.getStandardDimensions(), user.getOrgId(), user.getTenantId());
    }

    public void buildPageReq(HrGradeStandardReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getOrgId() == null) {
            reqVo.setOrgId(user.getOrgId());
        }
        String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
        List<Long> visiblePostIds = gradeStandardPostScopeService.getVisiblePostIds(user, menuKey);
        reqVo.setVisiblePostIds(visiblePostIds);
    }

    /**
     * 预校验删除通用职级标准
     *
     * @param ids 待删除的ID集合
     * @return true=存在关联不可删除, false=可删除
     */
    public BaseResult<Boolean> checkDelete(List<Long> ids) {
        List<HrGradeStandard> entitys = list(new LambdaQueryWrapper<HrGradeStandard>()
                .in(HrGradeStandard::getId, ids)
                .eq(HrGradeStandard::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(entitys) || entitys.size() != ids.size()) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        List<Long> levelIds = entitys.stream().filter(e -> e.getStatus().equals(EnableDisableEnum.ENABLE.getValue())).map(HrGradeStandard::getLevelId).distinct().toList();
        if (CollUtil.isNotEmpty(levelIds)) {
            long archiveCount = archiveLevelMapper.selectCount(new LambdaQueryWrapper<HrGradeArchiveLevel>()
                    .in(HrGradeArchiveLevel::getLevelId, levelIds));
            return BaseResult.ofSuccess(archiveCount > 0);
        }
        return BaseResult.ofSuccess(false);
    }

    /**
     * 删除通用职级标准（逻辑删除）
     *
     * @param ids 待删除的ID集合
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        // 删除子表
        standardItemService.remove(new LambdaQueryWrapper<HrGradeStandardItem>().in(HrGradeStandardItem::getStandardId, ids));
        standardDimensionService.remove(new LambdaQueryWrapper<HrGradeStandardDimension>().in(HrGradeStandardDimension::getStandardId, ids));
        // 删除主表
        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验通用标准是否可以发布（关联职级是否存在且启用）
     *
     * @param reqVo 发布停用Vo
     * @return 校验结果
     */
    public BaseResult<Object> checkPublish(EnableOrDisableReqVo reqVo) {
        List<Long> idList = reqVo.getIdList();
        List<HrGradeStandard> entitys = baseMapper.selectByIds(idList);
        return doCheckPublish(reqVo, entitys);
    }

    public BaseResult<Object> doCheckPublish(EnableOrDisableReqVo reqVo, List<HrGradeStandard> entitys) {
        List<Long> idList = reqVo.getIdList();
        if (CollUtil.isEmpty(entitys) || entitys.size() != idList.size()) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        // 发布操作校验
        if (reqVo.getStatus().equals(EnableDisableEnum.ENABLE.getValue())) {
            // 1. 按职级分组，数量>1则报错
            Map<Long, Long> countMap = entitys.stream()
                    .collect(Collectors.groupingBy(HrGradeStandard::getLevelId, Collectors.counting()));
            boolean hasDuplicate = countMap.entrySet().stream().anyMatch(e -> e.getValue() > 1);
            if (hasDuplicate) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_DUPLICATE_ENABLED);
            }
            // 2. 批量校验职级是否存在且启用
            List<Long> levelIds = entitys.stream().map(HrGradeStandard::getLevelId).distinct().collect(Collectors.toList());
            BaseResult<Object> result = batchCheckLevelEnable(levelIds);
            if (!result.isSuccess()) {
                return result;
            }
            // 3.判断职级是否存在启用状态的通用标准
            long enableCount = count(new LambdaQueryWrapper<HrGradeStandard>()
                    .in(HrGradeStandard::getLevelId, levelIds)
                    .eq(HrGradeStandard::getStatus, EnableDisableEnum.ENABLE.getValue())
                    .eq(HrGradeStandard::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
            if (enableCount > 0) {
                return BaseResult.ofSuccess(true);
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
        List<HrGradeLevel> levels = hrGradeLevelService.listLevelByIds(levelIds);
        if (CollUtil.isEmpty(levels) || levels.size() != levelIds.size()) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_LEVEL_NOT_EXIST);
        }
        boolean disable = levels.stream().anyMatch(l -> l.getEnable().equals(EnableDisableEnum.DISABLE.getValue()));
        if (disable) {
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
        if (Objects.isNull(level)) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_LEVEL_NOT_EXIST);
        }
        if (level.getEnable().equals(EnableDisableEnum.DISABLE.getValue())) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_STANDARD_LEVEL_NOT_ENABLED);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 发布或停用通用职级标准
     *
     * @param reqVo 发布/停用请求参数
     * @return 操作结果
     */
    public BaseResult<Object> publishOrDeactivate(EnableOrDisableReqVo reqVo) {
        if (!EnableDisableEnum.checkValue(reqVo.getStatus())) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        List<Long> idList = reqVo.getIdList();
        List<HrGradeStandard> entitys = baseMapper.selectByIds(idList);
        BaseResult<Object> checkResult = doCheckPublish(reqVo, entitys);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        List<Long> disabledLevelIds = new ArrayList<>();
        // 发布时停用同职级其他的标准
        for (HrGradeStandard entity : entitys) {
            if (reqVo.getStatus().equals(EnableDisableEnum.ENABLE.getValue())) {
                // 3. 查询同职级最新版本号，版本号+1，状态启用
                HrGradeStandard latestStd = getOne(new LambdaQueryWrapper<HrGradeStandard>()
                        .eq(HrGradeStandard::getLevelId, entity.getLevelId())
                        .eq(HrGradeStandard::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                        .isNotNull(HrGradeStandard::getVersionCode)
                        .orderByDesc(HrGradeStandard::getVersionCode)
                        .last("LIMIT 1"));
                String baseVersionCode = latestStd != null ? latestStd.getVersionCode() : null;
                entity.setVersionCode(HrGradeVersionUtil.generateVersionCode("T", baseVersionCode));
                disabledLevelIds.add(entity.getLevelId());
            }
            entity.setStatus(reqVo.getStatus());
        }
        if (CollUtil.isNotEmpty(disabledLevelIds)) {
            updateOtherStatus(Lists.newArrayList(disabledLevelIds), Lists.newArrayList(idList), EnableDisableEnum.DISABLE.getValue());
        }
        // 更新职级标准状态
        baseMapper.updateById(entitys);
        return BaseResult.ofSuccess();
    }

    /**
     * 更新同职级其他启用的标准的状态
     *
     * @param levelIds           职级id
     * @param excludeStandardIds 排除的标准id
     * @param status             修改后的状态
     */
    public void updateOtherStatus(List<Long> levelIds, List<Long> excludeStandardIds, Integer status) {
        if (CollUtil.isEmpty(levelIds)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        LambdaUpdateWrapper<HrGradeStandard> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        if (CollUtil.isNotEmpty(excludeStandardIds)) {
            lambdaUpdateWrapper.notIn(HrGradeStandard::getId, excludeStandardIds);
        }
        lambdaUpdateWrapper.set(HrGradeStandard::getStatus, status)
                .set(HrGradeStandard::getUpdateTime, new Date())
                .set(HrGradeStandard::getUpdateBy, SecurityUtil.getSimpleUser().getUserId())
                .in(HrGradeStandard::getLevelId, levelIds)
                .eq(HrGradeStandard::getStatus, EnableDisableEnum.ENABLE.getValue());
        // 4. 禁用同职级下其他启用标准
        baseMapper.update(lambdaUpdateWrapper);
    }

    public List<HrGradeLevelRespVo> getLevelsByPostId(Long postId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
        List<Long> visiblePostIds = gradeStandardPostScopeService.getVisiblePostIds(user, menuKey);
        return baseMapper.getLevelsByPostId(postId, visiblePostIds);
    }
}
