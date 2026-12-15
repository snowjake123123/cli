package com.huake.erp.common.tools.contants;

import com.huake.erp.model.base.enums.RedisCachePreFixEnum;

/**
 * 修改记录相关redis key
 *
 * @author kimi
 * @since 2023-02-22
 */
public final class EditDataCachePrefix {


    /**
     * 说明：产品修改需要记录的数据缓存key
     * 示例：{tenantId}:edit:pd:{orgId}
     * 存储结构：string
     * 内容：{bpEditDataVo}
     */
    public static final String PRODUCT_EDIT_DATA = "%s:edit:pd:%s";
    /**
     * 说明：客户修改需要记录的数据缓存key
     * 示例：{tenantId}:edit:pd:{orgId}
     * 存储结构：string
     * 内容：{bpEditDataVo}
     */
    public static final String CUSTOMER_EDIT_DATA = "%s:edit:crm:%s";
    /**
     * 说明：业务伙伴修改需要记录的数据缓存key
     * 示例：{tenantId}:edit:bp:{orgId}
     * 存储结构：string
     * 内容：{bpEditDataVo}
     */
    public static final String BP_EDIT_DATA = "%s:edit:bp:%s";
    /**
     * 说明：联系人修改需要记录的数据缓存key
     * 示例：{tenantId}:edit:contact:{orgId}
     * 存储结构：string
     * 内容：{ContactEditDataVo}
     */
    public static final String CONTACT_EDIT_DATA = "%s:edit:contact:%s";
    /**
     * 说明：系统修改需要记录的数据缓存key
     * 示例：{tenantId}:edit:bp:{orgId}
     * 存储结构：string
     * 内容：{SysEditDataVo}
     */
    public static final String SYSTEM_EDIT_DATA = "%s:edit:sys:%s";
    /**
     * 说明：组织修改需要记录的数据缓存key
     * 示例：{tenantId}:edit:org:{orgId}
     * 存储结构：string
     * 内容：{SysEditDataVo}
     */
    public static final String ORG_EDIT_DATA = "%s:edit:org:%s";
    /**
     * 说明：收件信息修改需要记录的数据缓存key
     * 示例：{tenantId}:edit:addressee:{orgId}
     * 存储结构：string
     * 内容：{SysEditDataVo}
     */
    public static final String ADDRESSEE_EDIT_DATA = "%s:edit:addressee:%s";

    private EditDataCachePrefix() {
    }

    /**
     * 产品修改需要记录的数据缓存key
     *
     * @param redisCachePreFixEnum 缓存前缀
     * @param tenantId             租户id
     * @param orgId                组织id
     * @param mId                  需要修改的记录的ID
     * @return EditDataKey
     */
    public static String getKey(RedisCachePreFixEnum redisCachePreFixEnum, Long tenantId, Long orgId, Long mId) {
        return String.format((getKey(redisCachePreFixEnum, tenantId, orgId) + ":%s"), mId);
    }


    /**
     * 修改需要记录的数据缓存key
     *
     * @param redisCachePreFixEnum 缓存前缀
     * @param tenantId             租户id
     * @param orgId                组织id
     * @return EditDataKey
     */
    public static String getKey(RedisCachePreFixEnum redisCachePreFixEnum, Long tenantId, Long orgId) {
        return switch (redisCachePreFixEnum) {
            case ORG -> String.format(ORG_EDIT_DATA, tenantId, orgId);
            case ADDRESSEE -> String.format(ADDRESSEE_EDIT_DATA, tenantId, orgId);
            case PRODUCT -> String.format(PRODUCT_EDIT_DATA, tenantId, orgId);
            case CRM -> String.format(CUSTOMER_EDIT_DATA, tenantId, orgId);
            case BP -> String.format(BP_EDIT_DATA, tenantId, orgId);
            case CONTACT -> String.format(CONTACT_EDIT_DATA, tenantId, orgId);
            default -> String.format(SYSTEM_EDIT_DATA, tenantId, orgId);
        };
    }

}
