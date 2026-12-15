package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.constants.ShareTypeConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DataRelateTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.AdErrorCode;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.BillTypeVO;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysAuxiliary;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.model.system.vo.req.SysAuxiliaryVo;
import com.huake.erp.model.system.vo.req.SysSortVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysAuxiliaryMapper;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 辅助资料-币别业务处理层
 *
 * @author kimi
 * @since 2022-12-20
 */
@Service
@Slf4j
public class SysAuxiliaryService extends ServiceImpl<SysAuxiliaryMapper, SysAuxiliary> {


    @Resource
    private MAuxiliaryService mAuxiliaryService;
    @Resource
    private SysBuildInDataRelateService buildInDataRelateService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysDictTypeService sysDictTypeService;

    /**
     * 查询单个
     *
     * @param id id
     * @return 查询结果
     */
    public BaseResult<SysAuxiliaryPageVo> getAuxiliaryById(long id) {
        SysAuxiliaryPageVo auxiliary = baseMapper.getAuxiliaryById(id, SecurityUtil.getUser().getOrgId());
        if (Objects.isNull(auxiliary)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String createName = i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, locale);
        Map<String, String> userGroupMap = sysDictTypeService.dictDataI18nKeyMap(DictDataEnum.SYS_ATTACHMENT_USE_GROUP.getDictType(), locale);
        Map<String, String> followUpMap = sysDictTypeService.dictDataI18nKeyMap(DictDataEnum.FOLLOW_UP_TYPE.getDictType(), locale);
        if (CharSequenceUtil.isNotBlank(auxiliary.getUseGroup())) {
            List<String> useGroupList = Arrays.stream(auxiliary.getUseGroup().split(StrPool.COMMA))
                    .toList();
            if (CharSequenceUtil.equals(AuxiliaryConstants.AUXILIARY_ATTACHMENT_TYPE, auxiliary.getAuxiliaryType())) {
                // 填充字典类型，获取值集合
                useGroupList = CollUtil.trans(useGroupList, userGroupMap::get).stream().toList();
                auxiliary.setUseGroupList(useGroupList);
            }
            if (CharSequenceUtil.equals(AuxiliaryConstants.EXPENSE_ITEM, auxiliary.getAuxiliaryType())) {
                // 填充字典类型，获取值集合
                useGroupList = CollUtil.trans(useGroupList, r -> i18nConverter.convertConstant(r, locale)).stream().toList();
                auxiliary.setUseGroupList(useGroupList);
            }
        }
        if (CharSequenceUtil.isNotBlank(auxiliary.getFollowUp())
                && CharSequenceUtil.equals(AuxiliaryConstants.CONTACT_TYPE, auxiliary.getAuxiliaryType())) {
            // 填充字典类型，获取值集合
            auxiliary.setFollowUpName(followUpMap.get(auxiliary.getFollowUp()));
        }
        if (Objects.equals(auxiliary.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            auxiliary.setCreateName(createName);
        }
        // 适用渠道（仅广告资源类型）：把 id 串 / 'all' 转名称列表，便于前端回显
        fillApplicableChannelNames(auxiliary);
        return BaseResult.ofSuccess(auxiliary);
    }

    /**
     * 查询数据列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    public List<SysAuxiliaryPageVo> getAuxiliaryList(SysAuxiliaryReqVo auxiliaryReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        auxiliaryReqVo.setOrgId(user.getOrgId());
        auxiliaryReqVo.setTenantId(user.getTenantId());
        List<SysAuxiliaryPageVo> auxiliaryList = baseMapper.getAuxiliaryList(auxiliaryReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        Map<String, String> userGroupMap = sysDictTypeService.dictDataI18nKeyMap(DictDataEnum.SYS_ATTACHMENT_USE_GROUP.getDictType(), locale);
        Map<String, String> followUpMap = sysDictTypeService.dictDataI18nKeyMap(DictDataEnum.FOLLOW_UP_TYPE.getDictType(), locale);
        auxiliaryList.stream().filter(aux -> ObjectUtil.isNotNull(aux.getUseGroup())).forEach(aux -> {
            List<String> useGroupList = Arrays.stream(aux.getUseGroup().split(StrPool.COMMA))
                    .toList();
            if (CharSequenceUtil.isNotBlank(aux.getUseGroup())) {
                if (CharSequenceUtil.equals(AuxiliaryConstants.AUXILIARY_ATTACHMENT_TYPE, aux.getAuxiliaryType())) {
                    // 填充字典类型，获取值集合
                    useGroupList = CollUtil.trans(useGroupList, userGroupMap::get).stream().toList();
                    aux.setUseGroupList(useGroupList);
                }
                if (CharSequenceUtil.equals(AuxiliaryConstants.EXPENSE_ITEM, aux.getAuxiliaryType())) {
                    // 填充字典类型，获取值集合
                    useGroupList = CollUtil.trans(useGroupList, r -> i18nConverter.convertConstant(r, locale)).stream().toList();
                    aux.setUseGroupList(useGroupList);
                }
            }
            if (CharSequenceUtil.isNotBlank(aux.getFollowUp())
                    && CharSequenceUtil.equals(AuxiliaryConstants.CONTACT_TYPE, aux.getAuxiliaryType())) {
                // 填充字典类型，获取值集合
                aux.setFollowUpName(followUpMap.get(aux.getFollowUp()));
            }

        });
        // 适用渠道（仅广告资源类型）：把 id 串 / 'all' 转名称列表
        auxiliaryList.forEach(this::fillApplicableChannelNames);
        return auxiliaryList;
    }


    /**
     * 分页查询数据列表
     *
     * @param auxiliaryReqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<SysAuxiliaryPageVo>> getAuxiliaryPage(SysAuxiliaryReqVo auxiliaryReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        auxiliaryReqVo.setOrgId(user.getOrgId());
        Page<SysAuxiliaryPageVo> page = baseMapper.getAuxiliaryList(auxiliaryReqVo, new Page<>(auxiliaryReqVo.getPageNum(), auxiliaryReqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        String createName = i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, locale);
        Map<String, String> userGroupMap = sysDictTypeService.dictDataI18nKeyMap(DictDataEnum.SYS_ATTACHMENT_USE_GROUP.getDictType(), locale);
        Map<String, String> followUpMap = sysDictTypeService.dictDataI18nKeyMap(DictDataEnum.FOLLOW_UP_TYPE.getDictType(), locale);
        page.getRecords().forEach(aux -> {
            if (Objects.equals(aux.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                aux.setCreateName(createName);
            }
            if (CharSequenceUtil.isNotBlank(aux.getUseGroup())) {
                List<String> useGroupList = Arrays.stream(aux.getUseGroup().split(StrPool.COMMA))
                        .toList();
                if (CharSequenceUtil.equals(AuxiliaryConstants.AUXILIARY_ATTACHMENT_TYPE, aux.getAuxiliaryType())) {
                    // 填充字典类型，获取值集合
                    useGroupList = CollUtil.trans(useGroupList, userGroupMap::get).stream().toList();
                    aux.setUseGroupList(useGroupList);
                }
                if (CharSequenceUtil.equals(AuxiliaryConstants.EXPENSE_ITEM, aux.getAuxiliaryType())) {
                    // 填充字典类型，获取值集合
                    useGroupList = CollUtil.trans(useGroupList, r -> i18nConverter.convertConstant(r, locale)).stream().toList();
                    aux.setUseGroupList(useGroupList);
                }
            }
            if (CharSequenceUtil.isNotBlank(aux.getFollowUp())
                    && CharSequenceUtil.equals(AuxiliaryConstants.CONTACT_TYPE, aux.getAuxiliaryType())) {
                // 填充字典类型，获取值集合
                aux.setFollowUpName(followUpMap.get(aux.getFollowUp()));
            }
            // 适用渠道（仅广告资源类型）：把 id 串 / 'all' 转名称列表
            fillApplicableChannelNames(aux);
        });
        return BaseResult.ofSuccess(page);
    }

    /**
     * 新增
     *
     * @param auxiliaryVo 新增信息
     * @return 是否成功
     */
    public BaseResult<Integer> insertAuxiliary(SysAuxiliaryVo auxiliaryVo) {
        if (Objects.equals(auxiliaryVo.getAuxiliaryType(), AuxiliaryConstants.CONTACT_TYPE)
                && CharSequenceUtil.isBlank(auxiliaryVo.getFollowUp())) {
            return BaseResult.ofFail(AdminErrorCode.FOLLOW_UP_METHOD_CANNOT_BE_EMPTY);
        }

        if (AuxiliaryConstants.EXPENSE_ITEM.equals(auxiliaryVo.getAuxiliaryType())
                && auxiliaryVo.getCnName().length() > 20) {
            return BaseResult.ofFail(AdminErrorCode.FEE_NAME_TOO_LONG);
        }

        // 广告资源类型：适用渠道必填且需校验（系统内置走 isBuildIn=true 分支强制 'all'，此处只校验用户新增场景）
        if (AuxiliaryConstants.AUXILIARY_AD_RESOURCE_TYPE.equals(auxiliaryVo.getAuxiliaryType())) {
            BaseResult<Integer> chk = validateAdTypeApplicableChannels(auxiliaryVo.getApplicableChannels());
            if (chk != null) {
                return chk;
            }
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        //验证唯一
        if (!checkAuxiliaryNameUnique(auxiliaryVo, null)) {
            return BaseResult.ofFail(AdminErrorCode.REPETITION);
        }
        SysAuxiliary auxiliary = new SysAuxiliary();
        BeanUtil.copyProperties(auxiliaryVo, auxiliary);
        auxiliary.setOrgId(user.getOrgId());
        auxiliary.setId(IdWorker.getId());
        auxiliary.setTenantId(user.getTenantId());
        auxiliary.setStatus(EnableDisableEnum.ENABLE.getValue());
        auxiliary.setIsBuildIn(Boolean.FALSE);
        // 获取最大排序值
        Integer maxSort = baseMapper.getMaxSort(user.getOrgId(), auxiliary.getAuxiliaryType());
        auxiliary.setSort(ObjectUtil.defaultIfNull(maxSort, NumberConstants.ZERO) + NumberConstants.ONE);
        int insert = baseMapper.insert(auxiliary);
        return BaseResult.ofSuccess(insert);
    }

    /**
     * 判断唯一性
     *
     * @param auxiliaryVo 详情
     * @param id          id
     * @return 是否唯一
     */
    private boolean checkAuxiliaryNameUnique(SysAuxiliaryVo auxiliaryVo, Long id) {
        LambdaQueryWrapper<SysAuxiliary> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SysAuxiliary::getAuxiliaryType, auxiliaryVo.getAuxiliaryType())
                .eq(CharSequenceUtil.isNotBlank(auxiliaryVo.getUseGroup()),
                        SysAuxiliary::getUseGroup, auxiliaryVo.getUseGroup())
                .eq(CharSequenceUtil.isNotBlank(auxiliaryVo.getSourceName()),
                        SysAuxiliary::getSourceName, auxiliaryVo.getSourceName())
                .eq(SysAuxiliary::getOrgId, SecurityUtil.getUser().getOrgId())
                .ne(!Objects.isNull(id), SysAuxiliary::getId, id);
        lqw.and(wq -> wq.eq(CharSequenceUtil.isNotBlank(auxiliaryVo.getCnName()),
                        SysAuxiliary::getCnName, auxiliaryVo.getCnName())
                .or().eq(CharSequenceUtil.isNotBlank(auxiliaryVo.getEnName()),
                        SysAuxiliary::getEnName, auxiliaryVo.getEnName())
                .or().eq(CharSequenceUtil.isNotBlank(auxiliaryVo.getSourceWay()),
                        SysAuxiliary::getSourceWay, auxiliaryVo.getSourceWay()));
        long count = baseMapper.selectCount(lqw);
        count += baseMapper.selectBuildIn(auxiliaryVo);
        return count <= 0;
    }

    /**
     * 更新
     *
     * @param auxiliaryVo 更新信息
     * @return 是否成功
     */
    public BaseResult<Integer> updateAuxiliary(SysAuxiliaryVo auxiliaryVo) {
        if (Objects.equals(auxiliaryVo.getAuxiliaryType(), AuxiliaryConstants.CONTACT_TYPE)
                && CharSequenceUtil.isBlank(auxiliaryVo.getFollowUp())) {
            return BaseResult.ofFail(AdminErrorCode.FOLLOW_UP_METHOD_CANNOT_BE_EMPTY);
        }
        //验证唯一
        if (!checkAuxiliaryNameUnique(auxiliaryVo, auxiliaryVo.getId())) {
            return BaseResult.ofFail(AdminErrorCode.REPETITION);
        }
        SysAuxiliary auxiliary = getById(auxiliaryVo.getId());
        if (Objects.isNull(auxiliary)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        if (Objects.equals(auxiliary.getAuxiliaryType(),
                AuxiliaryConstants.AUXILIARY_QUALIFICATION_TYPE)
                && (Objects.equals(auxiliary.getCnName(), FileObjTypeEnum.BANK_ACCOUNT_BUSINESS_LICENSE.getObjDir())
                || Objects.equals(auxiliary.getCnName(), FileObjTypeEnum.BANK_ACCOUNT_CONFIRM.getObjDir()))) {
            return BaseResult.ofFail(AdminErrorCode.CONFIRM_AND_BUSINESS_LICENSE_CONNT_EDIT);
        }
        // 广告资源类型：内置数据强制 'all' 不允许改；非内置做适用渠道校验
        if (AuxiliaryConstants.AUXILIARY_AD_RESOURCE_TYPE.equals(auxiliary.getAuxiliaryType())) {
            if (Boolean.TRUE.equals(auxiliary.getIsBuildIn())) {
                auxiliaryVo.setApplicableChannels(AuxiliaryConstants.APPLICABLE_CHANNELS_ALL);
            } else {
                BaseResult<Integer> chk = validateAdTypeApplicableChannels(auxiliaryVo.getApplicableChannels());
                if (chk != null) {
                    return chk;
                }
            }
        }
        BeanUtil.copyProperties(auxiliaryVo, auxiliary);
        int update = baseMapper.updateById(auxiliary);
        return BaseResult.ofSuccess(update);
    }

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<MAuxiliary> mAuxiliaries = mAuxiliaryService.listByIds(idList);
        if (CollUtil.isNotEmpty(mAuxiliaries)) {
            return BaseResult.ofFail(AdminErrorCode.BUILTIN_MATERIALS_CANNOT_BE_DELETED);
        }
        int delete = baseMapper.logicBatchDelete(idList);
        return BaseResult.ofSuccess(delete);
    }

    /**
     * 批量启用禁用
     *
     * @param reqVo 启用禁用对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        List<Long> idList = reqVo.getIdList();
        //客户自己的资料
        List<SysAuxiliary> sysAuxiliaries = listByIds(idList);
        if (CollUtil.isNotEmpty(sysAuxiliaries)) {
            QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "status");
        }
        List<MAuxiliary> mAuxiliaries = mAuxiliaryService.listByIds(idList);
        if (CollUtil.isNotEmpty(mAuxiliaries)) {
            if (mAuxiliaries.stream().anyMatch(m ->
                    Objects.equals(FileObjTypeEnum.BANK_ACCOUNT_BUSINESS_LICENSE.getObjLabel(), m.getCnName())
                            || Objects.equals(FileObjTypeEnum.BANK_ACCOUNT_CONFIRM.getObjLabel(), m.getCnName()))) {
                return BaseResult.ofFail(AdminErrorCode.TEMPORARILY_CANNOT_BE_DISABLED);
            }
            Map<Long, Integer> sortMap = mAuxiliaries.stream().collect(Collectors.toMap(MAuxiliary::getId, MAuxiliary::getSort));
            buildInDataRelateService.editRelatedStatus(reqVo.getStatus(), sortMap, DataRelateTypeEnum.AUXILIARY_MATERIALS);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取辅助资料并转换为map
     *
     * @param type 类型(AllotRecordsConstants下的常量信息，获取数据时需要过滤掉前缀)
     * @return 辅助资料map
     */
    public Map<Long, String> auxiliaryMap(String type) {
        // 获取辅助资料数据
        SysAuxiliaryReqVo auxiliaryReqVo = new SysAuxiliaryReqVo();
        auxiliaryReqVo.setAuxiliaryType(type);
        // 获取到完整的辅助资料信息
        List<SysAuxiliaryPageVo> auxiliaryList = this.getAuxiliaryList(auxiliaryReqVo);
        if (CollUtil.isEmpty(auxiliaryList)) {
            return Maps.newHashMap();
        }
        // 封装数据
        return type.equals(ShareTypeConstants.AUXILIARY_CUSTOMER_SOURCE)
                ? auxiliaryList.stream().collect(Collectors.toMap(
                SysAuxiliaryPageVo::getId, SysAuxiliaryPageVo::getSourceName, (k1, k2) -> k1))
                : auxiliaryList.stream().collect(Collectors.toMap(
                SysAuxiliaryPageVo::getId, SysAuxiliaryPageVo::getCnName, (k1, k2) -> k1
        ));
    }

    /**
     * 获取辅助资料并转换为map
     *
     * @param type 类型(AllotRecordsConstants下的常量信息，获取数据时需要过滤掉前缀)
     * @return 辅助资料map
     */
    public Map<Long, String> auxiliaryByOrgMap(String type, Long orgId) {
        // 获取辅助资料数据
        SysAuxiliaryReqVo auxiliaryReqVo = new SysAuxiliaryReqVo();
        auxiliaryReqVo.setAuxiliaryType(type);
        auxiliaryReqVo.setOrgId(orgId);
        // 获取到完整的辅助资料信息
        List<SysAuxiliaryPageVo> auxiliaryList = baseMapper.getAuxiliaryList(auxiliaryReqVo, orgId);
        if (CollUtil.isEmpty(auxiliaryList)) {
            return Maps.newHashMap();
        }
        // 封装数据
        return type.equals(ShareTypeConstants.AUXILIARY_CUSTOMER_SOURCE)
                ? auxiliaryList.stream().collect(Collectors.toMap(
                SysAuxiliaryPageVo::getId, SysAuxiliaryPageVo::getSourceName, (k1, k2) -> k1))
                : auxiliaryList.stream().collect(Collectors.toMap(
                SysAuxiliaryPageVo::getId, SysAuxiliaryPageVo::getCnName, (k1, k2) -> k1
        ));
    }

    /**
     * 获取客户来源并转换为map
     *
     * @return 辅助资料map
     */
    public Map<String, SysAuxiliaryPageVo> auxiliarySourceNameMap(Long orgId) {
        // 获取辅助资料数据
        SysAuxiliaryReqVo auxiliaryReqVo = new SysAuxiliaryReqVo();
        auxiliaryReqVo.setOrgId(orgId);
        auxiliaryReqVo.setAuxiliaryType(AuxiliaryConstants.AUXILIARY_CUSTOMER_SOURCE);
        // 获取到完整的辅助资料信息
        List<SysAuxiliaryPageVo> auxiliaryList = baseMapper.getAuxiliaryList(auxiliaryReqVo, orgId);
        if (CollUtil.isEmpty(auxiliaryList)) {
            return Maps.newHashMap();
        }
        // 封装数据
        return auxiliaryList.stream().collect(Collectors.toMap(
                SysAuxiliaryPageVo::getSourceName, Function.identity(), (k1, k2) -> k1));
    }

    /**
     * 获取客户来源并转换为map--拼接后结果CustomerSource,不可翻转map
     *
     * @return 辅助资料map
     */
    public Map<Long, String> customerSourceMap() {
        // 获取辅助资料数据
        SysAuxiliaryReqVo auxiliaryReqVo = new SysAuxiliaryReqVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        auxiliaryReqVo.setOrgId(user.getOrgId());
        auxiliaryReqVo.setTenantId(user.getTenantId());
        auxiliaryReqVo.setAuxiliaryType(AuxiliaryConstants.AUXILIARY_CUSTOMER_SOURCE);
        // 获取到完整的辅助资料信息
        List<SysAuxiliaryPageVo> auxiliaryList = baseMapper.getAuxiliaryList(auxiliaryReqVo);
        if (CollUtil.isEmpty(auxiliaryList)) {
            return Maps.newHashMap();
        }
        // 封装数据
        return auxiliaryList.stream().collect(Collectors.toMap(
                SysAuxiliaryPageVo::getId, v -> v.getSourceName()
                        + StrPool.DASHED + v.getSourceWay()
        ));
    }

    /**
     * 获取联系类型资料并转换为map
     *
     * @return 辅助资料map
     */
    public Map<String, MAuxiliary> getContactAuxMap() {
        List<MAuxiliary> mAuxiliaries = mAuxiliaryService.list(new LambdaQueryWrapper<MAuxiliary>()
                .eq(MAuxiliary::getAuxiliaryType, AuxiliaryConstants.CONTACT_TYPE));
        if (CollUtil.isEmpty(mAuxiliaries)) {
            return Maps.newHashMap();
        }
        return mAuxiliaries.stream()
                .collect(Collectors.toMap(MAuxiliary::getContactTypeCode, Function.identity(), (v1, v2) -> v1));
    }

    /**
     * 获取联系类型资料并转换为map
     *
     * @return 辅助资料map
     */
    public Map<String, MAuxiliary> getContactAuxCodeMap() {
        List<MAuxiliary> mAuxiliaries = mAuxiliaryService.list(new LambdaQueryWrapper<MAuxiliary>()
                .eq(MAuxiliary::getAuxiliaryType, AuxiliaryConstants.CONTACT_TYPE));
        if (CollUtil.isEmpty(mAuxiliaries)) {
            return Maps.newHashMap();
        }

        return mAuxiliaries.stream()
                .collect(Collectors.toMap(MAuxiliary::getContactTypeCode, Function.identity(), (v1, v2) -> v1));
    }

    /**
     * 获取合同类型并转换为map
     *
     * @return 辅助资料map
     */
    public Map<String, Long> getContractTypeMap() {
        List<MAuxiliary> mAuxiliaries = mAuxiliaryService.list(new LambdaQueryWrapper<MAuxiliary>()
                .eq(MAuxiliary::getAuxiliaryType, AuxiliaryConstants.CONTRACT_TYPE));
        if (CollUtil.isEmpty(mAuxiliaries)) {
            return Maps.newHashMap();
        }

        return mAuxiliaries.stream()
                .collect(Collectors.toMap(MAuxiliary::getCnName, MAuxiliary::getId, (v1, v2) -> v1));
    }

    /**
     * 当前租户+组织下启用的客户来源 id → sourceName 映射。
     */
    private Map<Long, String> getEnabledCustomerSourceIdToNameMap(Long orgId, Long tenantId) {
        SysAuxiliaryReqVo req = new SysAuxiliaryReqVo();
        req.setOrgId(orgId);
        req.setTenantId(tenantId);
        req.setAuxiliaryType(AuxiliaryConstants.AUXILIARY_CUSTOMER_SOURCE);
        List<SysAuxiliaryPageVo> list = baseMapper.getAuxiliaryList(req);
        if (CollUtil.isEmpty(list)) {
            return Maps.newHashMap();
        }
        return list.stream()
                .filter(v -> v.getStatus() != null && v.getStatus() == EnableDisableEnum.ENABLE.getValue())
                .collect(Collectors.toMap(SysAuxiliaryPageVo::getId, SysAuxiliaryPageVo::getSourceName, (a, b) -> a));
    }

    /**
     * 校验广告资源类型-适用渠道。
     * <p>
     * 规则：必填；取值只能是 "all"（全部渠道）或当前租户+组织下启用的客户来源 id（逗号分隔）。
     *
     * @param raw 原始值
     * @return 校验失败时返回错误 BaseResult；null 表示通过
     */
    private BaseResult<Integer> validateAdTypeApplicableChannels(String raw) {
        if (CharSequenceUtil.isBlank(raw)) {
            return BaseResult.ofFail(AdErrorCode.AD_RESOURCE_TYPE_APPLICABLE_CHANNELS_EMPTY);
        }
        String trimmed = raw.trim();
        if (AuxiliaryConstants.APPLICABLE_CHANNELS_ALL.equalsIgnoreCase(trimmed)) {
            return null;
        }
        // 解析逗号分隔的 id
        String[] parts = trimmed.split(StrPool.COMMA);
        List<Long> idList = new ArrayList<>();
        for (String p : parts) {
            String s = p.trim();
            if (CharSequenceUtil.isBlank(s)) {
                continue;
            }
            try {
                idList.add(Long.parseLong(s));
            } catch (NumberFormatException ex) {
                return BaseResult.ofFailWithArgs(AdErrorCode.AD_RESOURCE_TYPE_APPLICABLE_CHANNELS_INVALID, s);
            }
        }
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(AdErrorCode.AD_RESOURCE_TYPE_APPLICABLE_CHANNELS_EMPTY);
        }
        // 校验每个 id 在当前租户+组织下启用的客户来源中存在
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<Long, String> idMap = getEnabledCustomerSourceIdToNameMap(user.getOrgId(), user.getTenantId());
        List<String> invalid = new ArrayList<>();
        for (Long id : idList) {
            if (!idMap.containsKey(id)) {
                invalid.add(String.valueOf(id));
            }
        }
        if (CollUtil.isNotEmpty(invalid)) {
            return BaseResult.ofFailWithArgs(AdErrorCode.AD_RESOURCE_TYPE_APPLICABLE_CHANNELS_INVALID,
                    String.join(StrPool.COMMA, invalid));
        }
        return null;
    }

