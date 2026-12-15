package com.huake.erp.message.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.message.entity.MessageNotifyItem;
import com.huake.erp.message.vo.NotifyMenuNodeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 消息通知配置项数据库访问层（平台表，忽略租户插件）
 *
 * @author kian
 * @since 2026-10-27
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MessageNotifyItemMapper extends BaseMapper<MessageNotifyItem> {

    /**
     * 全部有效平台菜单的 ID 与上级 ID，用于按上级链路算出每个菜单所属的一级模块
     * （sys_menu.parent_ids 有历史脏数据，不能直接用）
     *
     * @return 菜单节点
     */
    @Select("SELECT menu_id AS menuId, parent_id AS parentId FROM sys_menu WHERE delete_flag = 0")
    List<NotifyMenuNodeVo> selectMenuNodes();
}
