package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DataRelateTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysBaseData;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.model.system.enums.UseBillEnum;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.req.SysBaseDataVo;
import com.huake.erp.model.system.vo.req.SysPortBaseDataReqVo;
import com.huake.erp.model.system.vo.req.SysSortVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysBaseDataMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 辅助资料-币别业务处理层
 *
 * @author kimi
 * @since 2022-12-20
 */
@Service
@Slf4j
public class SysBaseDataService extends ServiceImpl<SysBaseDataMapper, SysBaseData> {


    @Resource
    private MBaseDataService mBaseDataService;
    @Resource
    private SysBuildInDataRelateService buildInDataRelateService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 查询单个
     *
     * @param id id
     * @return 查询结果
     */
    public BaseResult<SysBaseDataPageVo> getBaseDataById(long id) {
        SysBaseDataPageVo baseData = baseMapper.getBaseDataById(id, SecurityUtil.getUser().getTenantId());
        if (Objects.isNull(baseData)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }
        if (CharSequenceUtil.isNotBlank(baseData.getUseBill())
                && CharSequenceUtil.equals(BaseDataTypeConstants.CLEARING_FORM, baseData.getBaseDataType())) {
            baseData.setUseBillName(UseBillEnum.getNamesByValues(baseData.getUseBill()));
        }
        if (Objects.equals(baseData.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            baseData.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, UserLocaleContextHolder.getLocale()));
        }
        return BaseResult.ofSuccess(baseData);
    }

    /**
     * 查询数据列表
     *
     * @param baseDataReqVo 筛选条件
     * @return 查询结果
     */
    @Cacheable(cacheNames = "baseData:getBaseDataList", unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<List<SysBaseDataPageVo>> getBaseDataList(SysBaseDataReqVo baseDataReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        baseDataReqVo.setTenantId(user.getTenantId());
        List<SysBaseDataPageVo> baseDataList = baseMapper.getBaseDataList(baseDataReqVo);
        if (CharSequenceUtil.equals(BaseDataTypeConstants.CLEARING_FORM, baseDataReqVo.getBaseDataType())) {
            baseDataList.forEach(a -> {
                if (CharSequenceUtil.isNotBlank(a.getUseBill())) {
                    a.setUseBillName(UseBillEnum.getNamesByValues(a.getUseBill()));
                }
            });
        }
        if (CharSequenceUtil.equals(BaseDataTypeConstants.CURRENCY, baseDataReqVo.getBaseDataType())) {
            return BaseResult.ofSuccess(baseDataList.stream()
                    .filter(ccy -> SupportCurrencyEnum.checkValueWithEn(ccy.getEnName())).toList());
        }
        return BaseResult.ofSuccess(baseDataList);
    }


    public BaseResult<Page<SysBaseDataPageVo>> getPageBaseDataForOrder(SysPortBaseDataReqVo baseDataReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        baseDataReqVo.setTenantId(user.getTenantId());
        Page<SysBaseDataPageVo> page = new Page<>(baseDataReqVo.getPageNum(),
                baseDataReqVo.getPageSize());

        Page<SysBaseDataPageVo> baseDataList = baseMapper.getPageBaseDataForOrder(baseDataReqVo, page);
        return BaseResult.ofSuccess(baseDataList);
    }


    /**
     * 分页查询数据列表
     *
     * @param baseDataReqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<SysBaseDataPageVo>> getBaseDataPage(SysBaseDataReqVo baseDataReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        baseDataReqVo.setOrgId(user.getOrgId());
        baseDataReqVo.setTenantId(user.getTenantId());
        Page<SysBaseDataPageVo> voPage = baseMapper.getBaseDataList(new Page<>(baseDataReqVo.getPageNum(), baseDataReqVo.getPageSize()), baseDataReqVo);
        if (CharSequenceUtil.equals(BaseDataTypeConstants.CLEARING_FORM, baseDataReqVo.getBaseDataType())) {
            voPage.getRecords().forEach(a -> {
                if (CharSequenceUtil.isNotBlank(a.getUseBill())) {
                    a.setUseBillName(UseBillEnum.getNamesByValues(a.getUseBill()));
                }
            });
        }
        String createName = i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, UserLocaleContextHolder.getLocale());
        voPage.getRecords().forEach(a -> {
            if (Objects.equals(a.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                a.setCreateName(createName);
            }
        });
        return BaseResult.ofSuccess(voPage);
    }

    /**
     * 通过ids查询
     *
     * @param ids ids
     * @return #{@link MBaseData}
     */
    public List<SysBaseData> selectListByIds(Collection<Long> ids) {
        return baseMapper.getAllBaseDataByIds(ids, SecurityUtil.getUser().getTenantId());
    }

    /**
     * 通过id查询
     *
     * @param id id
     * @return #{@link MBaseData}
     */
    public MBaseData selectOneById(Long id) {
        return baseMapper.selectBaseDataById(id, SecurityUtil.getUser().getTenantId());
    }

    /**
     * 新增
     *
     * @param baseDataVo 新增信息
     * @return 是否成功
     */
    @CacheEvict(cacheNames = "baseData", allEntries = true)
    public BaseResult<Integer> insertBaseData(SysBaseDataVo baseDataVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        //验证唯一
        if (checkBaseDataNameUnique(baseDataVo, null, user.getTenantId())) {
            return BaseResult.ofFail(AdminErrorCode.REPETITION);
        }
        SysBaseData baseData = new SysBaseData();
        BeanUtil.copyProperties(baseDataVo, baseData);
        baseData.setBaseDataId(IdWorker.getId());
        baseData.setTenantId(user.getTenantId());
        baseData.setStatus(EnableDisableEnum.ENABLE.getValue());
        baseData.setIsBuildIn(Boolean.FALSE);
        // 获取最大排序值
        Integer maxSort = baseMapper.getMaxSort(baseData.getBaseDataType());
        baseData.setSort(ObjectUtil.defaultIfNull(maxSort, NumberConstants.ZERO) + NumberConstants.ONE);
        int insert = baseMapper.insert(baseData);
        return BaseResult.ofSuccess(insert);
    }

    /**
     * 判断自定义基础数据唯一性
     *
     * @param baseDataVo 详情
     * @param tenantId   租户id
     * @return 是否唯一
     */
    private boolean checkBaseDataNameUnique(SysBaseDataVo baseDataVo, Long id, Long tenantId) {
        Field[] fields = ReflectUtil.getFields(baseDataVo.getClass(), field ->
                field.isAnnotationPresent(FieldName.class));
        QueryWrapper<SysBaseData> lqw = new QueryWrapper<>();
        lqw.eq("base_data_type", baseDataVo.getBaseDataType())
                .ne(!Objects.isNull(id), "base_data_id", id);
        lqw.and(q -> Arrays.stream(fields).forEach(field ->
                q.or().eq(Objects.nonNull(BeanUtil.getFieldValue(baseDataVo, field.getName()))
                                && CharSequenceUtil.isNotBlank(String.valueOf(BeanUtil.getFieldValue(baseDataVo, field.getName()))),
                        StringUtils.camelToUnderline(field.getName()),
                        BeanUtil.getFieldValue(baseDataVo, field.getName()))));
        lqw.eq("tenant_id", tenantId);
        return baseMapper.selectCount(lqw) + checkBuildInCount(baseDataVo, id) > 0;
    }

    /**
     * 判断唯一性
     *
     * @param baseDataVo 详情
     * @param id
     * @return 是否唯一
     */
    public Long checkBuildInCount(SysBaseDataVo baseDataVo, Long id) {
        Field[] fields = ReflectUtil.getFields(baseDataVo.getClass(), field ->
                field.isAnnotationPresent(FieldName.class));
        QueryWrapper<MBaseData> lqw = new QueryWrapper<>();
        lqw.eq("base_data_type", baseDataVo.getBaseDataType())
                .ne(!Objects.isNull(id), "base_data_id", id);
        lqw.and(q -> Arrays.stream(fields).forEach(field ->
                q.or().eq(Objects.nonNull(BeanUtil.getFieldValue(baseDataVo, field.getName())),
                        StringUtils.camelToUnderline(field.getName()),
                        BeanUtil.getFieldValue(baseDataVo, field.getName()))));
        return mBaseDataService.getBaseMapper().selectCount(lqw);
    }

    /**
     * 更新
     *
     * @param baseDataVo 更新信息
     * @return 是否成功
     */
    @CacheEvict(cacheNames = "baseData", allEntries = true)
    public BaseResult<Integer> updateBaseData(SysBaseDataVo baseDataVo) {
        if (Boolean.TRUE.equals(baseDataVo.getIsBuildIn())) {
            return BaseResult.ofFail(CommonErrorCode.SYS_BUILD_IN_FORBIDDEN_EDIT_DATA_EMPTY);
        }
        if (checkBaseDataNameUnique(baseDataVo, baseDataVo.getBaseDataId(), SecurityUtil.getUser().getTenantId())) {
            return BaseResult.ofFail(AdminErrorCode.REPETITION);
        }
        SysBaseData baseData = getById(baseDataVo.getBaseDataId());
        //验证唯一
        if (Objects.isNull(baseData)) {
            return BaseResult.ofFail(AdminErrorCode.NOT_EXIST);
        }

        BeanUtil.copyProperties(baseDataVo, baseData);
        int update = baseMapper.updateById(baseData);
        return BaseResult.ofSuccess(update);
    }

    /**
     * 批量删除
     *
     * @param idList 主键集合
     * @return 是否成功
     */
    @CacheEvict(cacheNames = "baseData", allEntries = true)
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<MBaseData> mAuxiliaries = mBaseDataService.listByIds(idList);
        if (CollUtil.isNotEmpty(mAuxiliaries)) {
            return BaseResult.ofFail(CommonErrorCode.SYS_BUILD_IN_FORBIDDEN_EDIT_DATA_EMPTY);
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
    @CacheEvict(cacheNames = "baseData", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        List<Long> idList = reqVo.getIdList();
        //客户自己的资料
        List<SysBaseData> sysAuxiliaries = listByIds(idList);
        if (CollUtil.isNotEmpty(sysAuxiliaries)) {
            QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "status");
        }
        List<MBaseData> mAuxiliaries = mBaseDataService.listByIds(idList);
        if (CollUtil.isNotEmpty(mAuxiliaries)) {
            Map<Long, Integer> sortMap = mAuxiliaries.stream().collect(Collectors.toMap(MBaseData::getBaseDataId, MBaseData::getSort));
            buildInDataRelateService.editRelatedStatus(reqVo.getStatus(), sortMap, DataRelateTypeEnum.BASIC_DATA);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取基础资料并转换为map
     *
     * @param baseDataType 基础资料类型
     * @return 基础资料map
     */
    @Cacheable(cacheNames = "baseData:baseDataMap", unless = "#result?.size() == 0")
    public Map<String, Object> baseDataMap(String baseDataType) {
        // 获取基础资料数据
        SysBaseDataReqVo baseDataReqVo = new SysBaseDataReqVo();
        baseDataReqVo.setBaseDataType(baseDataType);
        BaseResult<List<SysBaseDataPageVo>> baseDataListResult = this.getBaseDataList(baseDataReqVo);
        // 获取到结果之后
        if (!baseDataListResult.isSuccess()) {
            return Maps.newHashMap();
        }
        // 获取到完整的基础资料信息
        List<SysBaseDataPageVo> baseDataList = baseDataListResult.getData();
        if (CollUtil.isEmpty(baseDataList)) {
            return Maps.newHashMap();
        }
        // 封装数据
        Map<String, Object> dataMap;
        if (Objects.equals(baseDataType, BaseDataTypeConstants.TAX_RATE)) {
            dataMap = baseDataList.stream()
                    .collect(Collectors.toMap(custom -> custom.getBaseDataId().toString(),
                            SysBaseDataPageVo::getTaxRate,
                            (existing, replacement) -> existing));
        } else {
            dataMap = baseDataList.stream()
                    .collect(Collectors.toMap(custom -> custom.getBaseDataId().toString(),
                            SysBaseDataPageVo::getCnName,
                            (existing, replacement) -> existing));
        }
        return dataMap;
    }

    public List<BigDecimal> taxRate(String baseDataType) {
        // 获取基础资料数据
        SysBaseDataReqVo baseDataReqVo = new SysBaseDataReqVo();
        baseDataReqVo.setBaseDataType(baseDataType);
        BaseResult<List<SysBaseDataPageVo>> baseDataListResult = this.getBaseDataList(baseDataReqVo);
        // 获取到结果之后
        if (!baseDataListResult.isSuccess()) {
            return CollUtil.newArrayList();
        }
        // 获取到完整的基础资料信息
        List<SysBaseDataPageVo> baseDataList = baseDataListResult.getData();
        if (CollUtil.isEmpty(baseDataList)) {
            return CollUtil.newArrayList();
        }
        // 封装数据
        return baseDataList.stream()
                .map(SysBaseDataPageVo::getTaxRate)
                .collect(Collectors.toList());
    }

    /**
     * 获取内置资料数据
     *
     * @param baseDataType 基础资料类型
     * @param status       状态
     * @return 内置资料数据
     */
    public List<MBaseData> getBuildInInformation(String baseDataType, int status) {
        SysBaseDataReqVo reqVo = new SysBaseDataReqVo();
        reqVo.setBaseDataType(baseDataType);
        reqVo.setStatus(status);
        return mBaseDataService.getBuildInInformation(reqVo);
    }

    @CacheEvict(cacheNames = "baseData", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public void sort(List<SysSortVo> sortVos) {
        List<Long> ids = sortVos.stream().map(SysSortVo::getId).toList();
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        Map<Long, Integer> sortMap = sortVos.stream().collect(Collectors.toMap(SysSortVo::getId, SysSortVo::getSort, (s1, s2) -> s1));
        //用户自定义数据排序
        List<SysBaseData> sysBaseDatas = listByIds(ids);
        if (CollUtil.isNotEmpty(sysBaseDatas)) {
            sysBaseDatas.forEach(b -> b.setSort(sortMap.getOrDefault(b.getBaseDataId(), NumberConstants.ZERO)));
            updateBatchById(sysBaseDatas);
        }
        List<MBaseData> mBaseDatas = mBaseDataService.listByIds(ids);
        if (CollUtil.isNotEmpty(mBaseDatas)) {
            List<Long> mIdList = mBaseDatas.stream().map(MBaseData::getBaseDataId).toList();
            buildInDataRelateService.editSort(sortMap, mIdList, DataRelateTypeEnum.BASIC_DATA);
        }
    }
}
