package com.huake.erp.user.util;

import com.huake.erp.common.tools.util.IpAddressUtils;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * IP 归属地兜底定位配置。
 *
 * <p>默认 provider=free，使用免费、免注册的 ipwho.is（中文输出、允许商用、1000 次/天），
 * 结果带本地缓存；provider=baidu 时改用百度地图「普通IP定位」（需配置 AK）；provider=off 则不查外部。
 * 外部兜底结果一律标记为不可信，只记录日志、不参与常用登录地风控判定。</p>
 *
 * @since 2026-11-13
 */
@Component
public class IpGeoConfig implements InitializingBean {

    @Value("${ip.geo.provider:free}")
    private String provider;

    @Value("${ip.geo.baidu.ak:}")
    private String baiduAk;

    @Override
    public void afterPropertiesSet() {
        IpAddressUtils.configure(provider, baiduAk);
    }
}
