package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerFavouriteMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerFavourite;
import com.huake.erp.crm.vo.req.CrmCancelFavouriteReqVo;
import com.huake.erp.crm.vo.req.CrmCustomerFavouriteSearchVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-04
 */
@Slf4j
@Service
public class CrmCustomerFavouriteService extends ServiceImpl<CrmCustomerFavouriteMapper, CrmCustomerFavourite> {

    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;

    /**
     * 收藏操作
     *
     * @param crmId 客户id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> favorite(Long crmId) {
        CrmCustomerBase customerBase = customerBaseService.getById(crmId);
        if (Objects.isNull(customerBase)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验是否已被收藏
        CrmCustomerFavourite hasFavourite = getOne(new LambdaQueryWrapper<CrmCustomerFavourite>()
                .eq(CrmCustomerFavourite::getCustomerId, crmId)
                .eq(CrmCustomerFavourite::getUserId, user.getUserId()));
        if (Objects.nonNull(hasFavourite)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_HAS_BEEN_FAVOURITE);
        }
        CrmCustomerFavourite favourite = new CrmCustomerFavourite();
        favourite.setUserId(user.getUserId());
        favourite.setCustomerId(crmId);
        favourite.setCreateTime(new Date());
        favourite.setOrgId(user.getOrgId());
        favourite.setTenantId(user.getTenantId());
        save(favourite);
        return BaseResult.ofSuccess();
    }

    /**
     * 取消收藏
     *
     * @param crmId 客户id
     * @return 是都成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long crmId) {
        SecurityUserInfo user = SecurityUtil.getUser();

        boolean remove = remove(new LambdaQueryWrapper<CrmCustomerFavourite>()
                .eq(CrmCustomerFavourite::getCustomerId, crmId)
                .eq(CrmCustomerFavourite::getUserId, user.getUserId())
                .eq(CrmCustomerFavourite::getOrgId, user.getOrgId()));
        if (!remove) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_FAVOURITE_DELETE_FAULT);
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Page<CrmCustomerListVo>> listCrmFavourite(CrmCustomerFavouriteSearchVo searchVo) {
        crmCustomerBaseTwoService.setPageParam(searchVo);
        // 如果有部门漏斗则转换成分管人，查询部门下所有人员id
        if (CollUtil.isNotEmpty(searchVo.getDeptIds())) {
            List<Long> deptIds = searchVo.getDeptIds();
            List<Long> userIds = sysDeptService.getUserIdsByDeptIds(deptIds);
            // 取交集
            if (CollUtil.isNotEmpty(searchVo.getChargeUserIds())) {
                Collection<Long> disjunction = CollUtil.intersectionDistinct(userIds, searchVo.getChargeUserIds());
                if (CollUtil.isEmpty(disjunction)) {
                    return BaseResult.ofSuccess(new Page<>());
                }
            } else {
                searchVo.getChargeUserIds().addAll(userIds);
            }
            if (searchVo.getDeptIds().contains(NullDefaultConstants.NULL_LONG)) {
                searchVo.getChargeUserIds().add(NullDefaultConstants.NULL_LONG);
            }
        }
        Page<CrmCustomerListVo> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        Page<CrmCustomerListVo> crmCustomerListVoPage = baseMapper.listCrmFavourite(page, searchVo);
        List<CrmCustomerListVo> records = crmCustomerListVoPage.getRecords();
        customerBaseService.handlerPageResult(records);
        customerBaseService.setDeptNam(searchVo, Boolean.FALSE, crmCustomerListVoPage.getRecords());
        CrmCommonParamService.handlerReleaseData(searchVo.getReleaseHighSea(), crmCustomerListVoPage.getRecords());
        // 获取收藏数量
        List<Long> customerIds = records.stream().map(CrmCustomerListVo::getCustomerId).toList();
        if (CollUtil.isNotEmpty(customerIds)) {
            SecurityUserInfo user = SecurityUtil.getUser();
            List<CrmCustomerFavourite> favourites = list(new LambdaQueryWrapper<CrmCustomerFavourite>()
                    .in(CrmCustomerFavourite::getCustomerId, customerIds)
                    .eq(CrmCustomerFavourite::getOrgId, user.getOrgId()));
            records.forEach(i -> {
                long count = favourites.stream().filter(item -> Objects.equals(item.getCustomerId(), i.getCustomerId())).count();
                i.setFavouriteCount(count);
                i.setHasFavourite(true);
            });
            List<CrmCustomerFavourite> customerFavourites = baseMapper.listFavouriteByCrmIds(customerIds, new PermissionParamVo(), user.getOrgId());
            Map<Long, List<CrmCustomerFavourite>> collect =
                    customerFavourites.stream().collect(Collectors.groupingBy(CrmCustomerFavourite::getCustomerId));
            if (NumberConstants.INTEGER_TWO.equals(searchVo.getType())) {
                records.forEach(o -> {
                    if (collect.containsKey(o.getCustomerId())) {
                        List<CrmCustomerFavourite> crmCustomerFavourites = collect.get(o.getCustomerId());
                        List<String> chargeUserNames = crmCustomerFavourites.stream()
                                .map(CrmCustomerFavourite::getUserName).filter(CharSequenceUtil::isNotBlank).toList();
                        o.setFavouriteUserName(String.join(",", chargeUserNames));
                        boolean currentFavourite = crmCustomerFavourites.stream().anyMatch(i -> Objects.equals(i.getUserId(), user.getUserId()));
                        o.setHasFavourite(currentFavourite);
                    }
                });
            }
        }
        return BaseResult.ofSuccess(crmCustomerListVoPage);
    }

    public BaseResult<Object> batchCancel(List<CrmCancelFavouriteReqVo> reqVo) {
        if (CollUtil.isEmpty(reqVo)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_FAVOURITE_DELETE_FAULT);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> favouriteUserIds = reqVo.stream()
                .map(CrmCancelFavouriteReqVo::getFavouriteUserId).collect(Collectors.toSet());
        // 查询我的下级
        Set<Long> userAsLeader = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        userAsLeader.add(user.getUserId());
        if (!userAsLeader.containsAll(favouriteUserIds)) {
            return BaseResult.ofFail(CustomerErrorCode.CUSTOMER_CANCEL_FAVOURITE_FAULT);
        }

        Map<Long, List<CrmCancelFavouriteReqVo>> collect =
                reqVo.stream().collect(Collectors.groupingBy(CrmCancelFavouriteReqVo::getFavouriteUserId));
        collect.forEach((k, v) -> {
            List<Long> crmIds = v.stream().map(CrmCancelFavouriteReqVo::getCrmId).toList();
            remove(new LambdaQueryWrapper<CrmCustomerFavourite>()
                    .in(CrmCustomerFavourite::getCustomerId, crmIds)
                    .eq(CrmCustomerFavourite::getUserId, k)
                    .eq(CrmCustomerFavourite::getOrgId, user.getOrgId()));
        });
        return BaseResult.ofSuccess();
    }

    public Boolean hasFavourite(Long customerId, Long userId) {
        try {
            CrmCustomerFavourite favourite = getOne(new LambdaQueryWrapper<CrmCustomerFavourite>()
                    .eq(CrmCustomerFavourite::getCustomerId, customerId)
                    .eq(CrmCustomerFavourite::getUserId, userId));
            return Objects.nonNull(favourite);
        } catch (Exception e) {
            log.error(">>> 获取用户收藏信息异常，同一个用户出现多个收藏信息，请检查 crm_customer_favorites 表中数据，crmId：{}，userId：{}", customerId, userId);
            return true;
        }
    }

    public List<Long> listCrmIdsByPageCrm(List<Long> crmIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return baseMapper.listCrmIdsByPageCrm(crmIds, user.getUserId(), user.getOrgId());
    }
}
