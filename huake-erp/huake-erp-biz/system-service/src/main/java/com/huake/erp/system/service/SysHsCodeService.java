package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysHsCode;
import com.huake.erp.model.system.entity.SysHsCodeDeclarationElementsSetting;
import com.huake.erp.model.system.vo.req.SysHsCodeBatchUpdateVo;
import com.huake.erp.model.system.vo.req.SysHsCodeReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysHsCodeDeclarationElementsSettingMapper;
import com.huake.erp.system.dao.SysHsCodeMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 海关编码
 *
 * @author xiaokang
 * @since 2024-11-02
 */
@Service
@Slf4j
public class SysHsCodeService extends ServiceImpl<SysHsCodeMapper, SysHsCode> {

    @Resource
    private SysHsCodeDeclarationElementsSettingMapper declarationElementsSettingMapper;


    /**
     * 分页查询海关编码
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public Page<SysHsCode> queryByPage(SysHsCodeReqVo reqVo) {
        Page<SysHsCode> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.getPage(page, reqVo);
    }

    /**
     * 查询海关编码列表
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public List<SysHsCode> queryByList(SysHsCodeReqVo reqVo) {
        return baseMapper.queryByList(reqVo);
    }

    public List<SysHsCode> queryByListForProduct(Long orgId, List<String> keywords) {
        return baseMapper.queryByListForProduct(orgId, keywords);
    }

    /**
     * 查询正常状态的海关编码列表（关键字支持海关编码及中文名称搜索）
     *
     * @param reqVo 仅keyword 被使用
     * @return
     */
    public List<SysHsCode> queryNormalList(SysHsCodeReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        reqVo.setOrgId(orgId);
        return baseMapper.queryNormalList(reqVo);
    }


