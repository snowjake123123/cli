package com.huake.erp.flashnote.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.flashnote.entity.FlashNoteAuditLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * AI 云记审计日志 Mapper
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Mapper
public interface FlashNoteAuditLogMapper extends BaseMapper<FlashNoteAuditLog> {

    /**
     * 在建单短事务中串行检查同一操作人的上传回执。
     *
     * @param userId   操作人
     * @param tenantId 租户
     * @return 用户 id，不存在为 null
     */
    @Select("SELECT user_id FROM sys_user WHERE user_id = #{userId} AND tenant_id = #{tenantId} AND delete_flag = 0 FOR UPDATE")
    Long lockUploader(@Param("userId") Long userId, @Param("tenantId") Long tenantId);

    /**
     * 定时任务留痕（无用户上下文，手动带租户）
     *
     * @param id       日志 id
     * @param noteId   云记
     * @param action   动作
     * @param detail   详情
     * @param tenantId 租户
     * @return 写入行数
     */
    @Insert("INSERT INTO fn_note_audit_log (id, note_id, action, operator_id, operator_name, detail, "
            + "tenant_id, delete_flag, create_time) "
            + "VALUES (#{id}, #{noteId}, #{action}, 0, '系统定时任务', #{detail}, #{tenantId}, 0, NOW())")
    int insertSystemAudit(@Param("id") Long id, @Param("noteId") Long noteId, @Param("action") String action,
                          @Param("detail") String detail, @Param("tenantId") Long tenantId);
}
