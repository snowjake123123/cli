package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.SysPostSeqMapper;
import com.huake.erp.hr.entity.MPostSeq;
import com.huake.erp.hr.entity.SysPostSeq;
import com.huake.erp.hr.vo.req.SysPostSeqEditVo;
import com.huake.erp.hr.vo.req.SysPostSeqReqVo;
import com.huake.erp.hr.vo.req.SysPostSeqSaveVo;
import com.huake.erp.hr.vo.resp.SysPostSeqRespVo;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.model.node.ForestNodeMerger;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.BatchGetCodeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.dao.SysPostMapper;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.util.CommonSortUtil;
import com.huake.erp.user.vo.req.CommonDataVo;
import com.huake.erp.user.vo.resp.OrgTreeNode;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 岗位序列 服务实现类
 *
 * @author lwk
 * @since 2026-05-29
 */
@Service
public class SysPostSeqService extends ServiceImpl<SysPostSeqMapper, SysPostSeq> {

    private static final Integer MAXIMUM_LEVEL = 3;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private MPostSeqService mPostSeqService;

    @Resource
    private SysOrganizationService sysOrganizationService;

    @Resource
    private SysPostMapper sysPostMapper;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private BatchGetCodeService batchGetCodeService;


    public BaseResult<Page<SysPostSeqRespVo>> getPage(SysPostSeqReqVo reqVo) {
        Page<SysPostSeqRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SysPostSeqRespVo> result = baseMapper.getPage(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<SysPostSeqRespVo>> getList(SysPostSeqReqVo reqVo) {
        List<SysPostSeqRespVo> result = baseMapper.getList(reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(SysPostSeqReqVo reqVo) {
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelCreateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Boolean> add(SysPostSeqSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 编码唯一校验
        Long count = baseMapper.selectCount(Wrappers.<SysPostSeq>lambdaQuery()
                .eq(SysPostSeq::getSeqCode, saveVo.getSeqCode())
                .eq(SysPostSeq::getDeleteFlag, 0));
        if (count > 0) {
            return BaseResult.ofFail(HrErrorCode.HR_POST_SEQ_CODE_EXISTS);
        }
        if (Objects.nonNull(saveVo.getParentId()) && saveVo.getParentId() != 0L) {
            SysPostSeq parentPostSeq = getById(saveVo.getParentId());
            if (parentPostSeq == null || parentPostSeq.getEnable().equals(EnableDisableEnum.DISABLE.getValue())) {
                return BaseResult.ofFail(HrErrorCode.HR_POST_SEQ_PARENT_DISABLE);
            }
        }
        Long parentId = saveVo.getParentId() != null ? saveVo.getParentId() : 0L;
        // 层级校验，不能超过3级
        Integer level = baseMapper.judgmentLevel(parentId);
        if (level >= MAXIMUM_LEVEL) {
            return BaseResult.ofFail(HrErrorCode.HR_POST_SEQ_OVER_LEVEL_LIMIT);
        }

        SysPostSeq sysPostSeq = new SysPostSeq();
        sysPostSeq.setId(IdWorker.getId());
        sysPostSeq.setOrgId(user.getOrgId());
        sysPostSeq.setTenantId(user.getTenantId());
        sysPostSeq.setSeqName(saveVo.getSeqName());
        sysPostSeq.setParentId(saveVo.getParentId());
        sysPostSeq.setSortOrder(saveVo.getSortOrder());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.POST_SEQ, BizSourceBillTypeEnum.POST_SEQ,
                sysPostSeq.getId(), saveVo.getSeqCode(), sysPostSeq.getOrgId(), sysPostSeq.getTenantId());
        sysPostSeq.setSeqCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        sysPostSeq.setCreateBy(SecurityUtil.getCurrentUserId());
        sysPostSeq.setCreateTime(new Date());
        sysPostSeq.setUpdateBy(SecurityUtil.getCurrentUserId());
        sysPostSeq.setUpdateTime(new Date());
        sysPostSeq.setDeleteFlag(0);

        if (saveVo.getEnable() == null) {
            sysPostSeq.setEnable(0);
        } else {
            sysPostSeq.setEnable(saveVo.getEnable());
        }
        if (sysPostSeq.getParentId() == null) {
            sysPostSeq.setParentId(0L);
        }

        baseMapper.insert(sysPostSeq);
        return BaseResult.ofSuccess(true);
    }

    public BaseResult<Boolean> edit(SysPostSeqSaveVo saveVo) {
        SysPostSeq dbSeq = baseMapper.selectById(saveVo.getId());
        if (dbSeq == null || dbSeq.getDeleteFlag() == 1) {
            return BaseResult.ofFail(HrErrorCode.E72406);
        }

        if (!dbSeq.getSeqCode().equals(saveVo.getSeqCode())) {
            Long count = baseMapper.selectCount(Wrappers.<SysPostSeq>lambdaQuery()
                    .eq(SysPostSeq::getSeqCode, saveVo.getSeqCode())
                    .eq(SysPostSeq::getDeleteFlag, 0));
            if (count > 0) {
                return BaseResult.ofFail(HrErrorCode.HR_POST_SEQ_CODE_EXISTS);
            }
        }

        if (Objects.nonNull(saveVo.getParentId()) && saveVo.getParentId() != 0L) {
            SysPostSeq parentPostSeq = getById(saveVo.getParentId());
            if (parentPostSeq == null || parentPostSeq.getEnable().equals(EnableDisableEnum.DISABLE.getValue())) {
                return BaseResult.ofFail(HrErrorCode.HR_POST_SEQ_PARENT_DISABLE);
            }
        }
        // 层级校验，不能超过3级（父节点发生变化时校验）
        if (!Objects.equals(dbSeq.getParentId(), saveVo.getParentId())) {
            Long newParentId = saveVo.getParentId() != null ? saveVo.getParentId() : 0L;
            Integer level = baseMapper.judgmentLevel(newParentId);
            if (level >= MAXIMUM_LEVEL) {
                return BaseResult.ofFail(HrErrorCode.HR_POST_SEQ_OVER_LEVEL_LIMIT);
            }
            // 不能选择自己或自己的子节点作为上级节点
            List<Long> subsetIds = baseMapper.selectSubset(dbSeq.getId(), dbSeq.getOrgId());
            if (subsetIds.contains(saveVo.getParentId())) {
                return BaseResult.ofFail(ProductErrorCode.NOT_CHOOSE_MYSELF);
            }
        }

        SysPostSeq sysPostSeq = new SysPostSeq();
        sysPostSeq.setId(saveVo.getId());
        sysPostSeq.setSeqCode(saveVo.getSeqCode());
        sysPostSeq.setSeqName(saveVo.getSeqName());
        sysPostSeq.setParentId(saveVo.getParentId());
        sysPostSeq.setEnable(saveVo.getEnable());
        sysPostSeq.setSortOrder(saveVo.getSortOrder());
        sysPostSeq.setUpdateBy(SecurityUtil.getCurrentUserId());
        sysPostSeq.setUpdateTime(new Date());

        baseMapper.updateById(sysPostSeq);
        return BaseResult.ofSuccess(true);
    }

    public BaseResult<Object> delete(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.E72412);
        }
        BaseResult<Object> checkResult = checkDelete(ids);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }

    public BaseResult<Boolean> enableOrDisable(EnableOrDisableReqVo reqVo) {
        if (CollUtil.isEmpty(reqVo.getIdList()) || ObjectUtil.isNull(reqVo.getStatus())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (!EnableDisableEnum.checkValue(reqVo.getStatus())) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }

        // If disabling, check active descendants for each id (recursive)
        if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.DISABLE.getValue())) {
            for (Long id : reqVo.getIdList()) {
                SysPostSeq dbSeq = baseMapper.selectById(id);
                if (dbSeq == null) {
                    continue;
                }
                Long activeCount = baseMapper.countEnabledDescendants(id, dbSeq.getOrgId());
                if (activeCount > 0) {
                    return BaseResult.ofFailWithArgs(HrErrorCode.HR_POST_SEQ_DISABLE_HAS_ACTIVE_CHILDREN, activeCount);
                }
            }
        }

        for (Long id : reqVo.getIdList()) {
            SysPostSeq updateObj = new SysPostSeq();
            updateObj.setId(id);
            updateObj.setEnable(reqVo.getStatus());
            updateObj.setUpdateBy(SecurityUtil.getCurrentUserId());
            updateObj.setUpdateTime(new Date());
            baseMapper.updateById(updateObj);
        }

        return BaseResult.ofSuccess(true);
    }