    /**
     * 查询海关编码详情
     *
     * @param hsId 主键
     * @return 单条数据
     */
    public BaseResult<SysHsCode> queryById(Long hsId) {
        SysHsCode sysHsCode = baseMapper.selectById(hsId);
        // 海关编码属于其它组织时按无数据处理
        if (sysHsCode == null || NormalDeleteEnum.DELETED.getKey().equals(sysHsCode.getDeleteFlag())
                || !Objects.equals(sysHsCode.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(AdminErrorCode.HS_CODE_NOT_EXIST);
        }
        sysHsCode.setDeclarationElements(getDeclarationElements(hsId));
        return BaseResult.ofSuccess(sysHsCode);
    }


    /**
     * 新增海关编码
     *
     * @param sysHsCode 实体
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(SysHsCode sysHsCode) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        if (check(sysHsCode, orgId)) {
            return BaseResult.ofFail(AdminErrorCode.HS_CODE_EXISTS);
        }
        sysHsCode.setOrgId(orgId);
        sysHsCode.setCreateName(user.getRealName());
        sysHsCode.setHsStatus(NormalDeleteEnum.NORMAL.getKey());
        int result = baseMapper.insert(sysHsCode);
        saveDeclarationElements(sysHsCode.getHsId(), sysHsCode.getDeclarationElements(), user.getTenantId());
        return BaseResult.ofSuccess(result);
    }


    private boolean check(SysHsCode sysHsCode, Long orgId) {
        // 校验是否存在海关编码+海关中文名重复的
        LambdaQueryWrapper<SysHsCode> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SysHsCode::getHsCnName, sysHsCode.getHsCnName())
                .eq(SysHsCode::getHsCode, sysHsCode.getHsCode())
                .eq(SysHsCode::getOrgId, orgId)
                .eq(SysHsCode::getHsStatus, NormalDeleteEnum.NORMAL.getKey())
                .eq(SysHsCode::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        if (sysHsCode.getHsId() != null) {
            lqw.ne(SysHsCode::getHsId, sysHsCode.getHsId());
        }
        long count = baseMapper.selectCount(lqw);
        return count > 0;
    }


    /**
     * 编辑海关编码
     *
     * @param sysHsCode 实体
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> update(SysHsCode sysHsCode) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        if (check(sysHsCode, orgId)) {
            return BaseResult.ofFail(AdminErrorCode.HS_CODE_EXISTS);
        }
        SysHsCode hsCode = baseMapper.selectById(sysHsCode.getHsId());
        if (hsCode == null || NormalDeleteEnum.DELETED.getKey().equals(hsCode.getDeleteFlag())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (NormalDeleteEnum.DELETED.getKey().equals(hsCode.getHsStatus())) {
            return BaseResult.ofFail(AdminErrorCode.HS_CODE_CAN_NOT_EDIT);
        }
        int result = baseMapper.updateById(sysHsCode);
        if (sysHsCode.getDeclarationElements() != null) {
            declarationElementsSettingMapper.delete(new LambdaQueryWrapper<SysHsCodeDeclarationElementsSetting>()
                    .eq(SysHsCodeDeclarationElementsSetting::getHsId, sysHsCode.getHsId()));
            saveDeclarationElements(sysHsCode.getHsId(), sysHsCode.getDeclarationElements(), user.getTenantId());
        }
        return BaseResult.ofSuccess(result);
    }

    private List<SysHsCodeDeclarationElementsSetting> getDeclarationElements(Long hsId) {
        return declarationElementsSettingMapper.selectList(new LambdaQueryWrapper<SysHsCodeDeclarationElementsSetting>()
                .eq(SysHsCodeDeclarationElementsSetting::getHsId, hsId)
                .orderByAsc(SysHsCodeDeclarationElementsSetting::getSort)
                .orderByAsc(SysHsCodeDeclarationElementsSetting::getSettingId));
    }

    /**
     * 批量按海关编码和海关中文名称查询申报要素。
     *
     * @param conditions 海关编码和海关中文名称查询条件
     * @return 匹配的海关编码及申报要素
     */
    public List<SysHsCode> getDeclarationElementsByCodeAndNames(List<SysHsCode> conditions) {
        if (CollUtil.isEmpty(conditions)) {
            return new ArrayList<>();
        }
        Map<HsCodeNameKey, SysHsCode> conditionMap = new LinkedHashMap<>();
        conditions.stream()
                .filter(item -> CharSequenceUtil.isNotBlank(item.getHsCode())
                        && CharSequenceUtil.isNotBlank(item.getHsCnName()))
                .forEach(item -> conditionMap.putIfAbsent(
                        new HsCodeNameKey(item.getHsCode(), item.getHsCnName()), item));
        if (conditionMap.isEmpty()) {
            return new ArrayList<>();
        }

        List<SysHsCode> conditionList = new ArrayList<>(conditionMap.values());
        SysHsCode firstCondition = conditionList.get(0);
        LambdaQueryWrapper<SysHsCode> queryWrapper = new LambdaQueryWrapper<SysHsCode>()
                .select(SysHsCode::getHsId, SysHsCode::getHsCode, SysHsCode::getHsCnName)
                .eq(SysHsCode::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysHsCode::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .and(wrapper -> {
                    wrapper.eq(SysHsCode::getHsCode, firstCondition.getHsCode())
                            .eq(SysHsCode::getHsCnName, firstCondition.getHsCnName());
                    conditionList.stream().skip(1).forEach(condition -> wrapper.or(pair -> pair
                            .eq(SysHsCode::getHsCode, condition.getHsCode())
                            .eq(SysHsCode::getHsCnName, condition.getHsCnName())));
                })
                .orderByAsc(SysHsCode::getHsStatus)
                .orderByDesc(SysHsCode::getCreateTime);
        List<SysHsCode> matchedHsCodes = baseMapper.selectList(queryWrapper);
        if (CollUtil.isEmpty(matchedHsCodes)) {
            return new ArrayList<>();
        }

        // 同一编码和名称可能存在历史过期数据，优先取启用且最新的一条。
        Map<HsCodeNameKey, SysHsCode> matchedMap = new LinkedHashMap<>();
        matchedHsCodes.forEach(item -> matchedMap.putIfAbsent(
                new HsCodeNameKey(item.getHsCode(), item.getHsCnName()), item));
        List<SysHsCode> result = new ArrayList<>(matchedMap.values());
        List<Long> hsIds = result.stream().map(SysHsCode::getHsId).toList();
        Map<Long, List<SysHsCodeDeclarationElementsSetting>> elementsMap = declarationElementsSettingMapper
                .selectList(new LambdaQueryWrapper<SysHsCodeDeclarationElementsSetting>()
                        .in(SysHsCodeDeclarationElementsSetting::getHsId, hsIds)
                        .orderByAsc(SysHsCodeDeclarationElementsSetting::getSort)
                        .orderByAsc(SysHsCodeDeclarationElementsSetting::getSettingId))
                .stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        SysHsCodeDeclarationElementsSetting::getHsId, LinkedHashMap::new,
                        java.util.stream.Collectors.toList()));
        result.forEach(item -> item.setDeclarationElements(elementsMap.getOrDefault(item.getHsId(), new ArrayList<>())));
        return result;
    }

    private record HsCodeNameKey(String hsCode, String hsCnName) {
    }

