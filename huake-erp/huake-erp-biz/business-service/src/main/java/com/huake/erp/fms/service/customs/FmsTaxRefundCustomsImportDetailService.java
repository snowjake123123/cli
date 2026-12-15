package com.huake.erp.fms.service.customs;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsImportDetailMapper;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsImportDetail;
import com.huake.erp.fms.customs.enums.CustomsImportResultStatusEnum;
import com.huake.erp.fms.customs.vo.req.CustomsImportDetailPageReqVo;
import com.huake.erp.fms.customs.vo.resp.CustomsImportDetailRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 导入结果明细的独立事务服务，保证失败和跳过记录可追溯。
 */
@Service
public class FmsTaxRefundCustomsImportDetailService {
    @Resource
    private FmsTaxRefundCustomsImportDetailMapper detailMapper;
    @Resource
    private I18nConverter i18nConverter;

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void record(Long taskId, SysFile file, int index, String customsNo, CustomsImportResultStatusEnum status,
                       String code, String message, SecurityUserInfo user) {
        FmsTaxRefundCustomsImportDetail detail = new FmsTaxRefundCustomsImportDetail();
        detail.setId(IdWorker.getId());
        detail.setTenantId(user.getTenantId());
        detail.setOrgId(user.getOrgId());
        detail.setImportTaskId(taskId);
        detail.setSourceFileId(file.getFileId());
        detail.setSourceFileName(file.getFileRealName());
        detail.setSourceFileHash(file.getMd5Code());
        detail.setSourceIndex(index);
        detail.setCustomsNo(customsNo);
        detail.setResultStatus(status.getValue());
        detail.setResultCode(code);
        detail.setResultMessage(message);
        detail.setProcessedTime(new Date());
        detailMapper.insert(detail);
    }

    public Page<CustomsImportDetailRespVo> page(CustomsImportDetailPageReqVo req, Long orgId) {
        req.setOrgId(orgId);
        Page<FmsTaxRefundCustomsImportDetail> source = detailMapper.findPage(req,
                new Page<>(req.getPageNum(), Math.min(req.getPageSize(), 100)));
        Page<CustomsImportDetailRespVo> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(source.getRecords().stream().map(this::toResp).toList());
        return result;
    }

    private CustomsImportDetailRespVo toResp(FmsTaxRefundCustomsImportDetail source) {
        CustomsImportDetailRespVo result = new CustomsImportDetailRespVo();
        result.setId(source.getId());
        result.setImportTaskId(source.getImportTaskId());
        result.setSourceFileId(source.getSourceFileId());
        result.setSourceFileName(source.getSourceFileName());
        result.setSourceFileHash(source.getSourceFileHash());
        result.setSourceIndex(source.getSourceIndex());
        result.setCustomsNo(source.getCustomsNo());
        result.setResultStatus(source.getResultStatus());
        result.setResultCode(source.getResultCode());
        result.setResultMessage(source.getResultMessage());
        // 异步任务仅保存错误码，查询时按当前请求语言翻译，避免固化执行线程的语言。
        if ("IMPORT_DEC_BUSY".equals(source.getResultCode())) {
            result.setResultMessage(i18nConverter.convertConstant(FmsErrorCode.E70836.getCode(), UserLocaleContextHolder.getLocale()));
        } else if ("IMPORT_DEC_LOCK_WAIT_TIMEOUT".equals(source.getResultCode())) {
            result.setResultMessage(i18nConverter.convertConstant(FmsErrorCode.E70837.getCode(), UserLocaleContextHolder.getLocale()));
        }
        result.setProcessedTime(source.getProcessedTime());
        return result;
    }
}