    public BaseResult<SysPostSeqRespVo> detail(Long id) {
        // 组织参与查询条件，其它组织的数据查不到即按无数据处理
        SysPostSeqRespVo detail = baseMapper.getDetail(id, SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(detail)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(detail);
    }

    public SysPostSeqEditVo getEditData(Long id) {
        BaseResult<SysPostSeqRespVo> detailResult = detail(id);
        if (!detailResult.isSuccess() || detailResult.getData() == null) {
            return null;
        }
        SysPostSeqRespVo detail = detailResult.getData();
        SysPostSeqEditVo editVo = new SysPostSeqEditVo();
        editVo.setId(detail.getId());
        editVo.setName(detail.getSeqName());
        editVo.setParentId(detail.getParentId());
        return editVo;
    }


    public BaseResult<List<OrgTreeNode>> getTree() {
        List<SysPostSeq> list = baseMapper.selectList(Wrappers.<SysPostSeq>lambdaQuery()
                .eq(SysPostSeq::getDeleteFlag, 0)
                .orderByAsc(SysPostSeq::getSortOrder));
        List<OrgTreeNode> allNodes = list.stream().map(item -> {
            OrgTreeNode node = new OrgTreeNode();
            node.setId(item.getId());
            node.setParentId(item.getParentId());
            node.setTitle(item.getSeqName());
            return node;
        }).collect(Collectors.toList());
        return BaseResult.ofSuccess(ForestNodeMerger.merge(allNodes));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> sort(List<CommonDataVo> idList) {
        List<Long> seqIds = new ArrayList<>();
        int depth = CommonSortUtil.getCategoryIds(idList, seqIds, 0);
        if (CollUtil.isEmpty(seqIds)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 层级校验，不能超过3级
        if (depth > NumberConstants.THREE) {
            return BaseResult.ofFail(HrErrorCode.HR_POST_SEQ_OVER_LEVEL_LIMIT);
        }

        // 获取所有数据用于校验
        List<SysPostSeq> allSeqList = baseMapper.selectList(Wrappers.<SysPostSeq>lambdaQuery()
                .select(SysPostSeq::getId, SysPostSeq::getSeqName, SysPostSeq::getParentId)
                .eq(SysPostSeq::getDeleteFlag, 0)
                .orderByAsc(SysPostSeq::getParentId).orderByAsc(SysPostSeq::getSortOrder));
        Map<Long, Long> seqMap = allSeqList.stream()
                .collect(Collectors.toMap(SysPostSeq::getId, SysPostSeq::getParentId));

        // 校验传入的节点是否存在
        long count = seqIds.stream().filter(seqId -> !seqMap.containsKey(seqId)).count();
        if (count > 0) {
            return BaseResult.ofFail(HrErrorCode.E72406);
        }

        // 递归构建更新列表
        Map<Long, Integer> sortMap = new HashMap<>();
        List<SysPostSeq> updateList = buildSortList(idList, 0L, seqMap, sortMap);

        // 批量更新
        if (CollUtil.isNotEmpty(updateList)) {
            this.updateBatchById(updateList, 1000);
        }
        return BaseResult.ofSuccess(true);
    }

    private List<SysPostSeq> buildSortList(List<CommonDataVo> idList, Long parentId,
                                           Map<Long, Long> seqMap, Map<Long, Integer> sortMap) {
        List<SysPostSeq> updateList = new ArrayList<>();
        if (CollUtil.isEmpty(idList)) {
            return updateList;
        }

        for (int i = 0; i < idList.size(); i++) {
            SysPostSeq seq = new SysPostSeq();
            seq.setId(idList.get(i).getId());
            seq.setParentId(parentId);
            seq.setSortOrder(i + 1);
            seq.setUpdateBy(SecurityUtil.getCurrentUserId());
            seq.setUpdateTime(new Date());
            updateList.add(seq);

            // 从 map 中移除已处理的节点
            seqMap.remove(seq.getId());
            // 记录排序号
            sortMap.put(parentId, i + 1);

            // 递归处理子节点
            if (CollUtil.isNotEmpty(idList.get(i).getChildList())) {
                updateList.addAll(buildSortList(idList.get(i).getChildList(), seq.getId(), seqMap, sortMap));
            }
        }
        return updateList;
    }

    private void updateSortAndParent(List<CommonDataVo> idList, Long parentId) {
        if (CollectionUtils.isEmpty(idList)) {
            return;
        }
        for (int i = 0; i < idList.size(); i++) {
            CommonDataVo node = idList.get(i);
            SysPostSeq updateObj = new SysPostSeq();
            updateObj.setId(node.getId());
            updateObj.setParentId(parentId);
            updateObj.setSortOrder(i + 1);
            updateObj.setUpdateBy(SecurityUtil.getCurrentUserId());
            updateObj.setUpdateTime(new Date());
            baseMapper.updateById(updateObj);

            if (CollectionUtils.isNotEmpty(node.getChildList())) {
                updateSortAndParent(node.getChildList(), node.getId());
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> copyPresetData() {
        // 1. 获取所有的有效预置数据
        List<MPostSeq> presetList = mPostSeqService.list(new LambdaQueryWrapper<MPostSeq>()
                .eq(MPostSeq::getDeleteFlag, 0));
        if (CollUtil.isEmpty(presetList)) {
            return BaseResult.ofSuccess(true);
        }

        // 2. 获取所有的组织
        List<SysOrganization> allOrgs = sysOrganizationService.getAllOrganization();
        if (CollUtil.isEmpty(allOrgs)) {
            return BaseResult.ofSuccess(true);
        }

        threadPoolTaskExecutor.execute(() -> {
            // 3. 构建预置ID到新ID的映射（每个组织独立一套映射）
            for (SysOrganization org : allOrgs) {
                // 4. 双层循环，为每个组织组装数据
                List<SysPostSeq> batchInsertList = new ArrayList<>();
                Map<Long, Long> presetIdToNewId = new HashMap<>();
                Set<BizBillIdAndBillCode> billIdAndBillCodes = new HashSet<>();
                // 第一轮：生成新ID并建立映射
                for (MPostSeq preset : presetList) {
                    Long newId = IdWorker.getId();
                    presetIdToNewId.put(preset.getId(), newId);
                    BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                    bill.setBillId(newId);
                    billIdAndBillCodes.add(bill);
                }
                BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.POST_SEQ, BizSourceBillTypeEnum.POST_SEQ,
                        org.getOrgId(), org.getTenantId(), billIdAndBillCodes);
                Set<BizBillIdAndBillCode> bizBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(paramVo);
                Map<Long, String> billCodeMap = bizBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
                // 第二轮：组装数据，parentId 通过映射转换
                for (MPostSeq preset : presetList) {
                    SysPostSeq postSeq = new SysPostSeq();
                    Long newId = presetIdToNewId.get(preset.getId());
                    postSeq.setId(newId);
                    postSeq.setSeqCode(billCodeMap.get(newId));
                    postSeq.setSeqName(preset.getSeqName());
                    // 通过映射转换 parentId，根节点的 parentId(0/null) 保持不变
                    Long newParentId = presetIdToNewId.getOrDefault(preset.getParentId(), preset.getParentId() != null ? preset.getParentId() : 0L);
                    postSeq.setParentId(newParentId);
                    postSeq.setEnable(preset.getEnable());
                    postSeq.setSortOrder(preset.getSortOrder());
                    postSeq.setCreateTime(new Date());
                    postSeq.setUpdateTime(new Date());
                    postSeq.setCreateBy(-1L);
                    postSeq.setUpdateBy(-1L);
                    postSeq.setDeleteFlag(0);

                    // 设置组织和租户
                    postSeq.setOrgId(org.getOrgId());
                    postSeq.setTenantId(org.getTenantId());
                    batchInsertList.add(postSeq);
                }
                // 5. 分批批量插入
                if (CollUtil.isNotEmpty(batchInsertList)) {
                    Lists.partition(batchInsertList, 1000).forEach(baseMapper::insertBatch);
                }
            }
        });
        return BaseResult.ofSuccess(true);
    }

    public BaseResult<Object> checkDelete(List<Long> ids) {
        for (Long id : ids) {
            Long childrenCount = baseMapper.selectCount(Wrappers.<SysPostSeq>lambdaQuery()
                    .eq(SysPostSeq::getParentId, id)
                    .eq(SysPostSeq::getDeleteFlag, 0));
            if (childrenCount > 0) {
                return BaseResult.ofFail(HrErrorCode.HR_POST_SEQ_HAS_CHILDREN);
            }

            // Check post references
            Long postCount = sysPostMapper.selectCount(Wrappers.<SysPost>lambdaQuery()
                    .eq(SysPost::getPostSeqId, id)
                    .eq(SysPost::getDeleteFlag, 0));
            if (postCount > 0) {
                return BaseResult.ofFail(HrErrorCode.HR_POST_SEQ_REFERENCED);
            }
        }
        return BaseResult.ofSuccess();
    }

    @ReflectionMethod
    public BaseResult<Object> initData(Long tenantId, Long orgId) {
        // 1. 获取所有的有效预置数据
        List<MPostSeq> presetList = mPostSeqService.list(new LambdaQueryWrapper<MPostSeq>()
                .eq(MPostSeq::getDeleteFlag, 0));
        if (CollUtil.isEmpty(presetList)) {
            return BaseResult.ofSuccess(true);
        }
        // 3. 准备批量插入的集合
        List<SysPostSeq> batchInsertList = new ArrayList<>();
        Map<Long, Long> presetIdToNewId = new HashMap<>();
        // 第一轮：生成新ID并建立映射
        for (MPostSeq preset : presetList) {
            Long newId = IdWorker.getId();
            presetIdToNewId.put(preset.getId(), newId);
        }
        // 4. 双层循环，为每个组织组装数据
        for (MPostSeq preset : presetList) {
            SysPostSeq postSeq = new SysPostSeq();
            postSeq.setId(presetIdToNewId.get(preset.getId()));
            // 使用编码生成服务生成序列编码
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.POST_SEQ, BizSourceBillTypeEnum.POST_SEQ,
                    postSeq.getId(), null, orgId, tenantId);
            postSeq.setSeqCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
            postSeq.setSeqName(preset.getSeqName());
            // 通过映射转换 parentId，根节点的 parentId(0/null) 保持不变
            Long newParentId = presetIdToNewId.getOrDefault(preset.getParentId(), preset.getParentId() != null ? preset.getParentId() : 0L);
            postSeq.setParentId(newParentId);
            postSeq.setEnable(preset.getEnable());
            postSeq.setSortOrder(preset.getSortOrder());
            postSeq.setCreateTime(new Date());
            postSeq.setUpdateTime(new Date());
            postSeq.setCreateBy(SecurityUtil.getCurrentUserId());
            postSeq.setUpdateBy(SecurityUtil.getCurrentUserId());
            postSeq.setDeleteFlag(0);
            // 设置组织和租户
            postSeq.setOrgId(orgId);
            postSeq.setTenantId(tenantId);
            batchInsertList.add(postSeq);
        }

        // 5. 统一批量插入
        if (CollUtil.isNotEmpty(batchInsertList)) {
            Lists.partition(batchInsertList, 1000).forEach(baseMapper::insertBatch);
        }
        return BaseResult.ofSuccess();
    }
}