    private void saveDeclarationElements(Long hsId,
                                         List<SysHsCodeDeclarationElementsSetting> elements,
                                         Long tenantId) {
        if (CollUtil.isEmpty(elements)) {
            return;
        }
        for (int i = 0; i < elements.size(); i++) {
            SysHsCodeDeclarationElementsSetting element = elements.get(i);
            element.setSettingId(null);
            element.setHsId(hsId);
            element.setTenantId(tenantId);
            if (element.getSort() == null) {
                element.setSort(i + 1);
            }
        }
        elements.forEach(declarationElementsSettingMapper::insert);
    }


    /**
     * 批量删除海关编码
     *
     * @param idList 主键集合
     * @return 删除是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        // 校验数据有无引用
        long referenced = baseMapper.checkReferenced(idList, SecurityUtil.getUser().getOrgId());
        if (referenced > 0) {
            return BaseResult.ofFail(AdminErrorCode.HS_CODE_CAN_NOT_DELETE);
        }
        int deleted = baseMapper.logicBatchDelete(idList);
        declarationElementsSettingMapper.delete(new LambdaQueryWrapper<SysHsCodeDeclarationElementsSetting>()
                .in(SysHsCodeDeclarationElementsSetting::getHsId, idList));
        return BaseResult.ofSuccess(deleted);
    }


    /**
     * 过期海关编码
     *
     * @param hsId 操作id
     * @return 操作是否成功
     */
    public BaseResult<Integer> expire(Long hsId) {
        SysHsCode sysHsCode = baseMapper.selectById(hsId);
        if (sysHsCode == null || NormalDeleteEnum.DELETED.getKey().equals(sysHsCode.getDeleteFlag())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        sysHsCode.setHsStatus(NormalDeleteEnum.DELETED.getKey());
        int updated = baseMapper.updateById(sysHsCode);
        if (updated > 0) {
            // 消息提醒关联了要过期的产品创建人
            Object pdInfoDetailService = SpringUtil.getBean("pdInfoDetailService");
            // 反射调用
            ReflectUtil.invoke(pdInfoDetailService, "pushExpireMsg", Lists.newArrayList(hsId));
        }
        return BaseResult.ofSuccess(updated);
    }


    /**
     * 批量修改海关编码
     *
     * @param updateVo 修改入参
     * @return 操作是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> batchUpdate(SysHsCodeBatchUpdateVo updateVo) {
        List<Long> hsIds = updateVo.getHsIds();
        if (CollUtil.isEmpty(hsIds)) {
            return BaseResult.ofFail(CommonErrorCode.OPERATE_IS_EMPTY_INVALID);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        SysHsCodeReqVo reqVo = new SysHsCodeReqVo();
        reqVo.setHsIds(hsIds);
        reqVo.setOrgId(user.getOrgId());
        List<SysHsCode> sysHsCodes = queryByList(reqVo);
        if (CollUtil.isEmpty(sysHsCodes)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        List<SysHsCode> expireCodes = sysHsCodes.stream().filter(hsCode -> NormalDeleteEnum.DELETED.getKey().equals(hsCode.getHsStatus())).toList();
        if (CollUtil.isNotEmpty(expireCodes)) {
            return BaseResult.ofFail(AdminErrorCode.HS_CODE_CAN_NOT_EDIT);
        }
        SysHsCode sysHsCode = BeanUtil.copyProperties(updateVo, SysHsCode.class);
        sysHsCode.setUpdateTime(new Date());
        sysHsCode.setUpdateBy(user.getUserId());
        baseMapper.batchUpdate(sysHsCode, hsIds);
        // 修改关联的产品档案详情海关信息 检验检疫和监管条件除外 因为产品档案没有检验检疫和监管条件
        if (!(CharSequenceUtil.isNotBlank(updateVo.getHsInspection()) || CharSequenceUtil.isNotBlank(updateVo.getHsRegulatory()))) {
            Object pdInfoDetailService = SpringUtil.getBean("pdInfoDetailService");
            // 反射调用
            ReflectUtil.invoke(pdInfoDetailService, "batchUpdateHsCode", updateVo);
        }
        return BaseResult.ofSuccess();
    }

    public Integer selectUsefulByCodeAndName(String customsCode, String customsCnName) {
        if (CharSequenceUtil.isBlank(customsCode) || CharSequenceUtil.isBlank(customsCnName)) {
            return null;
        }
        return baseMapper.selectUsefulByCodeAndName(customsCode, customsCnName);
    }

    public Page<String> getHsMeterUnitNameList(Page<String> page) {
        return baseMapper.getHsMeterUnitNameList(page, SecurityUtil.getUser().getOrgId());
    }
}
