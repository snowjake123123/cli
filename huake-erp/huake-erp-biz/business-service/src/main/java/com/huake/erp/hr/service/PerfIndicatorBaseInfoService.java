package com.huake.erp.hr.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.PerfIndicatorBaseInfoMapper;
import com.huake.erp.hr.entity.PerfIndicatorAppraisalCriteria;
import com.huake.erp.hr.entity.PerfIndicatorAppraisalLabel;
import com.huake.erp.hr.entity.PerfIndicatorAppraisalObject;
import com.huake.erp.hr.entity.PerfIndicatorBaseInfo;
import com.huake.erp.hr.vo.req.PerfIndicatorBaseInfoPageReqVo;
import com.huake.erp.hr.vo.req.PerfIndicatorBaseInfoUpsertReqVo;
import com.huake.erp.hr.vo.resp.PerfIndicatorAppraisalObjectRespVo;
import com.huake.erp.hr.vo.resp.PerfIndicatorBaseInfoDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfIndicatorBaseInfoPageRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.PeftExaminationAppraisalTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysPostService;
import com.huake.erp.user.service.SysUserCommonService;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 绩效指标基本信息 服务实现类
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Service
public class PerfIndicatorBaseInfoService extends ServiceImpl<PerfIndicatorBaseInfoMapper, PerfIndicatorBaseInfo> {
    @Resource
    private PerfIndicatorAppraisalObjectService perfIndicatorAppraisalObjectService;
    @Resource
    private PerfIndicatorAppraisalCriteriaService perfIndicatorAppraisalCriteriaService;
    @Resource
    private PerfIndicatorAppraisalLabelService perfIndicatorAppraisalLabelService;
    @Resource
    private PerfIndicatorCategoryService perfIndicatorCategoryService;
    @Resource
    private SysPostService sysPostService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysUserCommonService sysUserCommonService;

    /**
     * 分页查询
     *
     * @param reqVo 请求参数
     * @return 分页结果
     */
    public BaseResult<Page<PerfIndicatorBaseInfoPageRespVo>> page(PerfIndicatorBaseInfoPageReqVo reqVo) {
        Page<PerfIndicatorBaseInfoPageRespVo> objectPage = setParam(reqVo);
        if (Objects.nonNull(objectPage)) {
            return BaseResult.ofSuccess(objectPage);
        }
        Page<PerfIndicatorBaseInfoPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<PerfIndicatorBaseInfoPageRespVo> result = baseMapper.page(page, reqVo);
        // 设置对象数据
        setObjectName(result.getRecords());
        sysUserCommonService.setUserName(result.getRecords(), PerfIndicatorBaseInfoPageRespVo::getCreateBy, PerfIndicatorBaseInfoPageRespVo::setCreateName);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 新增指标信息
     *
     * @param reqVo 请求参数
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> add(PerfIndicatorBaseInfoUpsertReqVo reqVo) {
        // 新增指标信息
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        reqVo.setUpdateTime(new Date());
        reqVo.setUpdateBy(user.getUserId());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setCreateBy(user.getUserId());
        reqVo.setIndicatorId(IdWorker.getId());
        // 设置编码
        // 获取编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.ASSESSMENT_INDEX,
                BizSourceBillTypeEnum.ASSESSMENT_INDEX, reqVo.getIndicatorId(), reqVo.getCode(), user.getOrgId(), user.getTenantId());
        reqVo.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        baseMapper.insert(reqVo);

        // 新增考核对象信息
        handlerAppraisalCriteria(reqVo.getIndicatorId(), reqVo.getAppraisalCriteriaList());

        // 新增考核标准信息
        handlerAppraisalObject(reqVo.getIndicatorId(), reqVo.getAppraisalObjectList());

        // 新增考核标签信息
        handlerAppraisalLabel(reqVo.getIndicatorId(), reqVo.getAppraisalLabelList());

        return BaseResult.ofSuccess();
    }

    /**
     * 获取指标信息
     *
     * @param indicatorId 指标ID
     * @return 指标信息
     */
    public BaseResult<PerfIndicatorBaseInfoDetailRespVo> detail(Long indicatorId) {
        PerfIndicatorBaseInfo perfIndicatorBaseInfo = getById(indicatorId);
        // 数据属于其它组织时按无数据处理，避免用其它组织的编号查看指标
        if (Objects.isNull(perfIndicatorBaseInfo)
                || !Objects.equals(perfIndicatorBaseInfo.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_INDICATOR_NOT_EXISTS);
        }

        PerfIndicatorBaseInfoDetailRespVo result = BeanUtil.copyProperties(perfIndicatorBaseInfo, PerfIndicatorBaseInfoDetailRespVo.class);
        // 设置考核对象名称
        setObjectName(Collections.singletonList(result));
        // 设置规则信息
        setRuleInfo(result);
        // 设置考核标准信息
        setLabel(result);
        return BaseResult.ofSuccess(result);
    }


