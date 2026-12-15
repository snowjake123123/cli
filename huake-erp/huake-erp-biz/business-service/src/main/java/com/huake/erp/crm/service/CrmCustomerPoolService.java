package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerPoolMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.es.CrmPoolEsService;
import com.huake.erp.crm.util.CrmAdvancedConditionUtil;
import com.huake.erp.crm.vo.req.CrmCustomerPoolMoveReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerPoolQueryReqVo;
import com.huake.erp.crm.vo.req.CrmPageAdvancedConditionVo;
import com.huake.erp.crm.vo.resp.CrmCustomerPoolPageVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.enums.LangEnum;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2022-12-27
 */
@Service
@Slf4j
public class CrmCustomerPoolService extends ServiceImpl<CrmCustomerPoolMapper, CrmCustomerBase> {

    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmBlackListService crmBlackListService;
    @Resource
    private CrmPoolEsService crmPoolEsService;
    @Resource
    private CrmCustomerTagService crmCustomerTagService;
    @Resource
    private CrmCustomerFavouriteService crmCustomerFavouriteService;

    /**
     * 客户池列表
     *
     * @param queryReqVo 客户池列表查询条件
     * @return 满足条件数据
     */
    public BaseResult<Page<CrmCustomerPoolPageVo>> getCustomerPoolList(CrmCustomerPoolQueryReqVo queryReqVo) {
        Integer pageNum = queryReqVo.getPageNum();
        Integer pageSize = queryReqVo.getPageSize();
        Page<CrmCustomerPoolPageVo> page = new Page<>(pageNum, pageSize);
        setParam(queryReqVo);
        Page<CrmCustomerPoolPageVo> result;
        if (dictTypeService.selectEsEnabledDictData()) {
            result = crmPoolEsService.pageCustomerFromEs(queryReqVo, page);
        } else {
            result = baseMapper.getCustomerPoolList(queryReqVo, page);
        }
        // 设置缓存
        if (CollUtil.isNotEmpty(result.getRecords())) {
            // 设置客户标签
            setCustomerTags(result.getRecords());
            // 设置当前操作人收藏信息
            setFavouriteStatus(result.getRecords());
            // 设置客户国家名称
            setCrmDetail(result.getRecords());
        }

        return BaseResult.ofSuccess(result);
    }

    private void setFavouriteStatus(List<CrmCustomerPoolPageVo> records) {
        List<Long> crmIds = records.stream().map(CrmCustomerPoolPageVo::getCustomerId).toList();
        if (CollUtil.isNotEmpty(crmIds)) {
            List<Long> favouriteCrmIds = crmCustomerFavouriteService.listCrmIdsByPageCrm(crmIds);
            records.forEach(i -> {
                if (favouriteCrmIds.contains(i.getCustomerId())) {
                    i.setHasFavourite(true);
                }
            });
        }
    }

    /**
     * @param moveReqVo 客户池移动操作入参
     * @return 操作数量
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIds", fieldType = List.class)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> move(CrmCustomerPoolMoveReqVo moveReqVo) {
        return crmBlackListService.doMove(moveReqVo.getCustomerIds(), moveReqVo.getTarget(), moveReqVo.getReason(),
                CustomerStatusEnum.CUSTOMER_POOL.getValue());
    }

    /**
     * 结束时间设置
     *
     * @param queryReqVo 查询条件
     */
    public void setParam(CrmCustomerPoolQueryReqVo queryReqVo) {
        // 高级搜索联系时间筛选 rangeType 换算（列表/漏斗共用本入口，幂等仅首次生效）
        CustomerFilterRangeTypeEnum.resolvePeriod(queryReqVo.getContactTimeFilter());
        // 高级搜索设置条件
        setAdvancedValue(queryReqVo);
        if (Objects.nonNull(queryReqVo.getEndDate())) {
            queryReqVo.setEndDate(DateUtils.addDays(queryReqVo.getEndDate(), NumberConstants.INTEGER_ONE));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        queryReqVo.setOrgId(user.getOrgId());
        // 设置语言版本
        queryReqVo.setLang(UserLocaleContextHolder.getLocale().getLanguage());
    }

    private void setCustomerTags(List<CrmCustomerPoolPageVo> crmCustomerListVoPage) {
        List<Long> customerIds = crmCustomerListVoPage.stream().map(CrmCustomerPoolPageVo::getCustomerId).toList();
        List<CrmCustomerTag> crmCustomerTags = crmCustomerTagService.getCustomerTagsByCustomerIds(customerIds);
        if (CollUtil.isEmpty(crmCustomerTags)) {
            return;
        }
        Map<Long, List<CrmCustomerTag>> customerTagMap = crmCustomerTags.stream()
                .collect(Collectors.groupingBy(CrmCustomerTag::getCustomerId));
        for (CrmCustomerPoolPageVo crmCustomerListVo : crmCustomerListVoPage) {
            if (customerTagMap.containsKey(crmCustomerListVo.getCustomerId())) {
                crmCustomerListVo.setCustomerTags(customerTagMap.get(crmCustomerListVo.getCustomerId()));
            }
        }
    }

    /**
     * 高级搜索默认值设置
     *
     * @param queryReqVo 高级搜索条件
     */
    private void setAdvancedValue(CrmCustomerPoolQueryReqVo queryReqVo) {
        List<CrmPageAdvancedConditionVo> advancedList = queryReqVo.getAdvancedList();
        if (CollUtil.isEmpty(advancedList)) {
            return;
        }
        CrmAdvancedConditionUtil.normalizeKeywordValues(advancedList);
        List<CrmPageAdvancedConditionVo> advancedDetail = Lists.newArrayList();
        List<CrmPageAdvancedConditionVo> advancedBase = Lists.newArrayList();
        for (CrmPageAdvancedConditionVo crmPageAdvancedConditionVo : advancedList) {
            Integer key = crmPageAdvancedConditionVo.getKey();
            if (CollUtil.isEmpty(crmPageAdvancedConditionVo.getValue())) {
                continue;
            }
            // 字段：0-客户编码，1-成交状态，2-跟进状态，3-客户来源，4-客户等级，5-客户类型，6-业务类型，7-分管人，
            // 8-地理区域，9-国家，10-城市，11-创建人，12-关注产品，13-关注行业，14-联系时间
            switch (key) {
                case 0, 1, 2, 3, 4, 5, 6, 11 -> advancedBase.add(crmPageAdvancedConditionVo);
                case 8, 9, 10, 12 -> advancedDetail.add(crmPageAdvancedConditionVo);
                case 13 -> queryReqVo.setAdvancedIndustry(crmPageAdvancedConditionVo);
                case 14 -> advancedBase.add(crmPageAdvancedConditionVo);
                default -> log.error("高级搜索字段异常：{}", crmPageAdvancedConditionVo);
            }
        }
        queryReqVo.setAdvancedDetail(advancedDetail);
        queryReqVo.setAdvancedBase(advancedBase);
    }

    /**
     * 设置客户详情
     *
     * @param crmCustomerListVoPage 客户列表
     */
    public void setCrmDetail(List<CrmCustomerPoolPageVo> crmCustomerListVoPage) {
        if (!LangEnum.localLanguage(UserLocaleContextHolder.getLocale().getLanguage())) {
            for (CrmCustomerPoolPageVo customerPoolPageVo : crmCustomerListVoPage) {
                customerPoolPageVo.setCountryName(customerPoolPageVo.getCountryNameEn());
            }
        }
    }
}
