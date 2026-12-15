package com.huake.erp.flashnote.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.flashnote.entity.FlashNoteVoiceprint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * AI 云记声纹库 Mapper
 *
 * @author 苗朝府
 * @since 2026-11-13
 */
@Mapper
public interface FlashNoteVoiceprintMapper extends BaseMapper<FlashNoteVoiceprint> {
    /**
     * 声纹所属组织是稳定的锁行，首次登记也不会创建重复声纹。
     *
     * @param orgId  组织
     * @param tenant 租户
     * @return 组织 id，不存在为 null
     */
    @Select("SELECT org_id FROM sys_organization WHERE org_id = #{orgId} AND tenant_id = #{tenant} FOR UPDATE")
    Long lockLibrary(@Param("orgId") Long orgId, @Param("tenant") Long tenant);

    /**
     * 删除本人登记时同步擦除旧版逻辑删除记录中的残余特征。
     *
     * @param tenant 租户
     * @param orgId  组织
     * @param userId 声纹所属用户
     * @return 擦除行数
     */
    @Update("UPDATE fn_note_voiceprint SET feature = '[]' WHERE tenant_id = #{tenant} AND org_id = #{orgId} "
            + "AND user_id = #{userId} AND delete_flag = 1")
    int clearDeletedFeatures(@Param("tenant") Long tenant, @Param("orgId") Long orgId, @Param("userId") Long userId);

}