    /**
     * 编辑指标信息
     *
     * @param reqVo 请求参数
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> edit(PerfIndicatorBaseInfoUpsertReqVo reqVo) {
        PerfIndicatorBaseInfo perfIndicatorBaseInfo = getById(reqVo.getIndicatorId());
        if (Objects.isNull(perfIndicatorBaseInfo)) {
            return BaseResult.ofFail(HrErrorCode.HR_PERF_INDICATOR_NOT_EXISTS);
        }

        baseMapper.updateById(reqVo);

        // 新增考核对象信息
        handlerAppraisalCriteria(reqVo.getIndicatorId(), reqVo.getAppraisalCriteriaList());

        // 新增考核标准信息
        handlerAppraisalObject(reqVo.getIndicatorId(), reqVo.getAppraisalObjectList());

        // 新增考核标签信息
        handlerAppraisalLabel(reqVo.getIndicatorId(), reqVo.getAppraisalLabelList());
        return BaseResult.ofSuccess();
    }

    /**
     * 删除指标信息
     *
     * @param idList 指标ID列表
     * @return 删除结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofSuccess();
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 逻辑删除基本信息
        QuickSqlUtil.deleteBatch(ColumnUtil.getFieldNameToUnderlineCase(PerfIndicatorBaseInfo::getCode),
                ColumnUtil.getFieldNameToUnderlineCase(PerfIndicatorBaseInfo::getIndicatorId), idList, user.getUserId(), baseMapper);
        // 删除考核标准信息
        perfIndicatorAppraisalCriteriaService.removeByIndicatorIds(idList);
        // 删除考核对象
        perfIndicatorAppraisalObjectService.removeByIndicatorIds(idList);
        // 删除考核标签
        perfIndicatorAppraisalLabelService.removeByIndicatorIds(idList);
        return BaseResult.ofSuccess();
    }

    /**
     * 启用或禁用指标信息
     *
     * @param reqVo 请求参数
     * @return 启用或禁用结果
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        return QuickSqlUtil.enableOrDisable(reqVo, this.baseMapper, "status");
    }

    /**
     * 获取分类对应的指标数量
     *
     * @param categoryIds 分类id
     * @return 指标数量
     */
    public Long countByCategoryIds(List<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return NumberConstants.LONG_ZERO;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<PerfIndicatorBaseInfo> queryWrapper = new LambdaQueryWrapper<PerfIndicatorBaseInfo>()
                .in(PerfIndicatorBaseInfo::getCategoryId, categoryIds)
                .eq(PerfIndicatorBaseInfo::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(PerfIndicatorBaseInfo::getOrgId, user.getOrgId());
        return count(queryWrapper);
    }

    /**
     * 设置对象数据
     *
     * @param records 记录的数据
     */
    private void setObjectName(List<PerfIndicatorBaseInfoPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        // 无考核对象
        List<Long> indicatorIdList = records.stream().map(PerfIndicatorBaseInfoPageRespVo::getIndicatorId).toList();
        List<PerfIndicatorAppraisalObject> perfIndicatorAppraisalObjects =
                perfIndicatorAppraisalObjectService.getByIndicatorIds(indicatorIdList);

        if (CollUtil.isEmpty(perfIndicatorAppraisalObjects)) {
            return;
        }

        // 指标对象集合
        Map<Long, PerfIndicatorBaseInfoPageRespVo> indicatorMap = records.stream()
                .collect(Collectors.toMap(PerfIndicatorBaseInfoPageRespVo::getIndicatorId, Function.identity()));

        // 考核对象map集合
        Map<Long, List<PerfIndicatorAppraisalObject>> appraisalObjectMap = perfIndicatorAppraisalObjects.stream()
                .collect(Collectors.groupingBy(PerfIndicatorAppraisalObject::getIndicatorId));

        List<Long> postIndicatorIdList = records.stream()
                .filter(r -> Objects.equals(r.getAppraisalType(), PeftExaminationAppraisalTypeEnum.POST.getValue()))
                .map(PerfIndicatorBaseInfoPageRespVo::getIndicatorId)
                .toList();
        // 岗位数据获取
        handlerPostName(postIndicatorIdList, appraisalObjectMap, indicatorMap);

        // 部门数据获取
        Collection<Long> deptIndicatorIdList = CollUtil.subtract(indicatorIdList, postIndicatorIdList);
        handlerDeptName(deptIndicatorIdList, appraisalObjectMap, indicatorMap);
    }

    /**
     * 岗位名称处理
     *
     * @param postIndicatorIdList 岗位指标id信息
     * @param appraisalObjectMap  对象信息
     * @param indicatorMap        指标map信息
     */
    private void handlerPostName(List<Long> postIndicatorIdList, Map<Long,
            List<PerfIndicatorAppraisalObject>> appraisalObjectMap,
                                 Map<Long, PerfIndicatorBaseInfoPageRespVo> indicatorMap) {
        if (CollUtil.isEmpty(postIndicatorIdList)) {
            return;
        }

        // 获取岗位信息
        Set<Long> postIds = new HashSet<>();
        for (Map.Entry<Long, List<PerfIndicatorAppraisalObject>> entry : appraisalObjectMap.entrySet()) {
            if (!postIndicatorIdList.contains(entry.getKey())) {
                continue;
            }
            entry.getValue().stream().map(PerfIndicatorAppraisalObject::getObjId).forEach(postIds::add);
        }

        if (CollUtil.isEmpty(postIds)) {
            return;
        }

        List<SysPost> sysPostList = sysPostService.listByIds(postIds);
        Map<Long, String> postMap = sysPostList.stream().collect(Collectors.toMap(SysPost::getPostId, SysPost::getPostName));

        // 赋值岗位名称信息
        for (Long indicatorId : postIndicatorIdList) {
            PerfIndicatorBaseInfoPageRespVo perfIndicatorBaseInfoPageRespVo = indicatorMap.get(indicatorId);

            List<PerfIndicatorAppraisalObject> objectList = appraisalObjectMap.get(indicatorId);
            if (CollUtil.isEmpty(objectList)) {
                continue;
            }

            // 将数据赋值给指标
            List<PerfIndicatorAppraisalObjectRespVo> perfIndicatorAppraisalObjectRespVos = Lists.newArrayList();
            Iterator<PerfIndicatorAppraisalObject> iterator = objectList.iterator();
            while (iterator.hasNext()) {
                PerfIndicatorAppraisalObject object = iterator.next();
                if (!postMap.containsKey(object.getObjId())) {
                    iterator.remove();
                    continue;
                }

                PerfIndicatorAppraisalObjectRespVo respVo = BeanUtil.copyProperties(object, PerfIndicatorAppraisalObjectRespVo.class);
                respVo.setObjName(postMap.get(object.getObjId()));
                perfIndicatorAppraisalObjectRespVos.add(respVo);
            }
            perfIndicatorBaseInfoPageRespVo.setPerfIndicatorAppraisalObjectList(perfIndicatorAppraisalObjectRespVos);
        }
    }

    /**
     * 设置部门名称
     *
     * @param deptIndicatorIdList 部门指标id
     * @param appraisalObjectMap  对象信息
     * @param indicatorMap        指标map信息
     */
    private void handlerDeptName(Collection<Long> deptIndicatorIdList, Map<Long,
            List<PerfIndicatorAppraisalObject>> appraisalObjectMap,
                                 Map<Long, PerfIndicatorBaseInfoPageRespVo> indicatorMap) {
        if (CollUtil.isEmpty(deptIndicatorIdList)) {
            return;
        }

        // 获取岗位信息
        Set<Long> deptIds = new HashSet<>();
        for (Map.Entry<Long, List<PerfIndicatorAppraisalObject>> entry : appraisalObjectMap.entrySet()) {
            if (!deptIndicatorIdList.contains(entry.getKey())) {
                continue;
            }
            entry.getValue().stream().map(PerfIndicatorAppraisalObject::getObjId).forEach(deptIds::add);
        }

        if (CollUtil.isEmpty(deptIds)) {
            return;
        }

        List<SysDept> sysPostList = sysDeptService.listByIds(deptIds);
        Map<Long, String> postMap = sysPostList.stream().collect(Collectors.toMap(SysDept::getDeptId, SysDept::getDeptName));

        // 赋值岗位名称信息
        for (Long indicatorId : deptIndicatorIdList) {
            PerfIndicatorBaseInfoPageRespVo perfIndicatorBaseInfoPageRespVo = indicatorMap.get(indicatorId);

            List<PerfIndicatorAppraisalObject> objectList = appraisalObjectMap.get(indicatorId);
            if (CollUtil.isEmpty(objectList)) {
                continue;
            }

            // 将数据赋值给指标
            List<PerfIndicatorAppraisalObjectRespVo> perfIndicatorAppraisalObjectRespVos = Lists.newArrayList();
            Iterator<PerfIndicatorAppraisalObject> iterator = objectList.iterator();
            while (iterator.hasNext()) {
                PerfIndicatorAppraisalObject object = iterator.next();
                if (!postMap.containsKey(object.getObjId())) {
                    iterator.remove();
                    continue;
                }

                PerfIndicatorAppraisalObjectRespVo respVo = BeanUtil.copyProperties(object, PerfIndicatorAppraisalObjectRespVo.class);
                respVo.setObjName(postMap.get(object.getObjId()));
                perfIndicatorAppraisalObjectRespVos.add(respVo);
            }
            perfIndicatorBaseInfoPageRespVo.setPerfIndicatorAppraisalObjectList(perfIndicatorAppraisalObjectRespVos);
        }
    }

    /**
     * 处理规则信息
     *
     * @param result 指标信息
     */
    private void setRuleInfo(PerfIndicatorBaseInfoDetailRespVo result) {
        List<PerfIndicatorAppraisalCriteria> criteriaList = perfIndicatorAppraisalCriteriaService
                .selectByIndicatorId(Collections.singletonList(result.getIndicatorId()));
        result.setPerfIndicatorAppraisalCriteriaList(criteriaList);
    }

    /**
     * 设置标签
     *
     * @param result 指标信息
     */
    private void setLabel(PerfIndicatorBaseInfoDetailRespVo result) {
        List<PerfIndicatorAppraisalLabel> labelList = perfIndicatorAppraisalLabelService
                .selectByIndicatorId(Collections.singletonList(result.getIndicatorId()));
        result.setPerfIndicatorAppraisalLabels(labelList);
    }

    /**
     * 处理考核对象信息
     *
     * @param indicatorId         指标id
     * @param appraisalObjectList 考核对象集合
     */
    private void handlerAppraisalObject(Long indicatorId, List<PerfIndicatorAppraisalObject> appraisalObjectList) {
        // 删除考核对象
        perfIndicatorAppraisalObjectService.removeByIndicatorIds(Collections.singletonList(indicatorId));
        if (CollUtil.isNotEmpty(appraisalObjectList)) {
            appraisalObjectList.forEach(indicatorAppraisalObject -> {
                indicatorAppraisalObject.setIndicatorId(indicatorId);
                indicatorAppraisalObject.setAppraisalObjectId(null);
            });
            perfIndicatorAppraisalObjectService.saveBatch(appraisalObjectList);
        }
    }

    /**
     * 处理考核标签
     *
     * @param indicatorId        指标id
     * @param appraisalLabelList 考核标签信息
     */
    private void handlerAppraisalLabel(Long indicatorId, List<PerfIndicatorAppraisalLabel> appraisalLabelList) {
        // 删除考核对象
        perfIndicatorAppraisalLabelService.removeByIndicatorIds(Collections.singletonList(indicatorId));
        if (CollUtil.isNotEmpty(appraisalLabelList)) {
            appraisalLabelList.forEach(indicatorAppraisalObject -> {
                indicatorAppraisalObject.setIndicatorId(indicatorId);
                indicatorAppraisalObject.setAppraisalLabelId(null);
            });
            perfIndicatorAppraisalLabelService.saveBatch(appraisalLabelList);
        }
    }

    /**
     * 处理考核标准信息
     *
     * @param indicatorId           指标id
     * @param appraisalCriteriaList 考核标准集合
     */
    private void handlerAppraisalCriteria(Long indicatorId, List<PerfIndicatorAppraisalCriteria> appraisalCriteriaList) {
        // 删除考核标准信息
        perfIndicatorAppraisalCriteriaService.removeByIndicatorIds(Collections.singletonList(indicatorId));

        if (CollUtil.isNotEmpty(appraisalCriteriaList)) {
            appraisalCriteriaList.forEach(indicatorAppraisalCriteria -> {
                indicatorAppraisalCriteria.setIndicatorId(indicatorId);
                indicatorAppraisalCriteria.setAppraisalCriteriaId(null);
            });
            perfIndicatorAppraisalCriteriaService.saveBatch(appraisalCriteriaList);
        }
    }

    /**
     * 设置参数
     *
     * @param reqVo 请求参数
     * @return 参数数据设置
     */
    private Page<PerfIndicatorBaseInfoPageRespVo> setParam(PerfIndicatorBaseInfoPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        if (Objects.nonNull(reqVo.getCategoryId()) && !Objects.equals(NumberConstants.LONG_ZERO, reqVo.getCategoryId())) {
            List<Long> categoryIds = perfIndicatorCategoryService
                    .selectSelfAndChildCategoryId(user.getOrgId(), Collections.singletonList(reqVo.getCategoryId()));
            if (CollUtil.isEmpty(categoryIds)) {
                return new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
            }
            reqVo.setCategoryIdList(categoryIds);
        }

        // 结束日期
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtils.addDays(reqVo.getEndDate(), NumberConstants.ONE));
        }

        return null;
    }

}
