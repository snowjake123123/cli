package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationReceiveLeadMapper;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationSourceMapper;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationReceiveLead;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationReceiveLeadRawPayloadReqVo;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 线索聚合接收原始数据服务
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Service
public class MarketingLeadAggregationReceiveLeadService extends ServiceImpl<MarketingLeadAggregationReceiveLeadMapper, MarketingLeadAggregationReceiveLead> {

    @Resource
    private MarketingLeadAggregationSourceMapper sourceMapper;

    public BaseResult<Object> rawPayload(MarketingLeadAggregationReceiveLeadRawPayloadReqVo reqVo) {
        if (Objects.isNull(reqVo) || StrUtil.isBlank(reqVo.getPlatformLeadId())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_PLATFORM_LEAD_ID_REQUIRED);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MarketingLeadAggregationReceiveLead receiveLead = getOne(new LambdaQueryWrapper<MarketingLeadAggregationReceiveLead>()
                .eq(MarketingLeadAggregationReceiveLead::getOrgId, simpleUser.getOrgId())
                .eq(MarketingLeadAggregationReceiveLead::getPlatformLeadId, StrUtil.trim(reqVo.getPlatformLeadId()))
                .isNotNull(MarketingLeadAggregationReceiveLead::getRawPayload)
                .orderByDesc(MarketingLeadAggregationReceiveLead::getReceiveTime)
                .orderByDesc(MarketingLeadAggregationReceiveLead::getReceiveId)
                .last("LIMIT 1"));
        if (Objects.isNull(receiveLead) || StrUtil.isBlank(receiveLead.getRawPayload())) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_RECEIVE_LEAD_NOT_EXIST);
        }
        try {
            Object parsed = JSONUtil.parse(receiveLead.getRawPayload());
            return BaseResult.ofSuccess(resolveDisplayPayload(parsed, receiveLead.getSourceId()));
        } catch (Exception e) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_RAW_PAYLOAD_PARSE_FAIL);
        }
    }

    /**
     * 解析展示用的原始数据：抖音来客只返回 original，没有则回退到原始数据
     */
    private Object resolveDisplayPayload(Object parsed, Long sourceId) {
        if (!(parsed instanceof JSONObject payload)) {
            return parsed;
        }
        if (!isDouyinLaikeSource(sourceId)) {
            return payload;
        }
        JSONObject original = payload.getJSONObject("original");
        return original != null ? original : payload;
    }

    private boolean isDouyinLaikeSource(Long sourceId) {
        if (!JHLongUtil.isNotNullOrZero(sourceId)) {
            return false;
        }
        MarketingLeadAggregationSource source = sourceMapper.selectById(sourceId);
        return Objects.nonNull(source)
                && MarketingLeadAggregationSourcePlatformEnum.DOUYIN_LAIKE.getCode().equals(source.getSourcePlatform());
    }
}