    /**
     * 列表/详情回显：把 applicableChannels（id 串 / 'all'）转名称列表。
     */
    private void fillApplicableChannelNames(SysAuxiliaryPageVo vo) {
        if (vo == null) {
            return;
        }
        if (!AuxiliaryConstants.AUXILIARY_AD_RESOURCE_TYPE.equals(vo.getAuxiliaryType())) {
            return;
        }
        String raw = vo.getApplicableChannels();
        if (CharSequenceUtil.isBlank(raw)) {
            vo.setApplicableChannelNames(new ArrayList<>());
            return;
        }
        String trimmed = raw.trim();
        if (AuxiliaryConstants.APPLICABLE_CHANNELS_ALL.equalsIgnoreCase(trimmed)) {
            vo.setApplicableChannelNames(Collections.singletonList(AuxiliaryConstants.APPLICABLE_CHANNELS_ALL));
            return;
        }
        Map<Long, String> idMap = getEnabledCustomerSourceIdToNameMap(vo.getOrgId(), null);
        List<String> names = new ArrayList<>();
        for (String s : trimmed.split(StrPool.COMMA)) {
            String t = s.trim();
            if (CharSequenceUtil.isBlank(t)) {
                continue;
            }
            try {
                Long id = Long.parseLong(t);
                String name = idMap.get(id);
                names.add(name != null ? name : t);
            } catch (NumberFormatException ignore) {
                names.add(t);
            }
        }
        vo.setApplicableChannelNames(names);
    }

