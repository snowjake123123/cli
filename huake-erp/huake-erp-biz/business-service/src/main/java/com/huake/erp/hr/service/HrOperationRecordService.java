package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.hr.dao.HrOperationRecordMapper;
import com.huake.erp.hr.entity.HrOperationRecord;
import com.huake.erp.hr.vo.req.HrLevelRecordReqVo;
import com.huake.erp.hr.vo.req.HrOperationRecordReqVo;
import com.huake.erp.hr.vo.req.HrPostRecordReqVo;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;

/**
 * HR通用操作记录服务
 *
 * @author lwk
 * @since 2026-05-29
 */
@Service
public class HrOperationRecordService extends ServiceImpl<HrOperationRecordMapper, HrOperationRecord> {
    @Resource
    private MessageSource messageSource;

    /**
     * 批量插入操作记录
     *
     * @param records 操作记录列表
     */
    public void insertBatch(List<HrOperationRecord> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        baseMapper.insertBatch(records);
    }


    public BaseResult<Page<HrOperationRecord>> getPage(HrOperationRecordReqVo reqVo) {
        Page<HrOperationRecord> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrOperationRecord> resultPage = baseMapper.getPage(page, reqVo);
        translateI18n(resultPage.getRecords());
        return BaseResult.ofSuccess(resultPage);
    }

    /**
     * 岗位操作记录分页查询
     */
    public BaseResult<Page<HrOperationRecord>> getPostPage(HrPostRecordReqVo reqVo) {
        Page<HrOperationRecord> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrOperationRecord> resultPage = baseMapper.getPostPage(page, reqVo);
        translateI18n(resultPage.getRecords());
        return BaseResult.ofSuccess(resultPage);
    }

    /**
     * 职级操作记录分页查询
     */
    public BaseResult<Page<HrOperationRecord>> getLevelPage(HrLevelRecordReqVo reqVo) {
        Page<HrOperationRecord> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrOperationRecord> resultPage = baseMapper.getLevelPage(page, reqVo);
        translateI18n(resultPage.getRecords());
        return BaseResult.ofSuccess(resultPage);
    }

    private void translateI18n(List<HrOperationRecord> records) {
        if (CollUtil.isNotEmpty(records)) {
            Locale locale = UserLocaleContextHolder.getLocale();
            for (HrOperationRecord record : records) {
                if (record.getTypeValue() != null) {
                    String i18nKey = OperateTypeEnum.getI18nKeyByValue(record.getTypeValue());
                    if (i18nKey != null) {
                        String translated = messageSource.getMessage(i18nKey, null, locale);
                        record.setType(translated);
                    }
                }
            }
        }
    }
}
