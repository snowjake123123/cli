package com.huake.erp.flashnote.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.flashnote.entity.FlashNoteAdvisor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * AI 云记智能顾问结果 Mapper
 *
 * @author 苗朝府
 * @since 2026-11-17
 */
@Mapper
public interface FlashNoteAdvisorMapper extends BaseMapper<FlashNoteAdvisor> {
    /**
     * 锁定父记录，使首次生成和并发重新生成共用同一写入顺序。
     *
     * @param id 云记
     * @return 云记 id，不存在为 null
     */
    @Select("SELECT note_id FROM fn_note WHERE note_id = #{id} AND delete_flag = 0 FOR UPDATE")
    Long lockNote(@Param("id") Long id);
}
