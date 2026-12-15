package com.huake.erp.flashnote.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.dao.FlashNoteRelationMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteRelation;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationService;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationType;
import com.huake.erp.flashnote.vo.req.FlashNoteRelateReq;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.annotation.Resource;

/**
 * 云记和业务对象的关联。「是否已关联」只看这张关联表。
 *
 * <p>关联前一律用 {@link FlashNoteRelationService#resolveForLink} 核对：对象要在当前用户对该业务的数据权限范围内，
 * 名称取库里的，不信前端传的。录音时带来的业务对象（从业务详情发起）走同一个入口。</p>
 *
 * @author kian
 * @since 2026-11-20
 */
@Service
public class FlashNoteLinkService {
    /**
     * 列表筛选「未关联 / 已关联」用的条件
     */
    public static final String EXISTS_SQL = "EXISTS (SELECT 1 FROM fn_note_relation r WHERE r.note_id = fn_note.note_id AND r.delete_flag = 0)";

    @Resource
    private FlashNoteRelationMapper relationMapper;
    @Resource
    private FlashNoteRelationService relationService;
    @Resource
    private FlashNoteRelationWriter writer;
    @Resource
    private FlashNotePermissionService permissionService;
    @Resource
    private FlashNoteAuditService auditService;

    /**
     * 手动关联（可一次关联多个对象），每个对象各自一个事务。
     * 关联不再生成客户跟进记录：云记只在业务档案的「关联 AI云记」里展示，不混进跟进记录。
     *
     * @param req 参数
     */
    public void relate(FlashNoteRelateReq req) {
        FlashNote note = permissionService.loadEditable(req.getNoteId());
        List<FlashNoteRelateReq.Item> items = CollUtil.emptyIfNull(req.getRelations()).stream()
                .filter(i -> StrUtil.isNotBlank(i.getObjectType())).toList();
        if (items.isEmpty()) {
            throw new ServiceException(FlashNoteErrorCode.RELATION_TARGET_REQUIRED);
        }
        for (FlashNoteRelateReq.Item item : items) {
            writer.link(note.getNoteId(), item.getObjectType(), item.getObjectId(), false);
        }
        auditService.record(note.getNoteId(), "RELATE", "关联 " + items.size() + " 个业务对象");
    }

    /** 取消关联，并将主对象切换到剩余首项。 */
    public void unrelate(Long noteId, Long relationId) {
        writer.unrelate(noteId, relationId);
    }

    /**
     * 批量加载实际关联和历史主对象，共用一次按业务分组的可见性校验。
     *
     * @param notes 待展示的云记
     * @return 每条云记的关联明细和卡片展示值
     */
    Map<Long, FlashNoteLinks> byNotes(List<FlashNote> notes) {
        if (notes.isEmpty()) {
            return Map.of();
        }
        List<Long> noteIds = notes.stream().map(FlashNote::getNoteId).toList();
        List<FlashNoteRelation> rows = relationMapper.selectList(FlashNotePermissionService.<FlashNoteRelation>scopedChildren()
                .in(FlashNoteRelation::getNoteId, noteIds).orderByAsc(FlashNoteRelation::getCreateTime, FlashNoteRelation::getId));
        // 脱敏仅作用于响应副本，避免修改 MyBatis 会话缓存里的实体。
        Map<Long, List<FlashNoteRelation>> grouped = rows.stream().map(row -> BeanUtil.copyProperties(row, FlashNoteRelation.class))
                .collect(Collectors.groupingBy(FlashNoteRelation::getNoteId));
        Map<String, Collection<Long>> ids = MapUtil.newHashMap(FlashNoteRelationType.values().length);
        for (FlashNoteRelation row : rows) {
            ids.computeIfAbsent(row.getObjectType(), key -> new HashSet<>()).add(row.getObjectId());
        }
        for (FlashNote note : notes) {
            if (!grouped.containsKey(note.getNoteId()) && note.getContextId() != null && StrUtil.isNotBlank(note.getContextType())) {
                ids.computeIfAbsent(note.getContextType(), key -> new HashSet<>()).add(note.getContextId());
            }
        }
        Map<String, Set<Long>> visible = ids.isEmpty() ? Map.of() : relationService.accessibleIds(ids);
        Map<Long, FlashNoteLinks> result = MapUtil.newHashMap(notes.size());
        for (FlashNote note : notes) {
            List<FlashNoteRelation> links = grouped.getOrDefault(note.getNoteId(), List.of());
            for (FlashNoteRelation row : links) {
                row.setObjectTypeName(FlashNoteRelationType.labelOf(row.getObjectType()));
                row.setAccessible(isVisible(visible, row.getObjectType(), row.getObjectId()));
                if (!row.getAccessible()) {
                    row.setObjectName(maskObjectName(row.getObjectName()));
                    row.setObjectId(null);
                }
            }
            if (links.isEmpty()) {
                String name = note.getContextName();
                if (name != null && !isVisible(visible, note.getContextType(), note.getContextId())) {
                    name = maskObjectName(name);
                }
                result.put(note.getNoteId(), new FlashNoteLinks(links, note.getContextType(), name));
            } else {
                FlashNoteRelation first = links.get(0);
                result.put(note.getNoteId(), new FlashNoteLinks(links, first.getObjectType(), first.getObjectName()));
            }
        }
        return result;
    }

    /**
     * 按本批已授权 ID 判断可见性，未知类型或缺失 ID 均不展示原名。
     *
     * @param visible 按业务类型分组的可见 ID
     * @param type 业务类型
     * @param id 对象 ID
     * @return 当前账号能否查看对象
     */
    private static boolean isVisible(Map<String, Set<Long>> visible, String type, Long id) {
        return id != null && type != null && visible.getOrDefault(type, Set.of()).contains(id);
    }

    /**
     * 以 Unicode 码点为单位隐藏名称，仅长度大于二时保留末两个码点。
     *
     * @param name 原始名称
     * @return 脱敏名称
     */
    static String maskObjectName(String name) {
        if (StrUtil.isBlank(name)) {
            return "";
        }
        int length = name.codePointCount(0, name.length());
        return length <= 2 ? "**" : "*".repeat(length - 2) + name.substring(name.offsetByCodePoints(0, length - 2));
    }
}
