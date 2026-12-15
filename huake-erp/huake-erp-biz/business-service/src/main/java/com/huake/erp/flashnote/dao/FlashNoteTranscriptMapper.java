package com.huake.erp.flashnote.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.flashnote.entity.FlashNoteTranscript;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * AI 云记转写段落 Mapper
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Mapper
public interface FlashNoteTranscriptMapper extends BaseMapper<FlashNoteTranscript> {

    /**
     * 物理删除一条云记的转写段落（到期清理、重新转写前清旧结果、删除云记时用）。
     *
     * @param noteId 云记
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Delete("DELETE FROM fn_note_transcript WHERE note_id = #{noteId}")
    int deleteByNoteId(@Param("noteId") Long noteId);
}
