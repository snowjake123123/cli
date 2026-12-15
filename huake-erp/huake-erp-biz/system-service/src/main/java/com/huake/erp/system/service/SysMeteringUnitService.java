package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DataRelateTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysBuildInDataRelate;
import com.huake.erp.model.system.entity.SysMeteringUnit;
import com.huake.erp.model.system.entity.buildin.MMeteringUnit;
import com.huake.erp.model.system.vo.req.SysMeteringUnitReqVo;
import com.huake.erp.model.system.vo.req.SysMeteringUnitVo;
import com.huake.erp.model.system.vo.req.SysSortVo;
import com.huake.erp.model.system.vo.resp.SysMeteringUnitPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysMeteringUnitMapper;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.user.util.DictUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 计量单位信息表(SysMeteringUnit)表服务实现类
 *
 * @author kimi
 * @since 2022-11-22
 */
@Service
@Slf4j
public class SysMeteringUnitService extends ServiceImpl<SysMeteringUnitMapper, SysMeteringUnit> {

    @Resource
    private MMeteringUnitService mMeteringUnitService;
    @Resource
    private SysBuildInDataRelateService buildInDataRelateService;
    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private SysDictTypeService sysDictTypeService;

    /**
     * 通过ID查询单条数据
     *
     * @param unitId 主键
     * @return 实例对象
     */
    public BaseResult<SysMeteringUnitPageVo> selectMeteringUnitById(Long unitId) {
        log.info("For details of units of measurement，id：{}", unitId);
        SysMeteringUnitPageVo data = baseMapper.selectMeteringUnitById(unitId, SecurityUtil.getUser().getTenantId());
        if (Objects.equals(data.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            data.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, UserLocaleContextHolder.getLocale()));
        }
        return BaseResult.ofSuccess(data);
    }

    private static void setI18nUnitTypeName(Map<String, String> zhEnMap,
                                            SysMeteringUnitPageVo sysMeteringUnitPageVo) {
        // 获取原始的逗号分隔单位类型字符串（先判空再 trim：UAT 存在 unitTypeName 为 null 的历史数据）
        String unitTypeName = sysMeteringUnitPageVo.getUnitTypeName();
        if (CharSequenceUtil.isBlank(unitTypeName)) {
            return;
        }
        String originalUnitType = unitTypeName.trim();
        // 空值校验：trim 后为空直接跳过（或保留空值）
        if (CharSequenceUtil.isBlank(originalUnitType)) {
            return;
        }
        // 3. 拆分逗号分隔的字符串为单个类型列表（处理可能的空格，如 "长度, 重量" → 去掉空格）
        List<String> unitTypeList = CharSequenceUtil.splitTrim(originalUnitType, ",");

        // 4. 遍历每个类型，做国际化转换
        List<String> translatedList = CollUtil.trans(unitTypeList, r -> zhEnMap.getOrDefault(r, r)).stream().toList();
        // 5. 重新拼接为逗号分隔的字符串
        sysMeteringUnitPageVo.setUnitTypeName(CollUtil.join(translatedList, StrUtil.COMMA));
    }

    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<SysMeteringUnitPageVo>> queryPage(SysMeteringUnitReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<SysMeteringUnitPageVo> meteringUnitPageVos = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setTenantId(user.getTenantId());
        reqVo.setOrgId(user.getOrgId());
        if (CollUtil.isNotEmpty(reqVo.getUnitTypeValues())) {
            reqVo.setUnitTypeNames(DictUtils.getDictLabelList(DictDataEnum.METERING_UNIT_TYPE.getDictType(),
                    reqVo.getUnitTypeValues().stream().map(String::valueOf).toList()));
        }
        meteringUnitPageVos = baseMapper.selectMeteringUnitList(reqVo, meteringUnitPageVos);
        Locale locale = UserLocaleContextHolder.getLocale();
        Map<String, String> valueValueMap = sysDictTypeService.dictDataI18nValueMap(DictDataEnum.METERING_UNIT_TYPE.getDictType(), locale);
        if (CollUtil.isNotEmpty(meteringUnitPageVos.getRecords())) {
            String createName = i18nConverter.convertConstant(CommonConstants.SYSTEM_BUILT_IN, locale);
            for (SysMeteringUnitPageVo data : meteringUnitPageVos.getRecords()) {
                if (Objects.equals(data.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                    data.setCreateName(createName);
                }
                setI18nUnitTypeName(valueValueMap, data);
            }
        }

        return BaseResult.ofSuccess(meteringUnitPageVos);
    }

    /**
     * 列表
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<SysMeteringUnitPageVo>> selectMeteringUnitList(SysMeteringUnitReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setTenantId(user.getTenantId());
//        reqVo.setOrgId(user.getOrgId());
        if (CollUtil.isNotEmpty(reqVo.getUnitTypeValues())) {
            reqVo.setUnitTypeNames(DictUtils.getDictLabelList(DictDataEnum.METERING_UNIT_TYPE.getDictType(),
                    reqVo.getUnitTypeValues().stream().map(String::valueOf).toList()));
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        Map<String, String> znEnMap = sysDictTypeService.dictDataI18nValueMap(DictDataEnum.METERING_UNIT_TYPE.getDictType(), locale);
        List<SysMeteringUnitPageVo> data = baseMapper.selectMeteringUnitList(reqVo);
        if (CollUtil.isNotEmpty(data)) {
            for (SysMeteringUnitPageVo sysMeteringUnitPageVo : data) {
                setI18nUnitTypeName(znEnMap, sysMeteringUnitPageVo);
            }
        }
        return BaseResult.ofSuccess(data);
    }

    /**
     * 下拉列表
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<List<SysMeteringUnitPageVo>> listPullDown(SysMeteringUnitReqVo reqVo) {
        log.info("For listPullDown of units of measurement，filter conditions：{}", reqVo);
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(reqVo.getUnitTypeValues())) {
            reqVo.setUnitTypeNames(DictUtils.getDictLabelList(DictDataEnum.METERING_UNIT_TYPE.getDictType(),
                    reqVo.getUnitTypeValues().stream().map(String::valueOf).toList()));
        }
        List<SysMeteringUnitPageVo> sysMeteringUnitPageVos = selectMeteringUnitList(reqVo).getData();
        return BaseResult.ofSuccess(sysMeteringUnitPageVos);
    }

    /**
     * 新增数据
     *
     * @param meteringUnitVo 实例对象
     * @return 实例对象
     */
    public BaseResult<Integer> insert(SysMeteringUnitVo meteringUnitVo) {
        if (checkMeteringUnitName(meteringUnitVo)) {
            return BaseResult.ofFail(AdminErrorCode.METERING_UNIT_EXIST);
        }
        SysMeteringUnit meteringUnit = new SysMeteringUnit();
        BeanUtils.copyProperties(meteringUnitVo, meteringUnit);
        String unitTypeName = CollUtil.join(meteringUnitVo.getUnitTypeName(), ",");
        meteringUnit.setUnitTypeName(unitTypeName);
        meteringUnit.setUnitId(IdWorker.getId());
        meteringUnit.setIsBuildIn(Boolean.FALSE);
        SecurityUserInfo user = SecurityUtil.getUser();
        meteringUnit.setOrgId(user.getOrgId());
        meteringUnit.setUnitStatus(EnableDisableEnum.ENABLE.getValue());
        // 获取最大排序值
        Integer maxSort = baseMapper.getMaxSort(user.getOrgId());
        meteringUnit.setSort(ObjectUtil.defaultIfNull(maxSort, NumberConstants.ZERO) + NumberConstants.ONE);
        return BaseResult.ofSuccess(baseMapper.insert(meteringUnit));
    }

    /**
     * 校验计量单位唯一性
     *
     * @param meteringUnitVo 计量单位
     * @return 是否唯一
     */
    private boolean checkMeteringUnitName(SysMeteringUnitVo meteringUnitVo) {
        log.info("For checkMeteringUnitName of units of measurement，vo：{}", meteringUnitVo);
        LambdaQueryWrapper<SysMeteringUnit> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SysMeteringUnit::getUnitNameCn, meteringUnitVo.getUnitNameCn())
                .eq(SysMeteringUnit::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(SysMeteringUnit::getOrgId, SecurityUtil.getUser().getOrgId())
                .ne(!Objects.isNull(meteringUnitVo.getUnitId()) && meteringUnitVo.getUnitId() != 0,
                        SysMeteringUnit::getUnitId, meteringUnitVo.getUnitId());
        long count = baseMapper.selectCount(lqw);
        count += baseMapper.selectBuildIn(meteringUnitVo);
        return count > 0;
    }

    /**
     * 修改数据
     *
     * @param meteringUnitVo 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> update(SysMeteringUnitVo meteringUnitVo) {
        log.info("For update of units of measurement，vo：{}", meteringUnitVo);
        if (Boolean.TRUE.equals(meteringUnitVo.getIsBuildIn())) {
            return BaseResult.ofSuccess(CommonErrorCode.BUILT_IN_MATERIALS_ARE_NOT_ALLOWED_TO_BE_MODIFIED);
        }
        if (checkMeteringUnitName(meteringUnitVo)) {
            return BaseResult.ofFail(AdminErrorCode.METERING_UNIT_EXIST);
        }
        SysMeteringUnit meteringUnit = getById(meteringUnitVo.getUnitId());
        if (Objects.isNull(meteringUnit)
                || Objects.equals(meteringUnit.getDeleteFlag(), NormalDeleteEnum.DELETED.getKey())) {
            return BaseResult.ofFail(AdminErrorCode.METERING_UNIT_NOT_EXIST);
        }
        BeanUtil.copyProperties(meteringUnitVo, meteringUnit);
        String unitTypeName = CollUtil.join(meteringUnitVo.getUnitTypeName(), ",");
        meteringUnit.setUnitTypeName(unitTypeName);
        return BaseResult.ofSuccess(baseMapper.updateById(meteringUnit));
    }

    /**
     * 删除数据
     *
     * @param unitIds 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteMeteringUnit(List<Long> unitIds) {
        log.info(" delete  units，unitIds：{}", unitIds);
        if (CollUtil.isEmpty(unitIds)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        List<MMeteringUnit> meteringUnits = mMeteringUnitService.listByIds(unitIds);
        if (CollUtil.isNotEmpty(meteringUnits)) {
            return BaseResult.ofFail(AdminErrorCode.BUILTIN_MATERIALS_CANNOT_BE_DELETED);
        }

        return BaseResult.ofSuccess(baseMapper.logicBatchDelete(unitIds));
    }

    /**
     * 启用和禁用
     *
     * @param reqVo 主键
     * @return 是否成功
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        List<Long> idList = reqVo.getIdList();
        //客户自己的资料
        List<SysMeteringUnit> sysAuxiliaries = listByIds(idList);
        if (CollUtil.isNotEmpty(sysAuxiliaries)) {
            QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "unit_status");
        }
        List<MMeteringUnit> meteringUnits = mMeteringUnitService.listByIds(idList);
        if (CollUtil.isNotEmpty(meteringUnits)) {
            Map<Long, Integer> sortMap = meteringUnits.stream().collect(Collectors.toMap(MMeteringUnit::getUnitId, MMeteringUnit::getSort));
            buildInDataRelateService.editRelatedStatus(reqVo.getStatus(), sortMap, DataRelateTypeEnum.UNIT_MEASUREMENT);
        }
        return BaseResult.ofSuccess();
    }


    public Map<Long, String> selectUnitCnNameMapByIds(Set<Long> unitIds) {
        log.info("selectUnitCnNameMapByIds of units，unitIds：{}", unitIds);
        return Maps.transformEntries(baseMapper.selectUnitCnNameMapByIds(unitIds, SecurityUtil.getUser().getOrgId()), (k, v) -> v.get("unit_name_cn"));
    }

    public Map<Long, String> selectUnitCnNameMap() {
        return Maps.transformEntries(baseMapper.selectUnitCnNameMap(SecurityUtil.getUser().getOrgId()), (k, v) -> v.get("unit_name_cn"));
    }

    @Transactional(rollbackFor = Exception.class)
    public void sort(List<SysSortVo> sortVos) {
        List<Long> ids = sortVos.stream().map(SysSortVo::getId).toList();
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        Map<Long, Integer> sortMap = sortVos.stream().collect(Collectors.toMap(SysSortVo::getId, SysSortVo::getSort, (s1, s2) -> s1));
        //用户自定义数据排序
        List<SysMeteringUnit> sysMeteringUnits = listByIds(ids);
        if (CollUtil.isNotEmpty(sysMeteringUnits)) {
            sysMeteringUnits.forEach(meteringUnit -> meteringUnit.setSort(sortMap.getOrDefault(meteringUnit.getUnitId(), NumberConstants.ZERO)));
            updateBatchById(sysMeteringUnits);
        }
        //内置数据排序
        List<MMeteringUnit> meteringUnits = mMeteringUnitService.listByIds(ids);
        if (CollUtil.isNotEmpty(meteringUnits)) {
            List<Long> mIdList = meteringUnits.stream().map(MMeteringUnit::getUnitId).toList();
            buildInDataRelateService.editSort(sortMap, mIdList, DataRelateTypeEnum.UNIT_MEASUREMENT);
        }
    }

    /**
     * 获取计量单位信息（键为中文名）
     * 同名单位自建优先保留（与「中文名+英文名」复合键解析口径一致），两个内置同名保留先遍历者；
     * 产品 Excel 导入链路按中文名取单位的 en/symbol，依赖本口径避免同名配错。
     *
     * @return 计量单位信息
     */
    public Map<String, SysMeteringUnitPageVo> getUnitMap() {
        SysMeteringUnitReqVo reqVo = new SysMeteringUnitReqVo();
        reqVo.setPageSize(Integer.MAX_VALUE);
        BaseResult<List<SysMeteringUnitPageVo>> result = selectMeteringUnitList(reqVo);
        if (!result.isSuccess()) {
            return Maps.newHashMap();
        }
        List<SysMeteringUnitPageVo> meteringUnitPageVoList = result.getData();
        // 同名折叠：仅当新单位为自建且已有值为内置时覆盖，保证自建优先
        return meteringUnitPageVoList.stream().collect(Collectors.toMap(SysMeteringUnitPageVo::getUnitNameCn, Function.identity(),
                (oldValue, newValue) -> Boolean.FALSE.equals(newValue.getIsBuildIn()) && !Boolean.FALSE.equals(oldValue.getIsBuildIn())
                        ? newValue : oldValue));
    }

    /**
     * 批量回填产品行的计量单位英文名与符号，供单据保存链路兜底（不信任前端传值）。
     * 回填规则：按「中文名+英文名」复合键解析（行上已有英文名时参与精确匹配）；
     * 英文名仅补空不覆盖；符号以单位资料为准直接覆盖；未解析到单位的行保持原状。
     *
     * @param rows        产品行集合，允许为空
     * @param cnGetter    行上计量单位中文名的取值函数
     * @param enGetter    行上计量单位英文名的取值函数
     * @param enSetter    行上计量单位英文名的赋值函数
     * @param symbolSetter 行上计量单位符号的赋值函数
     * @param <T>         产品行类型
     */
    public <T> void enrichMeterUnit(List<T> rows, Function<T, String> cnGetter, Function<T, String> enGetter,
                                    BiConsumer<T, String> enSetter, BiConsumer<T, String> symbolSetter) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        // 1. 按中文名收集待解析单位，英文名取首个非空行值用于精确匹配
        Map<String, String> cnToEnMap = new HashMap<>(rows.size());
        for (T row : rows) {
            String cnName = cnGetter.apply(row);
            if (CharSequenceUtil.isBlank(cnName) || cnToEnMap.containsKey(cnName)) {
                continue;
            }
            cnToEnMap.put(cnName, enGetter.apply(row));
        }
        // 2. 批量解析启用状态单位（自建优先、内置兜底）
        Map<String, SysMeteringUnit> unitMap = resolveUnitEnNameMap(cnToEnMap);
        // 3. 英文名仅补空，符号以单位资料为准
        int enrichedCount = 0;
        int missedCount = 0;
        for (T row : rows) {
            SysMeteringUnit unit = unitMap.get(cnGetter.apply(row));
            if (Objects.isNull(unit)) {
                missedCount++;
                continue;
            }
            if (CharSequenceUtil.isBlank(enGetter.apply(row))) {
                enSetter.accept(row, unit.getUnitNameEn());
            }
            symbolSetter.accept(row, unit.getUnitSymbol());
            enrichedCount++;
        }
        log.info("enrichMeterUnit >>> 行数[{}]，解析成功[{}]，未解析[{}]", rows.size(), enrichedCount, missedCount);
    }

    /**
     * 按「中文名+英文名」复合键解析当前用户组织可见范围内、启用状态的计量单位。
     * 匹配规则：先按（中文名+英文名）精确匹配，组织内自建单位优先、系统内置单位兜底；
     * 英文名为空时退化为仅按中文名匹配（兼容存量数据与旧版移动端）；
     * 内置单位同时校验本组织的停用关系（sys_build_in_data_relate）；多命中且无法按英文名区分时取自建单位并记录告警。
     *
     * @param meterUnitName   计量单位中文名称，空白返回 null
     * @param meterUnitEnName 计量单位英文名称，可空，空时按中文名退化匹配
     * @return 匹配到的单位（内置单位统一转换为 SysMeteringUnit 结构），未匹配返回 null
     */
    public SysMeteringUnit resolveUnit(String meterUnitName, String meterUnitEnName) {
        if (CharSequenceUtil.isBlank(meterUnitName)) {
            return null;
        }
        // HashMap 允许 value 为 null（Map.of 不允许）：英文名为空时按中文名退化匹配
        Map<String, String> cnToEnNameMap = new HashMap<>(1);
        cnToEnNameMap.put(meterUnitName, meterUnitEnName);
        return resolveUnitEnNameMap(cnToEnNameMap).get(meterUnitName);
    }

    /**
     * 批量按「中文名+英文名」复合键解析计量单位，供保存、导入等链路一次性回填英文名与符号。
     * 匹配规则与 {@link #resolveUnit(String, String)} 一致，仅执行两次数据库查询（自建表+内置表），
     * 返回键为中文名，值为解析结果；未匹配到单位的中文名不出现在结果中。
     *
     * @param cnToEnNameMap 中文名称到英文名称的映射，英文名允许为空值（按中文名退化匹配）
     * @return 中文名称到匹配单位的映射
     */
    public Map<String, SysMeteringUnit> resolveUnitEnNameMap(Map<String, String> cnToEnNameMap) {
        if (CollUtil.isEmpty(cnToEnNameMap)) {
            return Maps.newHashMap();
        }
        // 1. 查询组织内启用状态的自建单位
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = Objects.isNull(user) ? null : user.getOrgId();
        Set<String> cnNames = cnToEnNameMap.keySet();
        List<SysMeteringUnit> sysUnits = list(new LambdaQueryWrapper<SysMeteringUnit>()
                .in(SysMeteringUnit::getUnitNameCn, cnNames)
                .eq(SysMeteringUnit::getUnitStatus, EnableDisableEnum.ENABLE.getValue())
                .eq(Objects.nonNull(orgId), SysMeteringUnit::getOrgId, orgId)
                .orderByDesc(SysMeteringUnit::getSort));

        // 2. 查询内置单位并剔除本组织已停用的（无停用关系默认启用）
        List<MMeteringUnit> buildInUnits = mMeteringUnitService.list(new LambdaQueryWrapper<MMeteringUnit>()
                .in(MMeteringUnit::getUnitNameCn, cnNames)
                .eq(MMeteringUnit::getUnitStatus, EnableDisableEnum.ENABLE.getValue())
                .orderByDesc(MMeteringUnit::getSort));
        Set<Long> disabledBuildInIds = Objects.isNull(orgId) ? Sets.newHashSet()
                : buildInDataRelateService.list(new LambdaQueryWrapper<SysBuildInDataRelate>()
                        .eq(SysBuildInDataRelate::getDataType, DataRelateTypeEnum.UNIT_MEASUREMENT.getValue())
                        .eq(SysBuildInDataRelate::getOrgId, orgId)
                        .eq(SysBuildInDataRelate::getIsEnabled, EnableDisableEnum.DISABLE.getValue()))
                        .stream().map(SysBuildInDataRelate::getDataId).collect(Collectors.toSet());

        // 3. 按中文名分组：自建优先、内置兜底；带英文名时优先精确匹配英文名
        Map<String, List<SysMeteringUnit>> candidatesMap = new HashMap<>();
        sysUnits.forEach(unit -> candidatesMap.computeIfAbsent(unit.getUnitNameCn(), k -> new ArrayList<>()).add(unit));
        buildInUnits.stream().filter(unit -> !disabledBuildInIds.contains(unit.getUnitId()))
                .forEach(unit -> {
                    SysMeteringUnit converted = new SysMeteringUnit();
                    BeanUtil.copyProperties(unit, converted);
                    converted.setIsBuildIn(Boolean.TRUE);
                    candidatesMap.computeIfAbsent(unit.getUnitNameCn(), k -> new ArrayList<>()).add(converted);
                });
        Map<String, SysMeteringUnit> result = new HashMap<>(cnNames.size());
        cnToEnNameMap.forEach((cnName, enName) -> {
            List<SysMeteringUnit> candidates = candidatesMap.get(cnName);
            if (CollUtil.isEmpty(candidates)) {
                return;
            }
            SysMeteringUnit matched = CharSequenceUtil.isNotBlank(enName)
                    ? candidates.stream().filter(c -> enName.equals(c.getUnitNameEn())).findFirst()
                    .orElseGet(() -> candidates.get(0))
                    : candidates.get(0);
            if (candidates.size() > 1 && CharSequenceUtil.isBlank(enName)) {
                log.warn("resolveUnitEnNameMap >>> 单位中文名[{}]存在多个候选（自建+内置），按自建优先规则取值", cnName);
            }
            result.put(cnName, matched);
        });
        log.info("resolveUnitEnNameMap >>> 待解析单位[{}]个，命中[{}]个", cnToEnNameMap.size(), result.size());
        return result;
    }

}