    @Transactional(rollbackFor = Exception.class)
    public void sort(List<SysSortVo> sortVos) {
        List<Long> ids = sortVos.stream().map(SysSortVo::getId).toList();
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        Map<Long, Integer> sortMap = sortVos.stream().collect(Collectors.toMap(SysSortVo::getId, SysSortVo::getSort, (s1, s2) -> s1));
        //用户自定义数据排序
        List<SysAuxiliary> sysAuxiliarys = listByIds(ids);
        if (CollUtil.isNotEmpty(sysAuxiliarys)) {
            sysAuxiliarys.forEach(a -> a.setSort(sortMap.getOrDefault(a.getId(), NumberConstants.ZERO)));
            updateBatchById(sysAuxiliarys);
        }
        List<MAuxiliary> auxs = mAuxiliaryService.listByIds(ids);
        if (CollUtil.isNotEmpty(auxs)) {
            List<Long> mIdList = auxs.stream().map(MAuxiliary::getId).toList();
            buildInDataRelateService.editSort(sortMap, mIdList, DataRelateTypeEnum.AUXILIARY_MATERIALS);
        }
    }

    public List<SysAuxiliary> selectListByIds(Collection<Long> ids) {
        return baseMapper.selectAllAuxiliaryByIds(ids);
    }

    public List<BillTypeVO> getBizSourceBillTypeEnum() {
        return List.of(new BillTypeVO(BizSourceBillTypeEnum.SALES_QUOTATION_SHEET.getValue(), BizSourceBillTypeEnum.SALES_QUOTATION_SHEET.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), BizSourceBillTypeEnum.EXPORT_ORDER.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue(), BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), BizSourceBillTypeEnum.PURCHASE_ORDER.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue(), BizSourceBillTypeEnum.WMS_SETTLEMENT.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue(), BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue(), BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.MARKETING_EXHIBITION_PLAN.getValue(), BizSourceBillTypeEnum.MARKETING_EXHIBITION_PLAN.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue(), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT.getValue(), BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT.getDesc()),
                new BillTypeVO(BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT.getValue(), BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT.getDesc()));
    }
}
