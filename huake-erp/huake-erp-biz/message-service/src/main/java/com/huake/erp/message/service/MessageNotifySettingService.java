package com.huake.erp.message.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.message.dao.MessageUserNotifySettingMapper;
import com.huake.erp.message.dao.MessageUserPreferenceMapper;
import com.huake.erp.message.entity.MessageNotifyItem;
import com.huake.erp.message.entity.MessageUserNotifySetting;
import com.huake.erp.message.entity.MessageUserPreference;
import com.huake.erp.message.enums.MessagePreferenceEnum;
import com.huake.erp.message.enums.NotifyChannelEnum;
import com.huake.erp.message.enums.NotifyVisibleRuleEnum;
import com.huake.erp.message.vo.NotifyGroupVo;
import com.huake.erp.message.vo.NotifyItemVo;
import com.huake.erp.message.vo.NotifySettingVo;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 消息通知配置（“通知配置”页签）读写。
 * <p>设置按组织身份（userId）保存；默认全部接收提醒，只存关闭的行，推送时直接查表判定，修改即时生效。
 * 配置项须同时满足：用户拥有其一级模块（module_menu_ids）、菜单权限（menu_perms）、角色或租户版本附加条件（visible_rule）；
 * 用户菜单已按租户版本与角色计算，一级模块下无可见项时不返回该模块。</p>
 *
 * @author kian
 * @since 2026-10-27
 */
@Service
public class MessageNotifySettingService {

    private static final String LANG_EN = "en";

    private static final String ALL_PERMISSION = "*:*:*";

    @Resource
    private NotifyItemCache notifyItemCache;
    @Resource
    private MessageUserNotifySettingMapper messageUserNotifySettingMapper;
    @Resource
    private MessageUserPreferenceMapper messageUserPreferenceMapper;

    /**
     * 当前用户的通知配置
     *
     * @param user 当前用户
     * @return 分组配置与显示未读数字
     */
    public NotifySettingVo getSetting(SecurityUserInfo user) {
        boolean en = isEnglish();
        Set<String> disabledCodes = messageUserNotifySettingMapper.selectList(
                        new LambdaQueryWrapper<MessageUserNotifySetting>()
                                .eq(MessageUserNotifySetting::getUserId, user.getUserId())
                                .eq(MessageUserNotifySetting::getChannel, NotifyChannelEnum.POPUP.name())
                                .eq(MessageUserNotifySetting::getEnabled, false))
                .stream().map(MessageUserNotifySetting::getItemCode).collect(Collectors.toSet());

        Grant grant = grantOf(user);
        Map<String, NotifyGroupVo> groups = new LinkedHashMap<>();
        for (MessageNotifyItem item : notifyItemCache.listItems()) {
            if (!isVisible(item, user, grant)) {
                continue;
            }
            NotifyGroupVo group = groups.computeIfAbsent(item.getGroupCode(), code -> {
                NotifyGroupVo vo = new NotifyGroupVo();
                vo.setGroupCode(code);
                vo.setGroupName(en ? item.getGroupNameEn() : item.getGroupName());
                return vo;
            });
            boolean required = Boolean.TRUE.equals(item.getIsRequired());
            NotifyItemVo itemVo = new NotifyItemVo();
            itemVo.setItemCode(item.getItemCode());
            itemVo.setItemName(en ? item.getItemNameEn() : item.getItemName());
            itemVo.setItemDesc(en ? item.getItemDescEn() : item.getItemDesc());
            itemVo.setSectionName(en ? item.getSectionNameEn() : item.getSectionName());
            itemVo.setRequired(required);
            itemVo.setEnabled(required || !disabledCodes.contains(item.getItemCode()));
            group.getItems().add(itemVo);
        }

        NotifySettingVo vo = new NotifySettingVo();
        vo.setShowUnreadBadge(getShowUnreadBadge(user));
        vo.setGroups(List.copyOf(groups.values()));
        return vo;
    }

