package com.huake.erp.crm.service.app;

import com.huake.erp.system.service.CrmFollowupSettingsService;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.app.CrmCustomerBaseFunnelAppMapper;
import com.huake.erp.crm.service.CrmCommonService;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.service.es.CrmOpenFunnelEsService;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.req.app.CrmCustomerBaseFunnelRangeReqVo;
import com.huake.erp.crm.vo.req.app.CrmOpenPoolBaseConditionAppReqVo;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictTypeService;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 移动端 动态数据获取服务
 *
 * @author heyangyang
 * @since 2024-01-26
 */

@Service
public class CrmCustomerBaseFunnelAppService {

    @Resource
    private CrmCustomerBaseFunnelAppMapper crmCustomerBaseFunnelAppMapper;
    @Resource
    private CustomerCommonAppService customerCommonAppService;
    @Resource
    private CrmFollowupSettingsService followupSettingsService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private SysAuxiliaryService sysAuxiliaryService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private CrmOpenFunnelEsService crmOpenFunnelEsService;
    @Resource
    private CrmCommonService crmCommonService;

    /**
     * app端获取我的客户/全部客户
     * <p>
     * 需要根据菜单权限过滤 判断目前用户有哪些私海客户菜单
     * 根据私海客户菜单中判断是否存在我的客户
     * 1. 存在全部客户 只需查询全部客户即可
     *
     * @return 1 我的 2 全部
     */
    public BaseResult<Integer> myCustomer() {
        CrmCustomerBaseFunnelRangeReqVo rangeReqVo = customerCommonAppService.getRangeReqVo();
        if (Boolean.FALSE.equals(rangeReqVo.getQuery())) {
            return BaseResult.ofSuccess(NumberConstants.TWO);
        }

        if (Boolean.TRUE.equals(rangeReqVo.getFollowedUp()) && !Boolean.TRUE.equals(rangeReqVo.getAll())) {
            SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
            followupSettingsService.prepare(rangeReqVo, simpleUser.getOrgId(), simpleUser.getTenantId());
        }
        // 查询客户数量
        Integer count = crmCustomerBaseFunnelAppMapper.count(rangeReqVo);
        return BaseResult.ofSuccess(count > NumberConstants.ZERO ? NumberConstants.ONE : NumberConstants.TWO);
    }

    /**
     * 公海池客户来源
     *
     * @return 公海池客户来源
     */
    public BaseResult<List<SysAuxiliaryPageVo>> openPoolCustomerSource() {
        CrmOpenPoolBaseConditionAppReqVo condition = getBaseOpenPoolCondition();
        List<Long> sourceIds = crmCustomerBaseFunnelAppMapper.openPoolCustomerSource(condition);
        return BaseResult.ofSuccess(getAuxiliary(sourceIds, AuxiliaryConstants.AUXILIARY_CUSTOMER_SOURCE));
    }

    /**
     * 客户成交状态
     *
     * @return 客户成交状态
     */
    public BaseResult<List<SysDictData>> openPoolDealStatus() {
        CrmOpenPoolBaseConditionAppReqVo condition = getBaseOpenPoolCondition();
        List<String> dealIds = crmCustomerBaseFunnelAppMapper.openPoolDealStatus(condition);
        return BaseResult.ofSuccess(getDictDatas(dealIds, DictDataEnum.CRM_DEAL_STATUS));
    }

    /**
     * 客户跟进状态
     *
     * @return 客户跟进状态
     */
    public BaseResult<List<String>> openPoolTraceStatus() {
        CrmOpenPoolBaseConditionAppReqVo condition = getBaseOpenPoolCondition();
        return BaseResult.ofSuccess(crmCustomerBaseFunnelAppMapper.openPoolTraceStatus(condition));
    }

    /**
     * 业务类型
     *
     * @return 业务类型
     */
    public BaseResult<List<SysBaseDataPageVo>> openPoolBusinessType() {
        CrmOpenPoolBaseConditionAppReqVo condition = getBaseOpenPoolCondition();
        List<Long> businessTypeIds = crmCustomerBaseFunnelAppMapper.openPoolBusinessType(condition);
        return BaseResult.ofSuccess(getBaseDatas(businessTypeIds, BaseDataTypeConstants.BUSINESS_TYPE));


    }

