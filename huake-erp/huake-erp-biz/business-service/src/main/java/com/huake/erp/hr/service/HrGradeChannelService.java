package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrGradeChannelMapper;
import com.huake.erp.hr.entity.HrGradeChannel;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.MGradeChannel;
import com.huake.erp.hr.entity.MGradeLevel;
import com.huake.erp.hr.enums.HrGradeChannelCategoryEnum;
import com.huake.erp.hr.vo.req.HrGradeChannelCheckNameVo;
import com.huake.erp.hr.vo.req.HrGradeChannelEditVo;
import com.huake.erp.hr.vo.req.HrGradeChannelReqVo;
import com.huake.erp.hr.vo.req.HrGradeChannelSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeChannelRespVo;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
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
import com.huake.erp.user.entity.SysOrganization;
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
 * 职级通道 服务实现类
 *
 * @author lwk
 * @since 2026-05-29
 */
@Service
public class HrGradeChannelService extends ServiceImpl<HrGradeChannelMapper, HrGradeChannel> {

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private MGradeChannelService mGradeChannelService;

    @Resource
    private SysOrganizationService sysOrganizationService;

    @Resource
    private HrGradeLevelService hrGradeLevelService;

    @Resource
    private MGradeLevelService mGradeLevelService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private BatchGetCodeService batchGetCodeService;


