package com.huake.erp.flashnote.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * AI 云记纪要 Mapper
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Mapper
public interface FlashNoteSummaryMapper extends BaseMapper<FlashNoteSummary> {

    /**
     * 物理删除一条云记的纪要（删除云记时用）。
     *
     * @param noteId 云记
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Delete("DELETE FROM fn_note_summary WHERE note_id = #{noteId}")
    int deleteByNoteId(@Param("noteId") Long noteId);
}
