package com.huake.erp.mail.service;

import com.huake.erp.mail.constants.MassSingleShowConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.system.api.feign.RemoteSysParamSettingService;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Slf4j
@Service
public class MailSingleShowIntervalService {
    @Resource
    @Lazy
    private RemoteSysParamSettingService remoteSysParamSettingService;

    public IntervalSnapshot load(Long tenantId, Long orgId) {
        int min = loadValue(MassSingleShowConstants.PARAM_MIN_INTERVAL, tenantId, orgId,
                MassSingleShowConstants.DEFAULT_MIN_INTERVAL_SECONDS);
        int max = loadValue(MassSingleShowConstants.PARAM_MAX_INTERVAL, tenantId, orgId,
                MassSingleShowConstants.DEFAULT_MAX_INTERVAL_SECONDS);
        if (min < MassSingleShowConstants.MIN_INTERVAL_LOWER_BOUND
                || min > MassSingleShowConstants.MIN_INTERVAL_UPPER_BOUND
                || max < MassSingleShowConstants.MAX_INTERVAL_LOWER_BOUND
                || max > MassSingleShowConstants.MAX_INTERVAL_UPPER_BOUND) {
            log.error("invalid mass single show interval tenantId={} orgId={} min={} max={}, fallback",
                    tenantId, orgId, min, max);
            return defaults();
        }
        return new IntervalSnapshot(min, max);
    }

    private int loadValue(String key, Long tenantId, Long orgId, int defaultValue) {
        try {
            BaseResult<SysParamSetting> result = remoteSysParamSettingService
                    .getParamValueByKeyAndOrg(key, orgId, tenantId);
            if (result == null || result.getData() == null || result.getData().getParamValue() == null) {
                return defaultValue;
            }
            return Integer.parseInt(result.getData().getParamValue());
        } catch (Exception e) {
            log.warn("load mass single show interval failed key={} tenantId={} orgId={}, fallback: {}",
                    key, tenantId, orgId, e.getMessage());
            return defaultValue;
        }
    }

    private IntervalSnapshot defaults() {
        return new IntervalSnapshot(MassSingleShowConstants.DEFAULT_MIN_INTERVAL_SECONDS,
                MassSingleShowConstants.DEFAULT_MAX_INTERVAL_SECONDS);
    }

    @Getter
    @AllArgsConstructor
    public static class IntervalSnapshot {
        private final int minSeconds;
        private final int maxSeconds;
    }
}
