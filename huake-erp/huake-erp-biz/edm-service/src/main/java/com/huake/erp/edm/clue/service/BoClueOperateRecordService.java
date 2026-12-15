package com.huake.erp.edm.clue.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bo.dto.BoClueOperateRecordDto;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.entity.BoClueOperateRecord;
import com.huake.erp.bo.enums.BoReleaseTypeEnum;
import com.huake.erp.bo.vo.BoClueOperateRecordVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmCustomerBaseTwoService;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.edm.clue.dao.BoClueOperateRecordMapper;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.edm.clue.service.BoClueBaseService.isRoleDataPermission;

/**
 * @Author: rex
 * @Description: 线索分配表 impl
 * @Date: 2025-03-05
 */
@Slf4j
@Service("boClueOperateRecordService")
public class BoClueOperateRecordService extends ServiceImpl<BoClueOperateRecordMapper, BoClueOperateRecord> {

    @Resource
    private CrmCustomerBaseTwoService customerBaseTwoService;

    @Resource
    private BoClueBaseService boClueBaseService;

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysUserAuthScopeService userAuthScopeService;

    public Page<BoClueOperateRecordVo> list(BoClueOperateRecordDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setCommon(reqDto);
        handleCustomerStatusList(reqDto);
        Page<BoClueOperateRecordVo> list = baseMapper.selectPageList(new Page<>(reqDto.getPageNum(), reqDto.getPageSize()), reqDto);
        List<BoClueOperateRecordVo> records = list.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 获取客户信息
            List<Long> customerIds = records.stream().filter(Objects::nonNull)
                    .map(BoClueOperateRecordVo::getCustomerId).distinct().toList();
            Map<Long, CrmCustomerListVo> customerMap = customerBaseTwoService.getBaseInfoMap(customerIds, user);
            for (BoClueOperateRecordVo clueBase : records) {
                // 设置客户信息
                if (customerMap.containsKey(clueBase.getCustomerId())) {
                    clueBase.setCustomerListVo(customerMap.get(clueBase.getCustomerId()));
                }
            }
        }
        return list;
    }

    /**
     * 处理客户类型
     *
     * @param reqDto 请求参数
     */
    private void handleCustomerStatusList(BoClueOperateRecordDto reqDto) {
        List<Integer> customerStatusList = reqDto.getCustomerStatusList();
        if (CollUtil.isNotEmpty(customerStatusList)) {
            // 如果包含了无
            if (customerStatusList.contains(2)) {
                if (customerStatusList.size() == 1) {
                    reqDto.setCustomerStatusList(null);
                }
                reqDto.setNoCustomer(Boolean.TRUE);
            }
            if (customerStatusList.contains(1)) {
                reqDto.getCustomerStatusList().addAll(Lists.newArrayList(CustomerStatusEnum.CUSTOMER_POOL.getValue(),
                        CustomerStatusEnum.BLACK_LIST.getValue()));
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelAllocation(BoClueOperateRecordDto dto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        dto.setOrgId(user.getOrgId());
        dto.setTenantId(user.getTenantId());
        dto.setOperateType(NumberConstants.ONE);
        Map<Long, BoClueOperateRecordVo> map = this.getLatestOperateRecords(dto.getIds(), dto.getClueIds(), NumberConstants.ONE, user);
        if (MapUtils.isEmpty(map)) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        List<Long> clueIds = new ArrayList<>(map.keySet());
        dto.setUpdateBy(user.getUserId());
        dto.setOrgId(user.getOrgId());
        dto.setTenantId(user.getTenantId());
        dto.setDeleteFlag(NumberConstants.ONE);
        cancelAllocationCheck(dto);
        //更新所属人
        upDateOperateBy(clueIds, user);
        baseMapper.batchCancelAllocation(dto);
        for (Map.Entry<Long, BoClueOperateRecordVo> entry : map.entrySet()) {
            BoClueOperateRecordVo obj = entry.getValue();
            List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
            List<String> customerCodeList = Lists.newArrayList();
            List<Long> toIds = Lists.newArrayList();
            if (StringUtils.isNotBlank(obj.getClueCode())) {
                customerCodeList.add(obj.getClueCode());
                messageJumpParamVos.add(new MessageJumpParamVo(obj.getClueId(), BizSourceBillTypeEnum.CLUE.getValue(), obj.getClueCode(), obj.getCreateBy()));
            }
            toIds.add(obj.getFinalOwnerBy());
            Object[] contentParams = {CharSequenceUtil.join(StrPool.COMMA, customerCodeList), user.getRealName()};
            MessagePushParam pushParam = new MessagePushParam(toIds, user.getTenantId(), user.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.BO_CLUE_CANCEL_ALLOCATION_MSG, pushParam);
        }
    }

    public void upDateOperateBy(List<Long> clueIds, SecurityUserInfo user) {
        List<BoClueBase> baseList = boClueBaseService.getBoClueInfoList(clueIds, null, user);
        LambdaQueryWrapper<BoClueOperateRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BoClueOperateRecord::getClueId, clueIds);
        wrapper.in(BoClueOperateRecord::getOperateType, NumberConstants.ONE);
        wrapper.in(BoClueOperateRecord::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        wrapper.eq(BoClueOperateRecord::getOrgId, user.getOrgId());
        wrapper.eq(BoClueOperateRecord::getTenantId, user.getTenantId());
        List<BoClueOperateRecord> allocationRecords = this.list(wrapper);
        Map<Long, List<BoClueOperateRecord>> groupedAndSorted = allocationRecords.stream()
                .collect(Collectors.groupingBy(
                        BoClueOperateRecord::getClueId,
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                list -> list.stream()
                                        .sorted(Comparator.comparing(BoClueOperateRecord::getCreateTime).reversed())
                                        .toList()
                        )));
        baseList.forEach(obj -> {
            if (groupedAndSorted.containsKey(obj.getClueId())) {
                List<BoClueOperateRecord> clueOperateRecords = groupedAndSorted.get(obj.getClueId());
                BoClueOperateRecord nextRecord = null;
                BoClueOperateRecord current = null;
                for (int i = NumberConstants.ZERO; i < clueOperateRecords.size(); i++) {
                    current = clueOperateRecords.get(i);
                    if (i + NumberConstants.ONE < clueOperateRecords.size()) {
                        nextRecord = clueOperateRecords.get(i + NumberConstants.ONE);
                        break;
                    }
                }
                if (Objects.isNull(nextRecord)) {
                    obj.setOwnerBy(current.getOriginalOwnerBy());
                    obj.setOwnerName(current.getOriginalOwnerName());
                    obj.setAllotBy(null);
                    obj.setAllotName(null);
                } else {
                    obj.setOwnerBy(nextRecord.getOperateBy());
                    obj.setOwnerName(nextRecord.getOperateName());
                    obj.setAllotBy(nextRecord.getCreateBy());
                    obj.setAllotName(nextRecord.getCreateName());
                }
            }
        });
        boClueBaseService.updateBatchById(baseList);
    }

    //验证是否可以取消验证
    public int cancelAllocationCheck(BoClueOperateRecordDto reqDto) {
        //验证非法传参
        if (CollectionUtils.isEmpty(reqDto.getIds())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        ErrorCodeModel errorCodeModel = EdmErrorCode.SOME_LEADS_CANNOT_BE_UNASSIGNED;
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<Long, BoClueOperateRecordVo> map = this.getLatestOperateRecords(reqDto.getIds(), reqDto.getClueIds(), NumberConstants.ONE, user);
        LambdaQueryWrapper<BoClueOperateRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BoClueOperateRecord::getId, reqDto.getIds());
        wrapper.in(BoClueOperateRecord::getOperateType, NumberConstants.ONE);
        wrapper.in(BoClueOperateRecord::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        wrapper.eq(BoClueOperateRecord::getOrgId, user.getOrgId());
        wrapper.eq(BoClueOperateRecord::getTenantId, user.getTenantId());
        List<BoClueOperateRecord> operateRecordList = this.list(wrapper);

        Boolean isErrorContent = Objects.equals(reqDto.getIds().size(), NumberConstants.ONE);

        // 是否存在不能取消分配的线索
        isDelContainsInvalidClue(reqDto, user, errorCodeModel);

        // 是否存在不能取消分配的线索
        isContainsInvalidClue(operateRecordList, errorCodeModel);

        // 此线索已被二次分配，不可取消分配
        isDataPermissions(user, map, operateRecordList, reqDto, isErrorContent ? EdmErrorCode.LEAD_REASSIGNED_UNASSIGNMENT_NOT_ALLOWED : errorCodeModel,
                isErrorContent ? EdmErrorCode.ONLY_LEAD_ASSIGNEE_AND_THEIR_SUPERVISOR_CAN_CANCEL_ASSIGNMENT : errorCodeModel);

        // 3 释放
        isLatestOperateRecords(null, new ArrayList<>(map.keySet()), NumberConstants.THREE, operateRecordList, user,
                isErrorContent ? EdmErrorCode.LEAD_RELEASED_OR_CLAIMED_BY_ANOTHER_NOT_ALLOWED : errorCodeModel);

        //2领取
        isLatestOperateRecords(null, new ArrayList<>(map.keySet()), NumberConstants.TWO, operateRecordList, user,
                isErrorContent ? EdmErrorCode.LEAD_RELEASED_OR_CLAIMED_BY_ANOTHER_NOT_ALLOWED : errorCodeModel);

        return NumberConstants.ZERO;
    }

    public void isDataPermissions(SecurityUserInfo user, Map<Long, BoClueOperateRecordVo> map, List<BoClueOperateRecord> records,
                                  BoClueOperateRecordDto reqDto, ErrorCodeModel errorContent, ErrorCodeModel errorAsContent) {
        //判断是否二次分配
        for (BoClueOperateRecord record : records) {
            if (!Objects.isNull(record)) {
                if (Objects.equals(reqDto.getIsHideClues(), NumberConstants.ZERO)) {
                    if (!map.containsKey(record.getClueId()) || !Objects.equals(map.get(record.getClueId()).getId(), record.getId())) {
                        throw new ServiceException(errorContent);
                    }
                }
            } else {
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
        }
        // 权限校验
        Set<Long> authScope = userAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
        Optional<BoClueOperateRecordVo> unauthorizedRecord = map.values().stream()
                .filter(record -> !isRoleDataPermission(record.getAllotBy(), authScope, user))
                .findFirst();
        if (unauthorizedRecord.isPresent()) {
            throw new ServiceException(errorAsContent);
        }
    }

    // 线索已被他人释放或领取，不可取消分配
    public void isLatestOperateRecords(List<Long> ids, List<Long> clueIdList, Integer operateType, List<BoClueOperateRecord> operateRecordList,
                                       SecurityUserInfo user, ErrorCodeModel errorContent) {
        if (CollectionUtils.isEmpty(operateRecordList)) {
            return;
        }
        // 如果查询公海列表则查询释放相关信息
        if (CollectionUtils.isEmpty(ids) && CollectionUtils.isEmpty(clueIdList)) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        BoClueOperateRecordDto boClueOperateRecordDto = new BoClueOperateRecordDto();
        boClueOperateRecordDto.setIds(ids).setClueIds(clueIdList)
                .setOperateType(operateType).setTenantId(user.getTenantId())
                .setOrgId(user.getOrgId());
        List<BoClueOperateRecordVo> releaseRecords = baseMapper.getLatestOperateRecords(boClueOperateRecordDto);
        if (CollectionUtils.isEmpty(releaseRecords) || CollectionUtils.isEmpty(operateRecordList)) {
            return;
        }
        Map<Long, Date> maxDatesByClueId = releaseRecords.stream().collect(Collectors.groupingBy(BoClueOperateRecordVo::getClueId, Collectors.mapping(
                BoClueOperateRecordVo::getCreateTime,
                Collectors.maxBy(Comparator.naturalOrder())
        ))).entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey, e -> e.getValue().orElse(null)));
        //类型：1分配 2领取 3 释放
        if (Objects.equals(operateType, NumberConstants.TWO) || Objects.equals(operateType, NumberConstants.THREE)) {
            operateRecordList.forEach(operateRecord -> {
                Date maxDate = maxDatesByClueId.get(operateRecord.getClueId());
                if (maxDate != null && operateRecord.getCreateTime().compareTo(maxDate) <= NumberConstants.ZERO) {
                    throw new ServiceException(errorContent);
                }
            });
        }
    }

    // 是否存取消过的分配记录
    public void isDelContainsInvalidClue(BoClueOperateRecordDto reqDto, SecurityUserInfo user, ErrorCodeModel errorContent) {
        LambdaQueryWrapper<BoClueOperateRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BoClueOperateRecord::getId, reqDto.getIds());
        wrapper.in(BoClueOperateRecord::getOperateType, NumberConstants.ONE);
        wrapper.in(BoClueOperateRecord::getDeleteFlag, NormalDeleteEnum.DELETED.getKey());
        wrapper.eq(BoClueOperateRecord::getOrgId, user.getOrgId());
        wrapper.eq(BoClueOperateRecord::getTenantId, user.getTenantId());
        // 存在不能取消分配的线索
        if (CollectionUtils.isNotEmpty(this.list(wrapper))) {
            throw new ServiceException(errorContent);
        }
    }

    // 是否存在不能取消分配的线索
    public void isContainsInvalidClue(List<BoClueOperateRecord> operateRecordList, ErrorCodeModel errorContent) {
        Map<Long, Long> clueIdCountMap = operateRecordList.stream().map(BoClueOperateRecord::getClueId).collect(Collectors.groupingBy(
                        clueId -> clueId, Collectors.counting()))
                .entrySet().stream().filter(entry -> entry.getValue() > NumberConstants.ONE)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        // 存在不能取消分配的线索
        if (MapUtils.isNotEmpty(clueIdCountMap)) {
            throw new ServiceException(errorContent);
        }
    }

    //获取最新一条记录
    public Map<Long, BoClueOperateRecordVo> getLatestOperateRecords(List<Long> ids, List<Long> clueIdList, Integer operateType, SecurityUserInfo user) {
        // 如果查询公海列表则查询释放相关信息
        if (CollectionUtils.isEmpty(ids) && CollectionUtils.isEmpty(clueIdList)) {
            throw new ServiceException(CommonErrorCode.OPERATE_IS_EMPTY_INVALID);
        }
        BoClueOperateRecordDto boClueOperateRecordDto = new BoClueOperateRecordDto();
        boClueOperateRecordDto.setIds(ids).setClueIds(clueIdList)
                .setOperateType(operateType).setTenantId(user.getTenantId())
                .setOrgId(user.getOrgId());
        List<BoClueOperateRecordVo> releaseRecords = baseMapper.getLatestOperateRecords(boClueOperateRecordDto);
        return releaseRecords.stream().collect(
                Collectors.toMap(BoClueOperateRecordVo::getClueId, Function.identity()));
    }

    //我的线索使用记录
    public Map<Long, BoClueOperateRecordVo> getClueOperateRecord(List<Long> clueIdList, Integer operateType, SecurityUserInfo user) {
        // 如果查询公海列表则查询释放相关信息
        if (CollectionUtils.isEmpty(clueIdList)) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        BoClueOperateRecordDto boClueOperateRecordDto = new BoClueOperateRecordDto();
        boClueOperateRecordDto.setClueIds(clueIdList)
                .setOperateType(operateType).setTenantId(user.getTenantId())
                .setOrgId(user.getOrgId());
        List<BoClueOperateRecordVo> releaseRecords = baseMapper.selectClueIdLatestList(boClueOperateRecordDto);
        return releaseRecords.stream().collect(
                Collectors.toMap(BoClueOperateRecordVo::getClueId, Function.identity()));
    }

    public List<DownListVo> getAllotByList(BoClueOperateRecordDto reqDto) {
        setCommon(reqDto);
        List<DownListVo> list = baseMapper.getAllotByList(reqDto);
        return setUserName(list, sysUserService);
    }

    public List<DownListVo> getOwnerNameList(BoClueOperateRecordDto reqDto) {
        setCommon(reqDto);
        List<DownListVo> list = baseMapper.getOwnerNameList(reqDto);
        return setUserName(list, sysUserService);
    }

    public List<DownListVo> getFinalOwnerNameList(BoClueOperateRecordDto reqDto) {
        setCommon(reqDto);
        List<DownListVo> list = baseMapper.getFinalOwnerNameList(reqDto);
        return setUserName(list, sysUserService);
    }

    public void setCommon(BoClueOperateRecordDto reqDto) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqDto.setOrgId(user.getOrgId());
        reqDto.setOperateType(NumberConstants.ONE);
        reqDto.setStartTime(Objects.nonNull(reqDto.getStartTime()) ? DateUtil.beginOfDay(reqDto.getStartTime()) : null);
        reqDto.setEndTime(Objects.nonNull(reqDto.getEndTime()) ? DateUtil.endOfDay(reqDto.getEndTime()) : null);
    }

    public void insertBatch(List<BoClueBase> clueBases, Long ownerBy, String ownerName, Date now,
                            SecurityUserInfo user, Integer operateType) {
        if (CollUtil.isEmpty(clueBases) || ObjectUtil.isEmpty(ownerBy)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 获取最新分配
        Map<Long, BoClueOperateRecordVo> map = this.getLatestOperateRecords(null, clueBases.stream().filter(Objects::nonNull)
                .map(BoClueBase::getClueId).distinct().toList(), NumberConstants.ONE, user);
        List<BoClueOperateRecord> copyLanguageFailCodeList = clueBases.stream().map(clueInfo -> {
            BoClueOperateRecord record = new BoClueOperateRecord();
            BeanUtil.copyProperties(clueInfo, record);
            record.setId(IdWorker.getId());
            record.setClueId(clueInfo.getClueId());
            record.setCreateBy(user.getUserId());
            record.setCreateName(user.getRealName());
            record.setOperateType(operateType);
            record.setOperateBy(ownerBy);
            record.setOperateName(ownerName);
            record.setUpdateBy(user.getUserId());
            record.setOriginalOwnerBy(clueInfo.getOwnerBy());
            record.setOriginalOwnerName(clueInfo.getOwnerName());
            if (map.containsKey(record.getClueId())) {
                if (!Objects.equals(map.get(record.getClueId()).getFinalOwnerBy(), user.getUserId())) {
                    record.setOriginalOwnerBy(map.get(record.getClueId()).getFinalOwnerBy());
                    record.setOriginalOwnerName(map.get(record.getClueId()).getFinalOwnerName());
                } else {
                    record.setOriginalOwnerBy(map.get(record.getClueId()).getOwnerBy());
                    record.setOriginalOwnerName(map.get(record.getClueId()).getOwnerName());
                }
            }
            record.setCreateTime(now);
            record.setUpdateTime(now);
            record.setOrgId(user.getOrgId());
            record.setTenantId(user.getTenantId());
            record.setDeleteFlag(NumberConstants.ZERO);
            return record;
        }).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(copyLanguageFailCodeList)) {
            baseMapper.insertBatch(copyLanguageFailCodeList);
        }
    }

    /**
     * 批量插入
     *
     * @param clueBases       线索列表
     * @param releaseTypeEnum 释放类型
     * @param releaseTime     释放时间
     * @param user            用户信息
     */
    public void insertBatch(List<BoClueBase> clueBases, BoReleaseTypeEnum releaseTypeEnum,
                            Date releaseTime, SecurityUserInfo user) {
        List<BoClueOperateRecord> copyLanguageFailCodeList = clueBases.stream().map(clueInfo -> {
            BoClueOperateRecord record = new BoClueOperateRecord();
            BeanUtil.copyProperties(clueInfo, record);
            record.setId(IdWorker.getId());
            record.setClueId(clueInfo.getClueId());
            record.setCreateBy(user.getUserId());
            record.setCreateName(user.getRealName());
            record.setOperateType(NumberConstants.THREE);
            record.setReleaseReason(releaseTypeEnum.getDesc());
            record.setOperateBy(clueInfo.getOwnerBy());
            record.setOperateName(clueInfo.getOwnerName());
            record.setUpdateBy(user.getUserId());
            record.setCreateTime(releaseTime);
            record.setUpdateTime(releaseTime);
            record.setOrgId(user.getOrgId());
            record.setTenantId(user.getTenantId());
            record.setDeleteFlag(NumberConstants.ZERO);
            return record;
        }).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(copyLanguageFailCodeList)) {
            baseMapper.insertBatch(copyLanguageFailCodeList);
        }
    }

    public static List<DownListVo> setUserName(List<DownListVo> list, SysUserService sysUserService) {
        Set<Long> userList = new HashSet<>(list.size() * NumberConstants.THREE);
        if (CollUtil.isNotEmpty(list)) {
            userList.addAll(list.stream().filter(Objects::nonNull).map(DownListVo::getId).filter(Objects::nonNull).toList());
        }
        if (!userList.isEmpty()) {
            Map<Long, String> customerMap = sysUserService.getUserByIds(userList).stream()
                    .collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
            list.forEach(obj -> {
                if (!Objects.isNull(obj) && MapUtils.isNotEmpty(customerMap) && customerMap.containsKey(obj.getId())) {
                    obj.setValue(customerMap.get(obj.getId()));
                }
            });
        }
        return list;
    }
}
