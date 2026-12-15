package com.huake.erp.common.util;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.entity.ArchiveChatRelation;
import org.apache.commons.compress.utils.Lists;

import java.util.Comparator;
import java.util.List;

/**
 * chat工具类
 *
 * @author heyangyang
 * @since 2025-12-02
 */

public class ChatArchiveUtil {

    /**
     * 根据primaryWhatsapp字段对ArchiveChatRelation列表进行排序
     * true值排在前面，null值排在最后面，false值排在中间
     *
     * @param archiveChatRelationList 需要排序的ArchiveChatRelation列表
     * @return 排序后的ArchiveChatRelation列表
     */
    public static List<Long> sortByPrimaryWhatsapp(List<ArchiveChatRelation> archiveChatRelationList) {
        if (CollUtil.isNotEmpty(archiveChatRelationList)) {
            sortArchiveByPrimaryWhatsapp(archiveChatRelationList);
            return archiveChatRelationList.stream().map(ArchiveChatRelation::getBillId).toList();
        }
        return Lists.newArrayList();
    }

    /**
     * 根据primaryWhatsapp字段对ArchiveChatRelation列表进行排序
     * true值排在前面，null值排在最后面，false值排在中间
     *
     * @param archiveChatRelationList 需要排序的ArchiveChatRelation列表
     */
    public static void sortArchiveByPrimaryWhatsapp(List<ArchiveChatRelation> archiveChatRelationList) {
        if (CollUtil.isEmpty(archiveChatRelationList)) {
            return;
        }
        archiveChatRelationList.sort(Comparator.comparing(
                ArchiveChatRelation::getPrimaryWhatsapp,
                Comparator.nullsLast(Boolean::compareTo)
        ).reversed());
    }

}