    /**
     * 修改单个配置项的接收提醒开关（一期同时作用于系统弹窗与手机推送）
     *
     * @param user     当前用户
     * @param itemCode 配置项编码
     * @param enabled  是否接收提醒
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateItem(SecurityUserInfo user, String itemCode, boolean enabled) {
        MessageNotifyItem item = notifyItemCache.getByCode(itemCode);
        if (item == null || !isVisible(item, user, grantOf(user))) {
            throw new ServiceException(AdminErrorCode.MESSAGE_NOTIFY_ITEM_NOT_EXIST);
        }
        if (Boolean.TRUE.equals(item.getIsRequired()) && !enabled) {
            throw new ServiceException(AdminErrorCode.MESSAGE_NOTIFY_ITEM_REQUIRED);
        }
        saveItems(user, List.of(itemCode), enabled);
    }

    /**
     * 整组（一级模块）开启或关闭接收提醒，只作用于用户可见的非必选项
     *
     * @param user      当前用户
     * @param groupCode 一级模块编码
     * @param enabled   是否接收提醒
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateGroup(SecurityUserInfo user, String groupCode, boolean enabled) {
        Grant grant = grantOf(user);
        List<String> itemCodes = notifyItemCache.listByGroup(groupCode).stream()
                .filter(item -> !Boolean.TRUE.equals(item.getIsRequired()) && isVisible(item, user, grant))
                .map(MessageNotifyItem::getItemCode)
                .toList();
        if (itemCodes.isEmpty()) {
            throw new ServiceException(AdminErrorCode.MESSAGE_NOTIFY_ITEM_NOT_EXIST);
        }
        saveItems(user, itemCodes, enabled);
    }

    /**
     * 默认开启：开启即删除关闭行，关闭即写入关闭行（一期同时写系统弹窗与手机推送）
     */
    private void saveItems(SecurityUserInfo user, List<String> itemCodes, boolean enabled) {
        messageUserNotifySettingMapper.delete(new LambdaQueryWrapper<MessageUserNotifySetting>()
                .eq(MessageUserNotifySetting::getUserId, user.getUserId())
                .in(MessageUserNotifySetting::getItemCode, itemCodes));
        if (!enabled) {
            Date now = new Date();
            for (String itemCode : itemCodes) {
                for (NotifyChannelEnum channel : NotifyChannelEnum.REMIND_CHANNELS) {
                    MessageUserNotifySetting setting = new MessageUserNotifySetting();
                    setting.setTenantId(user.getTenantId());
                    setting.setOrgId(user.getOrgId());
                    setting.setUserId(user.getUserId());
                    setting.setItemCode(itemCode);
                    setting.setChannel(channel.name());
                    setting.setEnabled(false);
                    setting.setCreateTime(now);
                    setting.setUpdateTime(now);
                    messageUserNotifySettingMapper.insert(setting);
                }
            }
        }
    }