    /**
     * 公海池客户部门
     *
     * @return 公海池客户部门
     */
    public BaseResult<List<SysDept>> openPoolCustomerDepartment() {
        CrmOpenPoolQueryReqVo crmOpenPoolReqVo = new CrmOpenPoolQueryReqVo();
        crmOpenPoolService.setRange(crmOpenPoolReqVo);
        List<String> allDeptIds;
        if (dictTypeService.selectEsEnabledDictData()) {
            allDeptIds = crmOpenFunnelEsService.listDeptIds(crmOpenPoolReqVo, false);
        } else {
            allDeptIds = crmOpenPoolService.getBaseMapper().listDeptIds(crmOpenPoolReqVo, false);
        }
        crmOpenPoolReqVo.setPageNum(1);
        crmOpenPoolReqVo.setPageSize(100000);
        Page<SysDept> pageResult = crmCommonService.getPageDeptDeptIdResult(crmOpenPoolReqVo, allDeptIds);
        List<SysDept> records = pageResult.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            SysDept nullDetpt = records.stream().filter(dept -> Objects.equals(dept.getDeptId(), NullDefaultConstants.NULL_LONG))
                    .findFirst().orElse(null);
            if (Objects.nonNull(nullDetpt)) {
                nullDetpt.setDeptName(NullDefaultConstants.NULL_STR);
            }
        }
        return BaseResult.ofSuccess(records);
    }

    /**
     * 获取公海池客户来源的查询条件
     *
     * @return 公海池客户来源的查询条件
     */
    private CrmOpenPoolBaseConditionAppReqVo getBaseOpenPoolCondition() {
        CrmOpenPoolBaseConditionAppReqVo reqVo = new CrmOpenPoolBaseConditionAppReqVo();
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        reqVo.setChargeUserIdList(customerCommonAppService.handlerSpecialOpenPoolCustomer());
        return reqVo;
    }

    /**
     * 获取字典数据
     *
     * @param dictDataValues 字典value
     * @param dictDataEnum   美剧类型
     * @return 字典数据
     */
    private List<SysDictData> getDictDatas(List<String> dictDataValues, DictDataEnum dictDataEnum) {
        if (CollUtil.isEmpty(dictDataValues)) {
            return Lists.newArrayList();
        }

        List<SysDictData> dictDatas = dictTypeService.getDictDatas(dictDataEnum.getDictType());
        return dictDatas.stream().filter(dict -> dictDataValues.contains(dict.getDictValue()))
                .map(dict -> {
                    SysDictData r = new SysDictData();
                    r.setDictValue(dict.getDictValue());
                    r.setDictLabel(dict.getDictLabel());
                    return r;
                }).toList();
    }

    /**
     * 获取基础数据
     *
     * @param sourceIds     来源id
     * @param auxiliaryType 字典类型
     * @return 基础数据
     */
    private List<SysBaseDataPageVo> getBaseDatas(List<Long> sourceIds, String auxiliaryType) {
        if (CollUtil.isEmpty(sourceIds)) {
            return Lists.newArrayList();
        }
        SysBaseDataReqVo baseDataReqVo = new SysBaseDataReqVo();
        baseDataReqVo.setBaseDataType(auxiliaryType);
        BaseResult<List<SysBaseDataPageVo>> baseData = sysBaseDataService.getBaseDataList(baseDataReqVo);
        if (!baseData.isSuccess()) {
            return Lists.newArrayList();
        }

        List<SysBaseDataPageVo> data = baseData.getData();
        return data.stream().filter(dict -> sourceIds.contains(dict.getBaseDataId()))
                .map(dict -> {
                    SysBaseDataPageVo r = new SysBaseDataPageVo();
                    r.setBaseDataId(dict.getBaseDataId());
                    r.setCnName(dict.getCnName());
                    return r;
                })
                .toList();
    }

    /**
     * 获取辅助数据
     *
     * @param sourceIds     来源id
     * @param auxiliaryType 字典类型
     * @return 辅助数据
     */
    private List<SysAuxiliaryPageVo> getAuxiliary(List<Long> sourceIds, String auxiliaryType) {
        if (CollUtil.isEmpty(sourceIds)) {
            return Lists.newArrayList();
        }

        SysAuxiliaryReqVo auxiliaryReqVo = new SysAuxiliaryReqVo();
        auxiliaryReqVo.setAuxiliaryType(auxiliaryType);
        List<SysAuxiliaryPageVo> auxiliaryList = sysAuxiliaryService.getAuxiliaryList(auxiliaryReqVo);
        return auxiliaryList.stream()
                .filter(aux -> sourceIds.contains(aux.getId()))
                .map(aux -> {
                    SysAuxiliaryPageVo r = new SysAuxiliaryPageVo();
                    r.setId(aux.getId());
                    r.setSourceName(aux.getSourceName());
                    r.setSourceWay(aux.getSourceWay());
                    return r;
                }).toList();
    }
}
