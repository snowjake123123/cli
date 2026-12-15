package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationWhiteDomain;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 线索聚合官网白名单校验服务
 *
 * @author 杨海生
 * @since 2026-06-16
 */
@Slf4j
@Service
public class MarketingLeadAggregationWebsiteWhiteDomainValidateService {

    private static final String REFRESH_LOCK_KEY_PREFIX = "marketing:lead:aggregation:white-domain:refresh:";
    private static final long LOCK_TIMEOUT_SECONDS = 30L;

    @Resource
    private MarketingLeadAggregationWhiteDomainService whiteDomainService;

    public boolean validate(MarketingLeadAggregationSource source, String origin, String referer, String requestIp) {
        if (Objects.isNull(source) || source.getSourceId() == null || source.getTenantId() == null) {
            return false;
        }
        List<MarketingLeadAggregationWhiteDomain> whiteDomains = listWhiteDomains(source);
        if (CollUtil.isEmpty(whiteDomains)) {
            // 未配置白名单时不限制官网来源。
            return true;
        }
        String requestHost = resolveRequestHost(origin, referer);
        if (matchDomain(requestHost, whiteDomains) || matchIp(requestIp, whiteDomains)) {
            return true;
        }
        return refreshAndMatchIp(source, requestIp);
    }

    private List<MarketingLeadAggregationWhiteDomain> listWhiteDomains(MarketingLeadAggregationSource source) {
        return whiteDomainService.list(new LambdaQueryWrapper<MarketingLeadAggregationWhiteDomain>()
                .eq(MarketingLeadAggregationWhiteDomain::getSourceId, source.getSourceId())
                .eq(MarketingLeadAggregationWhiteDomain::getTenantId, source.getTenantId())
                .orderByAsc(MarketingLeadAggregationWhiteDomain::getId));
    }

    private String resolveRequestHost(String origin, String referer) {
        String originHost = resolveHost(origin);
        if (StrUtil.isNotBlank(originHost)) {
            return originHost;
        }
        return resolveHost(referer);
    }

    private String resolveHost(String url) {
        String trimUrl = StrUtil.trim(url);
        if (StrUtil.isBlank(trimUrl)) {
            return null;
        }
        try {
            URI uri = trimUrl.contains("://") ? new URI(trimUrl) : new URI("https://" + trimUrl);
            String host = uri.getHost();
            return StrUtil.isBlank(host) ? null : host.toLowerCase(Locale.ROOT);
        } catch (URISyntaxException ex) {
            return null;
        }
    }

    private boolean matchDomain(String requestHost, List<MarketingLeadAggregationWhiteDomain> whiteDomains) {
        if (StrUtil.isBlank(requestHost)) {
            return false;
        }
        return whiteDomains.stream()
                .map(MarketingLeadAggregationWhiteDomain::getDomain)
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .map(domain -> domain.toLowerCase(Locale.ROOT))
                .anyMatch(domain -> domain.equals(requestHost));
    }

    private boolean matchIp(String requestIp, List<MarketingLeadAggregationWhiteDomain> whiteDomains) {
        String normalizedIp = normalizeIp(requestIp);
        if (StrUtil.isBlank(normalizedIp)) {
            return false;
        }
        Set<String> whiteIps = whiteDomains.stream()
                .map(MarketingLeadAggregationWhiteDomain::getIps)
                .filter(StrUtil::isNotBlank)
                .flatMap(ips -> Arrays.stream(ips.split(",")))
                .map(this::normalizeIp)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
        return whiteIps.contains(normalizedIp);
    }

    private boolean refreshAndMatchIp(MarketingLeadAggregationSource source, String requestIp) {
        String lockKey = REFRESH_LOCK_KEY_PREFIX + source.getSourceId();
        String lockValue = String.valueOf(System.currentTimeMillis());
        Boolean locked = RedisUtil.tryLock(lockKey, lockValue, LOCK_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            return false;
        }
        try {
            List<MarketingLeadAggregationWhiteDomain> latestWhiteDomains = listWhiteDomains(source);
            for (MarketingLeadAggregationWhiteDomain whiteDomain : latestWhiteDomains) {
                String latestIps = resolveDomainIps(whiteDomain.getDomain());
                if (!Objects.equals(StrUtil.trim(whiteDomain.getIps()), StrUtil.trim(latestIps))) {
                    whiteDomainService.update(new LambdaUpdateWrapper<MarketingLeadAggregationWhiteDomain>()
                            .set(MarketingLeadAggregationWhiteDomain::getIps, latestIps)
                            .eq(MarketingLeadAggregationWhiteDomain::getId, whiteDomain.getId())
                            .eq(MarketingLeadAggregationWhiteDomain::getSourceId, source.getSourceId())
                            .eq(MarketingLeadAggregationWhiteDomain::getTenantId, source.getTenantId()));
                    whiteDomain.setIps(latestIps);
                }
            }
            return matchIp(requestIp, latestWhiteDomains);
        } catch (Exception ex) {
            log.warn("线索聚合官网白名单刷新解析失败, sourceId={}", source.getSourceId(), ex);
            return false;
        } finally {
            RedisUtil.unlock(lockKey, lockValue);
        }
    }

    private String resolveDomainIps(String domain) {
        String trimDomain = StrUtil.trim(domain);
        if (StrUtil.isBlank(trimDomain)) {
            return null;
        }
        String ipAddress = resolveIpAddress(trimDomain);
        if (StrUtil.isNotBlank(ipAddress)) {
            return ipAddress;
        }
        try {
            return Arrays.stream(InetAddress.getAllByName(trimDomain))
                    .map(InetAddress::getHostAddress)
                    .distinct()
                    .collect(Collectors.joining(","));
        } catch (Exception ex) {
            return null;
        }
    }

    private String resolveIpAddress(String domain) {
        if (StrUtil.isBlank(domain)) {
            return null;
        }
        if (isIpv4Address(domain)) {
            return domain;
        }
        String ipv6Domain = unwrapIpv6Brackets(domain);
        if (!ipv6Domain.contains(":")) {
            return null;
        }
        try {
            InetAddress inetAddress = InetAddress.getByName(ipv6Domain);
            return inetAddress instanceof Inet6Address ? inetAddress.getHostAddress() : null;
        } catch (Exception ex) {
            return null;
        }
    }

    private String normalizeIp(String ip) {
        String trimIp = StrUtil.trim(ip);
        if (StrUtil.isBlank(trimIp)) {
            return null;
        }
        String firstIp = CharSequenceUtil.subBefore(trimIp, ",", false);
        return unwrapIpv6Brackets(StrUtil.trim(firstIp));
    }

    private String unwrapIpv6Brackets(String domain) {
        if (domain.startsWith("[") && domain.endsWith("]")) {
            return domain.substring(1, domain.length() - 1);
        }
        return domain;
    }

    private boolean isIpv4Address(String domain) {
        String[] items = domain.split("\\.", -1);
        if (items.length != 4) {
            return false;
        }
        for (String item : items) {
            if (StrUtil.isBlank(item) || item.length() > 3) {
                return false;
            }
            for (int index = 0; index < item.length(); index++) {
                char currentChar = item.charAt(index);
                if (currentChar < '0' || currentChar > '9') {
                    return false;
                }
            }
            int value = Integer.parseInt(item);
            if (value > 255) {
                return false;
            }
        }
        return true;
    }
}
