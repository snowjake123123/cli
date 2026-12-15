package com.huake.erp.follower.service;

import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.vo.resp.BizSaleFollowerRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.huake.erp.follower.service.FollowerConfigService.DOMESTIC_FOLLOWER_TYPE;
import static com.huake.erp.follower.service.FollowerConfigService.EXPORT_FOLLOWER_TYPE;

/**
 * 跟单员单据应用服务
 *
 * @author kimi
 * @since 2026-04-13
 **/
@Service
@Slf4j
public class FollowerOrderService {
    @Resource
    private SysUserService sysUserService;
    @Resource
    private BizDomesticOrderBaseService bizDomesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private FollowerConfigService followerConfigService;
    @Resource
    private FollowerFillingService followerFillingService;

    public Map<Long, BizSaleFollowerRespVo> getSaleFollower(Map<Integer, List<Long>> saleMap, Integer billType) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Map<Long, BizSaleFollowerRespVo> result = new HashMap<>();
        if (saleMap.containsKey(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            List<Long> saleIds = saleMap.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            if (followerConfigService.isConfigEnabledAndBillTypeInScope(simpleUser.getOrgId(), simpleUser.getTenantId(), DOMESTIC_FOLLOWER_TYPE, billType)) {
                List<BizSaleFollowerRespVo> saleFollowers = bizDomesticOrderBaseService.querySaleFollower(saleIds);
                result.putAll(saleFollowers.stream().collect(Collectors.toMap(BizSaleFollowerRespVo::getSaleId, vo -> vo)));
            }
        }
        if (saleMap.containsKey(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            List<Long> saleIds = saleMap.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            if (followerConfigService.isConfigEnabledAndBillTypeInScope(simpleUser.getOrgId(), simpleUser.getTenantId(), EXPORT_FOLLOWER_TYPE, billType)) {
                List<BizSaleFollowerRespVo> saleFollowers = bizExportOrderBaseService.querySaleFollower(saleIds);
                result.putAll(saleFollowers.stream().collect(Collectors.toMap(BizSaleFollowerRespVo::getSaleId, vo -> vo)));
            }
        }
        return result;
    }


    public Long getSaleFollowerId(Long saleId, Integer saleOrderType, Integer billType) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 销售类型：1-内销，2-出口
        // 判断销售跟单配置是否启用
        boolean isDom = Objects.equals(saleOrderType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        if (!followerConfigService.isConfigEnabledAndBillTypeInScope(simpleUser.getOrgId(), simpleUser.getTenantId(),
                isDom ? DOMESTIC_FOLLOWER_TYPE : EXPORT_FOLLOWER_TYPE, billType)) {
            return null;
        }
        Long followerId;
        if (isDom) {
            BizDomesticOrderBase byId = bizDomesticOrderBaseService.getById(saleId);
            followerId = Objects.isNull(byId) ? null : byId.getFollowerId();
        } else {
            BizExportOrderBase byId = bizExportOrderBaseService.getById(saleId);
            followerId = Objects.isNull(byId) ? null : byId.getFollowerId();
        }
        SysUser byId = sysUserService.getById(followerId);
        if (Objects.isNull(byId) || Objects.equals(byId.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
            return null;
        }
        return followerId;
    }
}
