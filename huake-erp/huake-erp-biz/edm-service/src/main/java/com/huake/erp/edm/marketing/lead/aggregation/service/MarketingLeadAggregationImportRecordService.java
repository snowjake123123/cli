package com.huake.erp.edm.marketing.lead.aggregation.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationImportRecordMapper;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationImportRecord;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationImportResultStatusEnum;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationImportRecordPageReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationImportRecordStatReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationImportRecordPageRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationImportRecordStatRespVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 线索聚合导入记录服务
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Service
public class MarketingLeadAggregationImportRecordService extends ServiceImpl<MarketingLeadAggregationImportRecordMapper, MarketingLeadAggregationImportRecord> {

    @Resource
    private MarketingLeadAggregationFailReasonService failReasonService;

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void saveParsedFields(MarketingLeadAggregationImportRecord importRecord) {
        if (Objects.isNull(importRecord) || !JHLongUtil.isNotNullOrZero(importRecord.getRecordId())) {
            return;
        }
        baseMapper.update(null, new LambdaUpdateWrapper<MarketingLeadAggregationImportRecord>()
                // 解析字段先独立提交，避免后续业务写入异常回滚后失败记录缺少名称和联系方式。
                .set(MarketingLeadAggregationImportRecord::getLeadName, importRecord.getLeadName())
                .set(MarketingLeadAggregationImportRecord::getContactName, importRecord.getContactName())
                .set(MarketingLeadAggregationImportRecord::getContactPhone, importRecord.getContactPhone())
                .set(MarketingLeadAggregationImportRecord::getContactEmail, importRecord.getContactEmail())
                .eq(MarketingLeadAggregationImportRecord::getRecordId, importRecord.getRecordId()));
    }

    public BaseResult<Page<MarketingLeadAggregationImportRecordPageRespVo>> page(MarketingLeadAggregationImportRecordPageReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            reqVo = new MarketingLeadAggregationImportRecordPageReqVo();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());

        Long sourceId = reqVo.getSourceId();
        if (!JHLongUtil.isNotNullOrZero(sourceId)) {
            sourceId = null;
            reqVo.setSourceId(null);
        }

        Page<MarketingLeadAggregationImportRecordPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<MarketingLeadAggregationImportRecordPageRespVo> result = baseMapper.selectImportRecordPage(page, reqVo);
        fillPageRecords(result);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<MarketingLeadAggregationImportRecordStatRespVo> stat(MarketingLeadAggregationImportRecordStatReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long sourceId = Objects.isNull(reqVo) ? null : reqVo.getSourceId();
        // 统计接口中 sourceId 为空或 0 表示统计当前组织全部来源。
        if (!JHLongUtil.isNotNullOrZero(sourceId)) {
            sourceId = null;
        }
        return BaseResult.ofSuccess(baseMapper.selectStat(simpleUser.getOrgId(), sourceId));
    }

    private void fillPageRecords(Page<MarketingLeadAggregationImportRecordPageRespVo> page) {
        if (Objects.isNull(page) || Objects.isNull(page.getRecords())) {
            return;
        }
        page.getRecords().forEach(record -> {
            record.setContactPhone(maskPhone(record.getContactPhone()));
            if (!MarketingLeadAggregationImportResultStatusEnum.FAILED.getCode().equals(record.getResultStatus())) {
                record.setFailReason(null);
            } else {
                record.setFailReason(failReasonService.resolveDisplayFailReason(record.getFailReason()));
            }
        });
    }

    private String maskPhone(String phone) {
        if (Objects.isNull(phone) || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
