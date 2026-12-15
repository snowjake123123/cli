package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.RecycleTypeEnum;
import com.huake.erp.crm.service.es.CustomerBaseOrderEsService;
import com.huake.erp.crm.vo.req.CustomerOrderExternalReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CustomerOrderExternalRespVo;
import com.huake.erp.follower.service.FollowerPermissionService;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysDictTypeService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 订单关于客户的服务
 *
 * @author heyangyang
 * @since 2023-03-28
 */
@Service
public class CustomerBaseOrderService extends ServiceImpl<CrmCustomerBaseMapper, CrmCustomerBase> {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private CustomerBaseOrderEsService customerBaseOrderEsService;
    @Resource
    private SysDictTypeService dictTypeService;

    @Resource
    private FollowerPermissionService followerPermissionService;


    /**
     * 查询订单所需客户信息
     *
     * @param externalReqVo 查询条件
     * @return 需要订单返回的客户信息
     */
    public BaseResult<Page<CustomerOrderExternalRespVo>> externalOrderPage(
            CustomerOrderExternalReqVo externalReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        externalReqVo.setOrgId(user.getOrgId());
        externalReqVo.setTenantId(user.getTenantId());

        // 跟单员选择全部档案权限：如果开启了selectAllArchive且当前用户是跟单员，则可查看全部客户
        boolean followerSelectAll = false;
        if (externalReqVo.getType() != null) {
            // type: 0-内销，1-出口 → orderType: 1-内销，2-出口
            Integer orderType = externalReqVo.getType() == 1 ? 2 : 1;
            followerSelectAll = followerPermissionService.isFollowerWithSelectAllArchivePermission(orderType);
        }
        if (followerSelectAll) {
            // 设置跟单员选择全部档案标识，SQL中据此跳过分管人过滤
            externalReqVo.setSelectAllArchive(true);
            externalReqVo.setUserIds(null);
            externalReqVo.getParams().put("dataScope", "");
        }

        if (dictTypeService.selectEsEnabledDictData()) {
            // 查询es
            return customerBaseOrderEsService.externalOrderPage(externalReqVo);
        }
        // 设置访问权限：排除黑名单和回收站
        externalReqVo.setCustomerStatus(CustomerStatusEnum.NORMAL.getValue());
        externalReqVo.setRecycleType(RecycleTypeEnum.NORMAL.getType());

        Page<CrmCustomerListVo> page = new Page<>(externalReqVo.getPageNum(),
                externalReqVo.getPageSize());
        Page<CustomerOrderExternalRespVo> result = baseMapper.externalOrderPage(page, externalReqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            // 设置国家/城市信息
            setArea(result.getRecords());
            // 设置分管人信息
            crmCustomerBaseService.setCrmChargeUser(result.getRecords());
            // 设置成交状态
            crmCustomerBaseService.setDealStatusName(result.getRecords());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询订单所需客户信息
     *
     * @param externalReqVo 查询条件
     * @return 需要订单返回的客户信息
     */
    public BaseResult<Page<CustomerOrderExternalRespVo>> clueCustomerPage(
            CustomerOrderExternalReqVo externalReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        externalReqVo.setOrgId(user.getOrgId());
        externalReqVo.setTenantId(user.getTenantId());
        if (dictTypeService.selectEsEnabledDictData()) {
            // 查询es
            return customerBaseOrderEsService.externalOrderPage(externalReqVo);
        }
        externalReqVo.setRecycleType(RecycleTypeEnum.NORMAL.getType());
        externalReqVo.setCustomerStatusLsit(List.of(CustomerStatusEnum.NORMAL.getValue(), CustomerStatusEnum.PUBLIC.getValue()));
        Page<CrmCustomerListVo> page = new Page<>(externalReqVo.getPageNum(),
                externalReqVo.getPageSize());
        Page<CustomerOrderExternalRespVo> result = baseMapper.externalCustomerPage(page, externalReqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            // 设置国家/城市信息
            setArea(result.getRecords());
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 校验客户是否存在私海权限范围内
     *
     * @param customerId 客户id
     * @param type       订单类型 0-内销 1-出口
     * @return 是否权限
     */
    public BaseResult<IResultCode> checkCustomerCtrPermission(Long customerId, Integer type) {
        IResultCode resultCode = checkCustomerPermission(customerId, type);
        if (resultCode != null) {
            return BaseResult.ofFail(resultCode);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验客户是否存在私海权限范围内
     * <p>
     * 必须传入订单类型：与前端选客户的查询（{@link #externalOrderPage}）保持同一套数据范围口径。
     * 否则跟单员"新增订单时选择全部档案"（selectAllArchive）的豁免在校验时失效，
     * 会出现"选得到客户、发起审核却被拦"的问题。
     *
     * @param customerId 客户id
     * @param type       订单类型 0-内销 1-出口
     * @return 校验结果
     */
    public IResultCode checkCustomerPermission(Long customerId, Integer type) {
        CustomerOrderExternalReqVo externalReqVo = new CustomerOrderExternalReqVo();
        externalReqVo.setCustomerIds(Collections.singletonList(customerId));
        externalReqVo.setType(type);
        BaseResult<Page<CustomerOrderExternalRespVo>> pageBaseResult = externalOrderPage(externalReqVo);
        if (pageBaseResult.isSuccess() && Objects.nonNull(pageBaseResult.getData()) && pageBaseResult.getData().getTotal() > 0) {
            return null;
        }
        return CustomerErrorCode.E26721;
    }

    /**
     * 设置国家及城市信息
     *
     * @param records 返回的页面数据
     */
    private void setArea(List<CustomerOrderExternalRespVo> records) {
        List<Long> customerIds = records.stream()
                .map(CustomerOrderExternalRespVo::getCustomerId)
                .toList();
        List<CrmCustomerDetail> customerDetails =
                crmCustomerDetailService.getCustomerDetailByCustomerIds(customerIds);
        Map<Long, CrmCustomerDetail> cityNameMap = customerDetails.stream()
                .collect(Collectors.toMap(CrmCustomerDetail::getCustomerId, o -> o));
        String language = UserLocaleContextHolder.getLocale().getLanguage();
        for (CustomerOrderExternalRespVo externalRespVo : records) {
            CrmCustomerDetail crmCustomerDetail = cityNameMap.get(externalRespVo.getCustomerId());
            if (Objects.isNull(crmCustomerDetail)) {
                continue;
            }
            externalRespVo.setRegionName(crmCustomerDetail.getLangRegionName(language));
            externalRespVo.setRegion(crmCustomerDetail.getRegion());
            externalRespVo.setProvinceId(crmCustomerDetail.getProvinceId());
            externalRespVo.setProvinceName(crmCustomerDetail.getLangProvinceName(language));
            externalRespVo.setCityId(crmCustomerDetail.getCityId());
            externalRespVo.setCountryName(crmCustomerDetail.getLangCountryName(language));
            externalRespVo.setCountryId(crmCustomerDetail.getCountryId());
            externalRespVo.setCityName(crmCustomerDetail.getLangCityName(language));
        }
    }
}
