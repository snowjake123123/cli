package com.huake.erp.edm.clue.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.vo.req.BoClueContactRecordsRedFlagUpdateVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmClueContactRecordService;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.edm.clue.dao.BoClueContactRecordsMapper;
import com.huake.erp.bo.dto.BoClueContactRecordsDto;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.entity.BoClueContactRecords;
import com.huake.erp.bo.vo.BoClueContactRecordsVo;
import com.huake.erp.bo.vo.CrmClueContactRecordsVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.vo.resp.SysUserAvatarVo;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.bo.enums.BoClueTraceStatusEnum.TRACE_STATUS_TWO;

/**
 * 线索联系记录保存、查询及客户跟进联动。
 *
 * @author rex
 * @since 2025-03-05
 */
@Service("boClueContactRecordsService")
@Slf4j
public class BoClueContactRecordsService extends ServiceImpl<BoClueContactRecordsMapper, BoClueContactRecords> {

    @Resource
    private BoClueBaseService boClueBaseService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private CrmFollowedUpCommonService followedUpCommonService;
    @Resource
    private CrmClueContactRecordService clueContactRecordService;

    public List<BoClueContactRecordsVo> list(BoClueContactRecordsDto condition) {
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<BoClueContactRecords> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BoClueContactRecords::getClueId, condition.getClueId());
        wrapper.eq(BoClueContactRecords::getOrgId, user.getOrgId());
        wrapper.orderByDesc(BoClueContactRecords::getCreateTime);
        List<BoClueContactRecordsVo> list = BeanUtil.copyToList(baseMapper.selectList(wrapper), BoClueContactRecordsVo.class);
        if (CollectionUtils.isEmpty(list)) {
            return list;
        }
        Set<Long> userIds = list.stream().map(BoClueContactRecordsVo::getCreateBy).collect(Collectors.toSet());
        List<SysUserAvatarVo> sysUsers = sysAccountService.getAvatarByUserIds(Lists.newArrayList(userIds));
        Map<Long, String> userAvatarMap = sysUsers.stream().filter(item -> StringUtils.isNotBlank(item.getAccountAvatarPath())).collect(Collectors.toMap(SysUserAvatarVo::getUserId,
                SysUserAvatarVo::getAccountAvatarPath));
        list.forEach(records -> {
            Long createBy = records.getCreateBy();
            if (userAvatarMap.containsKey(createBy)) {
                records.setUserAvatar(MapUtils.isNotEmpty(userAvatarMap) ? userAvatarMap.get(createBy) : null);
            }
        });
        return list;
    }

    /**
     * 保存线索联系记录，并在同一事务按保存时的客户分管关系登记有效跟进。
     *
     * @param dto 原线索联系记录参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void save(BoClueContactRecordsDto dto) {
        log.debug("线索联系记录保存开始，clueId={}", dto.getClueId());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 1. 锁定线索，冻结保存时的关联并校验原所属人操作范围。
        BoClueBase clue = boClueBaseService.getOne(new LambdaQueryWrapper<BoClueBase>()
                .eq(BoClueBase::getClueId, dto.getClueId()).eq(BoClueBase::getOrgId, simpleUser.getOrgId()).last("for update"));
        if (clue == null) {
            throw new ServiceException(EdmErrorCode.CLUE_NOT_EXIST);
        }
        boClueBaseService.isDataPermissions(List.of(clue.getClueId()), NumberConstants.TWO,
                EdmErrorCode.ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM);
        Long count = getRecordsCount(dto, simpleUser);
        // 2. 沿用原保存校验及线索状态更新，真实主键只由服务端生成。
        dto.setId(null);
        dto.setUpdateTime(new Date());
        dto.setCreateTime(dto.getUpdateTime());
        dto.setCreateBy(simpleUser.getUserId());
        dto.setCreateName(simpleUser.getRealName());
        dto.setUpdateBy(simpleUser.getUserId());
        dto.setOrgId(simpleUser.getOrgId());
        dto.setTenantId(simpleUser.getTenantId());
        BoClueContactRecords record = dto.toEntity();
        if (!save(record)) {
            throw new ServiceException(EdmErrorCode.CLUE_CONTACT_RECORD_NOT_EXIST);
        }
        dto.setId(record.getId());
        BoClueBase base = new BoClueBase();
        base.setClueId(dto.getClueId());
        base.setLastTraceTime(dto.getCreateTime());
        base.setUpdateBy(simpleUser.getUserId());
        base.setOrgId(simpleUser.getOrgId());
        if (Objects.equals(count, NumberConstants.LONG_ZERO)) {
            base.setTraceStatus(TRACE_STATUS_TWO.getCode());
        }
        boClueBaseService.getBaseMapper().updateByPrimaryKeySelective(base);
        followedUpCommonService.recordClueContactSuccess(record, clue.getCustomerId());
        log.info("线索联系记录保存完成，clueId={}, recordId={}", clue.getClueId(), record.getId());
    }
    public void redFlag(BoClueContactRecordsRedFlagUpdateVo dto) {
        if (ObjectUtil.isNotNull(dto.getId())) {
            baseMapper.update(new LambdaUpdateWrapper<BoClueContactRecords>()
                    .set(BoClueContactRecords::getRedFlag, dto.getRedFlag())
                    .eq(BoClueContactRecords::getId, dto.getId()));
        }
    }


    /**
     * 查询当前线索是否已有联系记录，用于原跟进状态初始化。
     *
     * @param dto 线索记录参数
     * @param user 当前用户身份
     * @return 当前组织的联系记录数量
     */
    public Long getRecordsCount(BoClueContactRecordsDto dto, SimpleUserInfo user) {
        return this.count(new LambdaQueryWrapper<BoClueContactRecords>()
                .eq(BoClueContactRecords::getClueId, dto.getClueId())
                .eq(BoClueContactRecords::getOrgId, user.getOrgId())
                .eq(BoClueContactRecords::getTenantId, user.getTenantId()));
    }

    /**
     * 共用客户页的来源删除和跟进回算事务。
     *
     * @param ids 线索联系记录主键
     */
    public void delete(List<Long> ids) {
        clueContactRecordService.delete(ids, null);
    }

    public CrmClueContactRecordsVo customerDetail(Long id) {
        BoClueContactRecords clueContactRecords = baseMapper.selectById(id);
        if (Objects.isNull(clueContactRecords)) {
            throw new ServiceException(EdmErrorCode.CLUE_CONTACT_RECORD_NOT_EXIST);
        }
        BoClueBase boClueBase = boClueBaseService.getById(clueContactRecords.getClueId());
        if (Objects.isNull(boClueBase)) {
            throw new ServiceException(EdmErrorCode.CLUE_NOT_EXIST);
        }
        CrmClueContactRecordsVo crmClueContactRecordsVo = new CrmClueContactRecordsVo();
        crmClueContactRecordsVo.setContactName(boClueBase.getContactName());
        crmClueContactRecordsVo.setPhone(boClueBase.getPhone());
        BeanUtil.copyProperties(clueContactRecords, crmClueContactRecordsVo);
        return crmClueContactRecordsVo;
    }
}