    public BaseResult<Page<HrGradeChannelRespVo>> getPage(HrGradeChannelReqVo reqVo) {
        buildPageReq(reqVo);
        Page<HrGradeChannelRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrGradeChannelRespVo> result = baseMapper.getPage(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<HrGradeChannelRespVo>> getList(HrGradeChannelReqVo reqVo) {
        buildPageReq(reqVo);
        List<HrGradeChannelRespVo> result = baseMapper.getList(reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<DownListVo>> funnelCreateBy(HrGradeChannelReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DownListVo> result = baseMapper.funnelCreateBy(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Object> add(HrGradeChannelSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        HrGradeChannelCheckNameVo checkNameVo = new HrGradeChannelCheckNameVo();
        checkNameVo.setId(saveVo.getId());
        checkNameVo.setChannelName(saveVo.getChannelName());

        BaseResult<Object> result = checkName(checkNameVo, user);
        if (!result.isSuccess()) {
            return result;
        }
        if (Objects.nonNull(saveVo.getParentId()) && saveVo.getParentId() != 0L) {
            HrGradeChannel parentGradeChannel = getById(saveVo.getParentId());
            if (parentGradeChannel == null || parentGradeChannel.getEnable().equals(EnableDisableEnum.DISABLE.getValue())) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_PARENT_DISABLE);
            }
        } else {
            // 数量校验，一个组织下最多10个顶级通道
            Long topLevelCount = baseMapper.selectCount(Wrappers.<HrGradeChannel>lambdaQuery()
                    .eq(HrGradeChannel::getOrgId, user.getOrgId())
                    .eq(HrGradeChannel::getEnable, EnableDisableEnum.ENABLE.getValue())
                    .eq(HrGradeChannel::getParentId, 0L)
                    .eq(HrGradeChannel::getDeleteFlag, 0));
            if (topLevelCount >= NumberConstants.TEN) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_OVER_COUNT_LIMIT);
            }
        }
        // 层级校验，不能超过3级
        Long parentId = saveVo.getParentId() != null ? saveVo.getParentId() : 0L;
        Integer level = baseMapper.judgmentLevel(parentId);
        if (level >= NumberConstants.THREE) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_OVER_LEVEL_LIMIT);
        }

        HrGradeChannel hrGradeChannel = new HrGradeChannel();
        hrGradeChannel.setId(IdWorker.getId());
        hrGradeChannel.setOrgId(user.getOrgId());
        hrGradeChannel.setTenantId(user.getTenantId());
        hrGradeChannel.setChannelName(saveVo.getChannelName());
        hrGradeChannel.setChannelMark(saveVo.getChannelMark());
        hrGradeChannel.setChannelCategory(saveVo.getChannelCategory());
        hrGradeChannel.setParentId(saveVo.getParentId());
        hrGradeChannel.setSortOrder(saveVo.getSortOrder());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.GRADE_CHANNEL, BizSourceBillTypeEnum.GRADE_CHANNEL,
                hrGradeChannel.getId(), saveVo.getChannelCode(), hrGradeChannel.getOrgId(), hrGradeChannel.getTenantId());
        hrGradeChannel.setChannelCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        hrGradeChannel.setCreateBy(SecurityUtil.getCurrentUserId());
        hrGradeChannel.setCreateTime(new Date());
        hrGradeChannel.setUpdateBy(SecurityUtil.getCurrentUserId());
        hrGradeChannel.setUpdateTime(new Date());
        hrGradeChannel.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());

        if (saveVo.getEnable() == null) {
            hrGradeChannel.setEnable(0);
        } else {
            hrGradeChannel.setEnable(saveVo.getEnable());
        }
        if (hrGradeChannel.getParentId() == null) {
            hrGradeChannel.setParentId(0L);
        }

        baseMapper.insert(hrGradeChannel);
        return BaseResult.ofSuccess(true);
    }

    public BaseResult<Object> checkName(HrGradeChannelCheckNameVo checkNameVo, SecurityUserInfo user) {
        // 名称唯一校验
        LambdaQueryWrapper<HrGradeChannel> wrappers = Wrappers.<HrGradeChannel>lambdaQuery()
                .eq(HrGradeChannel::getChannelName, checkNameVo.getChannelName())
                .eq(HrGradeChannel::getOrgId, user.getOrgId())
                .eq(HrGradeChannel::getDeleteFlag, 0);
        if (!BizCommonCheckUtils.isNewOrder(checkNameVo.getId())) {
            wrappers.ne(HrGradeChannel::getId, checkNameVo.getId());
        }
        Long nameCount = baseMapper.selectCount(wrappers);
        if (nameCount > 0) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_NAME_EXISTS);
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> edit(HrGradeChannelSaveVo saveVo) {
        HrGradeChannel dbChannel = baseMapper.selectById(saveVo.getId());
        if (dbChannel == null || dbChannel.getDeleteFlag() == 1) {
            return BaseResult.ofFail(HrErrorCode.E72406);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        HrGradeChannelCheckNameVo checkNameVo = new HrGradeChannelCheckNameVo();
        checkNameVo.setId(saveVo.getId());
        checkNameVo.setChannelName(saveVo.getChannelName());
        BaseResult<Object> result = checkName(checkNameVo, user);
        if (!result.isSuccess()) {
            return result;
        }
        if (Objects.nonNull(saveVo.getParentId()) && saveVo.getParentId() != 0L) {
            HrGradeChannel parentGradeChannel = getById(saveVo.getParentId());
            if (parentGradeChannel == null || parentGradeChannel.getEnable().equals(EnableDisableEnum.DISABLE.getValue())) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_PARENT_DISABLE);
            }
        } else {
            if (dbChannel.getParentId() != 0L) {
                // 从子通道变为顶级通道时，校验顶级通道数量
                Long topLevelCount = baseMapper.selectCount(Wrappers.<HrGradeChannel>lambdaQuery()
                        .eq(HrGradeChannel::getOrgId, user.getOrgId())
                        .eq(HrGradeChannel::getEnable, EnableDisableEnum.ENABLE.getValue())
                        .eq(HrGradeChannel::getParentId, 0L)
                        .eq(HrGradeChannel::getDeleteFlag, 0));
                if (topLevelCount >= NumberConstants.TEN) {
                    return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_OVER_COUNT_LIMIT);
                }
            }
        }
        // 层级校验，不能超过3级（父节点发生变化时校验）
        if (!Objects.equals(dbChannel.getParentId(), saveVo.getParentId())) {
            Long newParentId = saveVo.getParentId() != null ? saveVo.getParentId() : 0L;
            Integer level = baseMapper.judgmentLevel(newParentId);
            if (level >= NumberConstants.THREE) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_OVER_LEVEL_LIMIT);
            }
            // 不能选择自己或自己的子节点作为上级节点
            List<Long> subsetIds = baseMapper.selectSubset(dbChannel.getId(), dbChannel.getOrgId());
            if (subsetIds.contains(saveVo.getParentId())) {
                return BaseResult.ofFail(ProductErrorCode.NOT_CHOOSE_MYSELF);
            }
        }

        HrGradeChannel hrGradeChannel = new HrGradeChannel();
        hrGradeChannel.setId(saveVo.getId());
        hrGradeChannel.setChannelCode(saveVo.getChannelCode());
        hrGradeChannel.setChannelName(saveVo.getChannelName());
        hrGradeChannel.setChannelMark(saveVo.getChannelMark());
        hrGradeChannel.setChannelCategory(saveVo.getChannelCategory());
        hrGradeChannel.setParentId(saveVo.getParentId());
        hrGradeChannel.setEnable(saveVo.getEnable());
        hrGradeChannel.setSortOrder(saveVo.getSortOrder());
        hrGradeChannel.setUpdateBy(user.getUserId());
        hrGradeChannel.setUpdateTime(new Date());

        baseMapper.updateById(hrGradeChannel);

        // 通道代码(channelMark)变更时，同步更新下属职级的代码和完整代码
        if (!Objects.equals(dbChannel.getChannelMark(), saveVo.getChannelMark())) {
            hrGradeLevelService.syncChannelMark(saveVo.getId(), saveVo.getChannelMark());
        }

        return BaseResult.ofSuccess();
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
        if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.DISABLE.getValue())) {
            for (Long id : reqVo.getIdList()) {
                HrGradeChannel dbChannel = baseMapper.selectById(id);
                if (dbChannel == null) {
                    continue;
                }
                Long activeCount = baseMapper.countEnabledDescendants(id, dbChannel.getOrgId());
                if (activeCount > 0) {
                    return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_CHANNEL_DISABLE_HAS_ACTIVE_CHILDREN, activeCount);
                }
            }
        } else if (Objects.equals(reqVo.getStatus(), EnableDisableEnum.ENABLE.getValue())) {
            List<HrGradeChannel> hrGradeChannels = baseMapper.selectByIds(reqVo.getIdList());
            long count = hrGradeChannels.stream().filter(hrGradeChannel -> hrGradeChannel.getParentId().equals(0L)).count();
            SecurityUserInfo user = SecurityUtil.getUser();
            // 从子通道变为顶级通道时，校验顶级通道数量
            Long topLevelCount = baseMapper.selectCount(Wrappers.<HrGradeChannel>lambdaQuery()
                    .eq(HrGradeChannel::getOrgId, user.getOrgId())
                    .eq(HrGradeChannel::getEnable, EnableDisableEnum.ENABLE.getValue())
                    .eq(HrGradeChannel::getParentId, 0L)
                    .eq(HrGradeChannel::getDeleteFlag, 0));
            if (topLevelCount + count > NumberConstants.TEN) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_OVER_COUNT_LIMIT);
            }
        }

        for (Long id : reqVo.getIdList()) {
            HrGradeChannel updateObj = new HrGradeChannel();
            updateObj.setId(id);
            updateObj.setEnable(reqVo.getStatus());
            updateObj.setUpdateBy(SecurityUtil.getCurrentUserId());
            updateObj.setUpdateTime(new Date());
            baseMapper.updateById(updateObj);
        }

        return BaseResult.ofSuccess(true);
    }

    public BaseResult<HrGradeChannelRespVo> detail(Long id) {
        // 组织参与查询条件，其它组织的数据查不到即按无数据处理
        HrGradeChannelRespVo detail = baseMapper.getDetail(id, SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(detail)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(detail);
    }

    public HrGradeChannelEditVo getEditData(Long id) {
        BaseResult<HrGradeChannelRespVo> detailResult = detail(id);
        if (!detailResult.isSuccess() || detailResult.getData() == null) {
            return null;
        }
        HrGradeChannelRespVo detail = detailResult.getData();
        HrGradeChannelEditVo editVo = new HrGradeChannelEditVo();
        editVo.setId(detail.getId());
        editVo.setName(detail.getChannelName());
        editVo.setRemark(detail.getChannelMark());
        return editVo;
    }


    public BaseResult<List<OrgTreeNode>> getTree() {
        List<HrGradeChannel> list = baseMapper.selectList(Wrappers.<HrGradeChannel>lambdaQuery()
                .eq(HrGradeChannel::getDeleteFlag, 0)
                .orderByAsc(HrGradeChannel::getSortOrder));
        List<OrgTreeNode> allNodes = list.stream().map(item -> {
            OrgTreeNode node = new OrgTreeNode();
            node.setId(item.getId());
            node.setParentId(item.getParentId());
            node.setTitle(item.getChannelName());
            return node;
        }).collect(Collectors.toList());

        return BaseResult.ofSuccess(ForestNodeMerger.merge(allNodes));
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> sort(List<CommonDataVo> idList) {
        List<Long> channelIds = new ArrayList<>();
        int depth = CommonSortUtil.getCategoryIds(idList, channelIds, 0);
        if (CollUtil.isEmpty(channelIds)) {
            return BaseResult.ofSuccess(true);
        }
        // 层级校验，不能超过3级
        if (depth > NumberConstants.THREE) {
            return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_OVER_LEVEL_LIMIT);
        }

        // 获取所有数据用于校验
        List<HrGradeChannel> allChannelList = baseMapper.selectList(Wrappers.<HrGradeChannel>lambdaQuery()
                .select(HrGradeChannel::getId, HrGradeChannel::getChannelName, HrGradeChannel::getParentId)
                .eq(HrGradeChannel::getDeleteFlag, 0)
                .orderByAsc(HrGradeChannel::getParentId).orderByAsc(HrGradeChannel::getSortOrder));
        Map<Long, Long> channelMap = allChannelList.stream()
                .collect(Collectors.toMap(HrGradeChannel::getId, HrGradeChannel::getParentId));

        // 校验传入的节点是否存在
        long count = channelIds.stream().filter(channelId -> !channelMap.containsKey(channelId)).count();
        if (count > 0) {
            return BaseResult.ofFail(HrErrorCode.E72406);
        }

        // 递归构建更新列表
        Map<Long, Integer> sortMap = new HashMap<>();
        List<HrGradeChannel> updateList = buildSortList(idList, 0L, channelMap, sortMap);

        // 批量更新
        if (CollUtil.isNotEmpty(updateList)) {
            this.updateBatchById(updateList, 1000);
        }
        return BaseResult.ofSuccess(true);
    }

    private List<HrGradeChannel> buildSortList(List<CommonDataVo> idList, Long parentId,
                                               Map<Long, Long> channelMap, Map<Long, Integer> sortMap) {
        List<HrGradeChannel> updateList = new ArrayList<>();
        if (CollUtil.isEmpty(idList)) {
            return updateList;
        }

        for (int i = 0; i < idList.size(); i++) {
            HrGradeChannel channel = new HrGradeChannel();
            channel.setId(idList.get(i).getId());
            channel.setParentId(parentId);
            channel.setSortOrder(i + 1);
            channel.setUpdateBy(SecurityUtil.getCurrentUserId());
            channel.setUpdateTime(new Date());
            updateList.add(channel);

            // 从 map 中移除已处理的节点
            channelMap.remove(channel.getId());
            // 记录排序号
            sortMap.put(parentId, i + 1);

            // 递归处理子节点
            if (CollUtil.isNotEmpty(idList.get(i).getChildList())) {
                updateList.addAll(buildSortList(idList.get(i).getChildList(), channel.getId(), channelMap, sortMap));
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
            HrGradeChannel updateObj = new HrGradeChannel();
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
        // 1. 获取所有的有效预置通道数据
        List<MGradeChannel> presetChannelList = mGradeChannelService.list(new LambdaQueryWrapper<MGradeChannel>()
                .eq(MGradeChannel::getDeleteFlag, 0)
                .orderByDesc(MGradeChannel::getId));
        if (CollUtil.isEmpty(presetChannelList)) {
            return BaseResult.ofSuccess(true);
        }

        // 2. 获取所有的有效预置职级数据
        List<MGradeLevel> presetLevelList = mGradeLevelService.list(new LambdaQueryWrapper<MGradeLevel>()
                .eq(MGradeLevel::getDeleteFlag, 0)
                .orderByDesc(MGradeLevel::getId));

        // 3. 获取所有的组织
        List<SysOrganization> allOrgs = sysOrganizationService.getAllOrganization();
        if (CollUtil.isEmpty(allOrgs)) {
            return BaseResult.ofSuccess(true);
        }
        threadPoolTaskExecutor.execute(() -> {
            for (SysOrganization org : allOrgs) {
                // 4. 构建预置ID到新ID的映射（每个组织独立一套映射）
                List<HrGradeChannel> channelBatchList = new ArrayList<>();
                List<HrGradeLevel> levelBatchList = new ArrayList<>();
                Set<BizBillIdAndBillCode> channelBillCodes = new HashSet<>();
                Map<Long, Long> presetIdToNewId = new HashMap<>();
                // 第一轮：生成通道新ID并建立映射
                for (MGradeChannel preset : presetChannelList) {
                    Long newId = IdWorker.getId();
                    presetIdToNewId.put(preset.getId(), newId);
                    BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                    bill.setBillId(newId);
                    channelBillCodes.add(bill);
                }
                BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.GRADE_CHANNEL, BizSourceBillTypeEnum.GRADE_CHANNEL,
                        org.getOrgId(), org.getTenantId(), channelBillCodes);
                Set<BizBillIdAndBillCode> bizBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(paramVo);
                Map<Long, String> billCodeMap = bizBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
                // 第二轮：组装通道数据，parentId 通过映射转换
                for (MGradeChannel preset : presetChannelList) {
                    HrGradeChannel channel = new HrGradeChannel();
                    Long newId = presetIdToNewId.get(preset.getId());
                    channel.setId(newId);
                    channel.setChannelCode(billCodeMap.get(newId));
                    channel.setChannelName(preset.getChannelName());
                    channel.setChannelMark(preset.getChannelMark());
                    // 预置表无通道类别字段，按通道代码映射：P-专业类 M-管理类 T-技术类 H-合伙类
                    HrGradeChannelCategoryEnum categoryEnum = HrGradeChannelCategoryEnum.getByMark(preset.getChannelMark());
                    channel.setChannelCategory(categoryEnum == null ? null : categoryEnum.getValue());
                    Long newParentId = presetIdToNewId.getOrDefault(preset.getParentId(), preset.getParentId() != null ? preset.getParentId() : 0L);
                    channel.setParentId(newParentId);
                    channel.setEnable(preset.getEnable());
                    channel.setSortOrder(preset.getSortOrder());
                    channel.setCreateTime(new Date());
                    channel.setUpdateTime(new Date());
                    channel.setCreateBy(-1L);
                    channel.setUpdateBy(-1L);
                    channel.setDeleteFlag(0);
                    channel.setOrgId(org.getOrgId());
                    channel.setTenantId(org.getTenantId());
                    channelBatchList.add(channel);
                }

                // 第三轮：组装职级数据，channelId 通过映射转换
                if (CollUtil.isNotEmpty(presetLevelList)) {
                    Set<BizBillIdAndBillCode> gradeBillCodes = new HashSet<>();
                    Map<Long, Long> gradeIdToNewId = new HashMap<>();
                    for (MGradeLevel preset : presetLevelList) {
                        Long newId = IdWorker.getId();
                        gradeIdToNewId.put(preset.getId(), newId);
                        BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                        bill.setBillId(newId);
                        gradeBillCodes.add(bill);
                    }
                    BatchGeneratorCodeParamVo gradeParamVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.GRADE_LEVEL, BizSourceBillTypeEnum.GRADE_LEVEL,
                            org.getOrgId(), org.getTenantId(), gradeBillCodes);
                    Set<BizBillIdAndBillCode> gradeBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(gradeParamVo);
                    Map<Long, String> gradeCodeMap = gradeBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
                    for (MGradeLevel preset : presetLevelList) {
                        Long newChannelId = presetIdToNewId.get(preset.getChannelId());
                        if (newChannelId == null) {
                            continue;
                        }
                        HrGradeLevel level = new HrGradeLevel();
                        Long newGradeId = gradeIdToNewId.get(preset.getId());
                        level.setId(newGradeId);
                        level.setLevelCode(gradeCodeMap.get(newGradeId));
                        level.setLevelName(preset.getLevelName());
                        level.setLevelMark(preset.getLevelMark());
                        level.setMarkNum(preset.getMarkNum());
                        level.setLevelFullMark(preset.getLevelFullMark());
                        level.setChannelId(newChannelId);
                        level.setLevelRank(preset.getLevelRank());
                        level.setEnable(preset.getEnable());
                        level.setCreateTime(new Date());
                        level.setUpdateTime(new Date());
                        level.setCreateBy(-1L);
                        level.setUpdateBy(-1L);
                        level.setDeleteFlag(0);
                        level.setOrgId(org.getOrgId());
                        level.setTenantId(org.getTenantId());
                        levelBatchList.add(level);
                    }
                }
                // 5. 分批批量插入通道
                if (CollUtil.isNotEmpty(channelBatchList)) {
                    baseMapper.insertBatch(channelBatchList);
                }
                // 6. 分批批量插入职级
                if (CollUtil.isNotEmpty(levelBatchList)) {
                    hrGradeLevelService.insertBatch(levelBatchList);
                }
            }
        });
        return BaseResult.ofSuccess(true);
    }

    private void buildPageReq(HrGradeChannelReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getOrgId() == null) {
            reqVo.setOrgId(user.getOrgId());
        }
    }

    public BaseResult<Object> checkDelete(List<Long> ids) {
        for (Long id : ids) {
            HrGradeChannel dbChannel = baseMapper.selectById(id);
            if (dbChannel == null || dbChannel.getDeleteFlag() == 1) {
                continue;
            }

            Long childrenCount = baseMapper.selectCount(Wrappers.<HrGradeChannel>lambdaQuery()
                    .eq(HrGradeChannel::getParentId, id)
                    .eq(HrGradeChannel::getDeleteFlag, 0));
            if (childrenCount > 0) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_HAS_CHILDREN);
            }

            // Check associated levels
            Long levelCount = hrGradeLevelService.count(Wrappers.<HrGradeLevel>lambdaQuery()
                    .eq(HrGradeLevel::getChannelId, id)
                    .eq(HrGradeLevel::getDeleteFlag, 0));
            if (levelCount > 0) {
                return BaseResult.ofFail(HrErrorCode.HR_GRADE_CHANNEL_HAS_LEVELS);
            }
        }
        return BaseResult.ofSuccess();
    }

    @ReflectionMethod
    public BaseResult<Object> initData(Long tenantId, Long orgId) {
        // 1. 获取所有的有效预置通道数据
        List<MGradeChannel> presetChannelList = mGradeChannelService.list(new LambdaQueryWrapper<MGradeChannel>()
                .eq(MGradeChannel::getDeleteFlag, 0)
                .orderByDesc(MGradeChannel::getId));
        if (CollUtil.isEmpty(presetChannelList)) {
            return BaseResult.ofSuccess(true);
        }

        // 2. 获取所有的有效预置职级数据
        List<MGradeLevel> presetLevelList = mGradeLevelService.list(new LambdaQueryWrapper<MGradeLevel>()
                .eq(MGradeLevel::getDeleteFlag, 0)
                .orderByDesc(MGradeLevel::getId));

        // 3. 构建预置ID到新ID的映射（每个组织独立一套映射）
        List<HrGradeChannel> channelBatchList = new ArrayList<>();
        List<HrGradeLevel> levelBatchList = new ArrayList<>();
        Map<Long, Long> presetIdToNewId = new HashMap<>();
        // 第一轮：生成通道新ID并建立映射
        for (MGradeChannel preset : presetChannelList) {
            Long newId = IdWorker.getId();
            presetIdToNewId.put(preset.getId(), newId);
        }
        // 第二轮：组装通道数据，parentId 通过映射转换
        for (MGradeChannel preset : presetChannelList) {
            HrGradeChannel channel = new HrGradeChannel();
            channel.setId(presetIdToNewId.get(preset.getId()));
            // 使用编码生成服务生成通道编码
            GeneratorCodeParamVo channelParamVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.GRADE_CHANNEL, BizSourceBillTypeEnum.GRADE_CHANNEL,
                    channel.getId(), null, orgId, tenantId);
            channel.setChannelCode(sysCodeRuleBillService.getCodeAndValidRepeat(channelParamVo));
            channel.setChannelName(preset.getChannelName());
            channel.setChannelMark(preset.getChannelMark());
            // 预置表无通道类别字段，按通道代码映射：P-专业类 M-管理类 T-技术类 H-合伙类
            HrGradeChannelCategoryEnum categoryEnum = HrGradeChannelCategoryEnum.getByMark(preset.getChannelMark());
            channel.setChannelCategory(categoryEnum == null ? null : categoryEnum.getValue());
            Long newParentId = presetIdToNewId.getOrDefault(preset.getParentId(), preset.getParentId() != null ? preset.getParentId() : 0L);
            channel.setParentId(newParentId);
            channel.setEnable(preset.getEnable());
            channel.setSortOrder(preset.getSortOrder());
            channel.setCreateTime(new Date());
            channel.setUpdateTime(new Date());
            channel.setCreateBy(-1L);
            channel.setUpdateBy(-1L);
            channel.setDeleteFlag(0);
            channel.setOrgId(orgId);
            channel.setTenantId(tenantId);
            channelBatchList.add(channel);
        }

        // 第三轮：组装职级数据，channelId 通过映射转换
        if (CollUtil.isNotEmpty(presetLevelList)) {
            for (MGradeLevel preset : presetLevelList) {
                Long newChannelId = presetIdToNewId.get(preset.getChannelId());
                if (newChannelId == null) {
                    continue;
                }
                HrGradeLevel level = new HrGradeLevel();
                level.setId(IdWorker.getId());
                // 使用编码生成服务生成职级编码
                GeneratorCodeParamVo levelParamVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.GRADE_LEVEL, BizSourceBillTypeEnum.GRADE_LEVEL,
                        level.getId(), null, orgId, tenantId);
                level.setLevelCode(sysCodeRuleBillService.getCodeAndValidRepeat(levelParamVo));
                level.setLevelName(preset.getLevelName());
                level.setLevelMark(preset.getLevelMark());
                level.setMarkNum(preset.getMarkNum());
                level.setLevelFullMark(preset.getLevelFullMark());
                level.setChannelId(newChannelId);
                level.setLevelRank(preset.getLevelRank());
                level.setEnable(preset.getEnable());
                level.setCreateTime(new Date());
                level.setUpdateTime(new Date());
                level.setCreateBy(-1L);
                level.setUpdateBy(-1L);
                level.setDeleteFlag(0);
                level.setOrgId(orgId);
                level.setTenantId(tenantId);
                levelBatchList.add(level);
            }
        }

        // 5. 统一批量插入通道
        if (CollUtil.isNotEmpty(channelBatchList)) {
            Lists.partition(channelBatchList, 1000).forEach(baseMapper::insertBatch);
        }
        // 6. 分批批量插入职级
        if (CollUtil.isNotEmpty(levelBatchList)) {
            Lists.partition(levelBatchList, 1000).forEach(hrGradeLevelService::insertBatch);
        }
        return BaseResult.ofSuccess();
    }
}
