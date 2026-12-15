package com.huake.erp.flashnote.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.dao.FlashNoteAdvisorMapper;
import com.huake.erp.flashnote.entity.FlashNoteAdvisor;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 云记顾问结果的写入：每条云记一行，记生成中的任务号，任务完成后写结果、失败后记原因。
 * 完成和失败都带着「还是这个任务号」的条件，多个请求同时查到结果时只写一次。
 *
 * @author kian
 * @since 2026-11-23
 */
@Service
public class FlashNoteAdvisorWriter {
    @Resource
    private FlashNoteAdvisorMapper advisorMapper;

    /**
     * 记下刚提交的生成任务（锁定父记录，首次生成和并发重新生成共用同一写入顺序）；原来的建议保留到新结果出来。
     *
     * @param noteId 云记
     * @param taskId jh-ai 任务号
     * @param refs   这次引用的历史云记（JSON）
     */
    @Transactional(rollbackFor = Exception.class)
    public void start(Long noteId, String taskId, String refs) {
        if (advisorMapper.lockNote(noteId) == null) {
            throw new ServiceException(FlashNoteErrorCode.NOTE_NOT_VIEWABLE);
        }
        FlashNoteAdvisor current = advisorMapper.selectOne(new LambdaQueryWrapper<FlashNoteAdvisor>()
                .select(FlashNoteAdvisor::getId).eq(FlashNoteAdvisor::getNoteId, noteId)
                .orderByDesc(FlashNoteAdvisor::getGeneratedAt, FlashNoteAdvisor::getId).last("limit 1"));
        if (current == null) {
            FlashNoteAdvisor row = new FlashNoteAdvisor();
            row.setNoteId(noteId);
            row.setEngine(JhAiFlashNoteEngine.ENGINE);
            row.setTaskId(taskId);
            row.setTaskRefs(refs);
            row.setTaskTime(new Date());
            advisorMapper.insert(row);
            return;
        }
        advisorMapper.update(null, new LambdaUpdateWrapper<FlashNoteAdvisor>().eq(FlashNoteAdvisor::getId, current.getId())
                .set(FlashNoteAdvisor::getTaskId, taskId).set(FlashNoteAdvisor::getTaskRefs, refs)
                .set(FlashNoteAdvisor::getTaskTime, new Date()).set(FlashNoteAdvisor::getTaskError, null));
    }

    /**
     * 任务完成：写入新建议，清掉任务。
     *
     * @param row        生成中的建议行
     * @param resultJson 新建议
     */
    public void finish(FlashNoteAdvisor row, String resultJson) {
        advisorMapper.update(null, ofTask(row).set(FlashNoteAdvisor::getResultJson, resultJson)
                .set(FlashNoteAdvisor::getEngine, JhAiFlashNoteEngine.ENGINE).set(FlashNoteAdvisor::getGeneratedAt, new Date())
                .set(FlashNoteAdvisor::getTaskError, null));
    }

    /**
     * 任务失败或超时：记下原因，清掉任务，原来的建议不动。
     *
     * @param row    生成中的建议行
     * @param reason 原因（可直接展示）
     */
    public void fail(FlashNoteAdvisor row, String reason) {
        advisorMapper.update(null, ofTask(row).set(FlashNoteAdvisor::getTaskError, reason));
    }

    private static LambdaUpdateWrapper<FlashNoteAdvisor> ofTask(FlashNoteAdvisor row) {
        return new LambdaUpdateWrapper<FlashNoteAdvisor>().eq(FlashNoteAdvisor::getId, row.getId())
                .eq(FlashNoteAdvisor::getTaskId, row.getTaskId())
                .set(FlashNoteAdvisor::getTaskId, null).set(FlashNoteAdvisor::getTaskRefs, null);
    }
}