    /**
     * 修改“显示未读数字”
     *
     * @param user 当前用户
     * @param show 是否显示
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateBadge(SecurityUserInfo user, boolean show) {
        String key = MessagePreferenceEnum.SHOW_UNREAD_BADGE.name();
        messageUserPreferenceMapper.delete(new LambdaQueryWrapper<MessageUserPreference>()
                .eq(MessageUserPreference::getUserId, user.getUserId())
                .eq(MessageUserPreference::getPrefKey, key));
        String value = String.valueOf(show);
        if (!value.equals(MessagePreferenceEnum.SHOW_UNREAD_BADGE.getDefaultValue())) {
            Date now = new Date();
            MessageUserPreference preference = new MessageUserPreference();
            preference.setTenantId(user.getTenantId());
            preference.setOrgId(user.getOrgId());
            preference.setUserId(user.getUserId());
            preference.setPrefKey(key);
            preference.setPrefValue(value);
            preference.setCreateTime(now);
            preference.setUpdateTime(now);
            messageUserPreferenceMapper.insert(preference);
        }
    }

    /**
     * 恢复默认：当前组织身份下的全部提醒开关与显示未读数字
     *
     * @param user 当前用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void reset(SecurityUserInfo user) {
        messageUserNotifySettingMapper.delete(new LambdaQueryWrapper<MessageUserNotifySetting>()
                .eq(MessageUserNotifySetting::getUserId, user.getUserId()));
        messageUserPreferenceMapper.delete(new LambdaQueryWrapper<MessageUserPreference>()
                .eq(MessageUserPreference::getUserId, user.getUserId()));
    }

    /**
     * 页眉是否显示未读数字
     *
     * @param user 当前用户
     * @return 是否显示
     */
    public boolean getShowUnreadBadge(SecurityUserInfo user) {
        MessageUserPreference preference = messageUserPreferenceMapper.selectOne(new LambdaQueryWrapper<MessageUserPreference>()
                .eq(MessageUserPreference::getUserId, user.getUserId())
                .eq(MessageUserPreference::getPrefKey, MessagePreferenceEnum.SHOW_UNREAD_BADGE.name())
                .last("limit 1"));
        String value = preference == null ? MessagePreferenceEnum.SHOW_UNREAD_BADGE.getDefaultValue() : preference.getPrefValue();
        return Boolean.parseBoolean(value);
    }

    /**
     * 当前用户拥有的菜单与按钮权限，以及这些菜单所属的一级模块（用户有某模块下任一菜单即视为拥有该模块，
     * 与前端按页面权限显示模块一致；角色授权里不一定存有顶级目录本身）
     */
    private Grant grantOf(SecurityUserInfo user) {
        Set<String> permissions = new HashSet<>();
        Set<Long> modules = new HashSet<>();
        List<CurrUserMenuRespVo> menus = user.getMenuList();
        if (menus != null) {
            for (CurrUserMenuRespVo menu : menus) {
                if (menu == null) {
                    continue;
                }
                if (menu.getPermission() != null && !menu.getPermission().isBlank()) {
                    permissions.add(menu.getPermission());
                }
                Long module = notifyItemCache.moduleOf(menu.getMenuId());
                if (module != null) {
                    modules.add(module);
                }
            }
        }
        return new Grant(permissions, modules);
    }

    /**
     * 配置项是否对用户可见：显示附加条件（角色、租户版本）、一级模块、菜单权限须同时满足；
     * 模块与菜单权限未配置时不限，配置了则拥有其中任一即可，`*:*:*` 视为全部拥有（附加条件不豁免）
     */
    static boolean isVisible(MessageNotifyItem item, SecurityUserInfo user, Grant grant) {
        if (!NotifyVisibleRuleEnum.matches(item.getVisibleRule(), user)) {
            return false;
        }
        if (grant.permissions().contains(ALL_PERMISSION)) {
            return true;
        }
        return matchesAny(item.getModuleMenuIds(), id -> grant.modules().contains(parseLong(id)))
                && matchesAny(item.getMenuPerms(), grant.permissions()::contains);
    }

    /**
     * 逗号分隔的取值：空表示不限，否则满足其一即可
     */
    private static boolean matchesAny(String values, Predicate<String> granted) {
        if (values == null || values.isBlank()) {
            return true;
        }
        return Arrays.stream(values.split(",")).map(String::trim).filter(v -> !v.isEmpty()).anyMatch(granted);
    }

    private static Long parseLong(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 用户拥有的菜单与按钮权限、一级模块
     *
     * @param permissions 菜单与按钮权限
     * @param modules     一级模块（顶级菜单 ID）
     */
    record Grant(Set<String> permissions, Set<Long> modules) {
    }

    private static boolean isEnglish() {
        Locale locale = UserLocaleContextHolder.getLocale();
        return locale != null && LANG_EN.equalsIgnoreCase(locale.getLanguage());
    }
}
