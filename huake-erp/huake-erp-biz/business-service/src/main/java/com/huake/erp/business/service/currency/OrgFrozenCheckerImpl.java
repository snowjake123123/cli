package com.huake.erp.business.service.currency;

import com.huake.erp.security.service.OrgFrozenChecker;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 组织本位币切换冻结检查实现（GGXM-2285）：委托冻结服务双源判定
 * （Redis 标记或存在 status∈{2,4} 批次），供 security-service 登录链路经接口回调。
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Service
public class OrgFrozenCheckerImpl implements OrgFrozenChecker {

    @Resource
    private BaseCurrencyFreezeService freezeService;

    @Override
    public boolean isFrozen(Long orgId) {
        return freezeService.isFrozen(orgId);
    }
}
