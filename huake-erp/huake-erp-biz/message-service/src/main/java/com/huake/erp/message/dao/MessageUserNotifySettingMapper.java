package com.huake.erp.message.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.message.entity.MessageUserNotifySetting;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

/**
 * 用户消息提醒设置数据库访问层
 *
 * @author kian
 * @since 2026-10-27
 */
@Mapper
public interface MessageUserNotifySettingMapper extends BaseMapper<MessageUserNotifySetting> {

    /**
     * 查询接收人中对配置项在指定渠道关闭了提醒的用户。
     * <p>推送可能发生在定时任务等没有登录上下文的线程，故忽略租户插件并显式带租户条件。</p>
     *
     * @param tenantId 租户ID
     * @param itemCode 配置项编码
     * @param channel  渠道
     * @param userIds  接收人，不能为空
     * @return 用户ID
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("<script>select user_id from message_user_notify_setting "
            + "where tenant_id = #{tenantId} and item_code = #{itemCode} and channel = #{channel} and enabled = 0 "
            + "and user_id in <foreach collection='userIds' item='userId' open='(' separator=',' close=')'>#{userId}</foreach>"
            + "</script>")
    List<Long> selectMutedUserIds(@Param("tenantId") Long tenantId,
                                  @Param("itemCode") String itemCode,
                                  @Param("channel") String channel,
                                  @Param("userIds") Collection<Long> userIds);
}
