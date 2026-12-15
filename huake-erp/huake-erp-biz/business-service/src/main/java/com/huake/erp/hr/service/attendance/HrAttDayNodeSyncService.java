package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttDayNodeMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.HrErrorCode;
import java.util.HashSet;
import java.util.Set;
import com.huake.erp.hr.service.attendance.internal.result.HrAttDayNodeSyncDiff;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 员工业务日打卡节点差量同步服务。
 *
 * <p>重算此前走「整日 delete + insert」，每次重算所有 {@code hr_att_day_node.id}
 * 全部变化，导致补卡占位、作弊记录、管理员调整等已保存的 nodeId 悬空。</p>
 *
 * <p>本服务按 {@code node_key} 差量同步：结构未变化的节点复用原 id，
 * 不再需要的节点失效留存，恢复时复用原 id，从而稳定前端 nodeId 契约。</p>
 *
 * <p>同步范围仅限 {@code source = NATIVE} 的原生节点，钉钉/模板/管理员节点不参与。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Slf4j
@Service
public class HrAttDayNodeSyncService extends ServiceImpl<HrAttDayNodeMapper, HrAttDayNode> {

    @Resource
    private HrAttDayNodeMapper hrAttDayNodeMapper;

    /**
     * 按稳定业务键差量同步某员工业务日的原生节点。
     *
     * <p>流程：</p>
     * <ol>
     *     <li>一次查询该员工业务日的现有原生节点；</li>
     *     <li>发现任一旧节点 node_key 为空 → 删除旧行、批量插入全部新节点（兼容重建，
     *         每个员工业务日仅发生一次）；</li>
     *     <li>按 node_key 建立 existingMap 与 desiredMap；</li>
     *     <li>existing 有、desired 无 → 失效并清空结果；desired 有、existing 无 → 插入；</li>
     *     <li>两边都有 → 复用 existing.id，仅当持久字段变化时才更新；</li>
     *     <li>名称与本次列表序号仅在内存派生，不执行腾位写入。</li>
     * </ol>
     *
     * @param orgId          组织 ID
     * @param userId         员工 ID
     * @param attendanceDate 业务日
     * @param desiredNodes   本次重算产出的节点，必须已由
     *                       {@link HrAttDayNodeComposer#assignNodeKeys} 赋键；可为空
     * @return 已带最终数据库 ID 的节点列表，供日结果汇总与接口继续使用
     */
    public List<HrAttDayNode> sync(Long orgId, Long userId, Date attendanceDate,
                                   List<HrAttDayNode> desiredNodes) {
        List<HrAttDayNode> desired = desiredNodes == null ? new ArrayList<>() : desiredNodes;
        List<HrAttDayNode> existing = listExistingNativeNodes(orgId, userId, attendanceDate);
        HrAttDayNodeSyncDiff diff = diff(existing, desired);
        persist(diff);
        return desired;
    }

    /**
     * 计算差量写入计划，纯内存，不访问数据库。
     *
     * <p>批量重算可把多名员工的计划合并后统一落库，避免逐员工查询与逐节点写入。</p>
     *
     * @param existing 数据库中该员工业务日的原生节点
     * @param desired  本次重算产出的目标节点，必须已赋 node_key
     * @return 差量写入计划
     */
    public static HrAttDayNodeSyncDiff diff(List<HrAttDayNode> existing, List<HrAttDayNode> desired) {
        HrAttDayNodeSyncDiff diff = new HrAttDayNodeSyncDiff();
        List<HrAttDayNode> target = desired == null ? new ArrayList<>() : new ArrayList<>(desired);
        List<HrAttDayNode> stored = existing == null ? List.of() : existing;
        Set<String> keys = new HashSet<>();
        for (HrAttDayNode node : target) {
            if (node.getNodeKey() == null || !keys.add(node.getNodeKey())) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
            }
        }

        // 存量数据 node_key 为空：无法可靠推断历史键，走一次兼容重建。
        // 重建后该员工业务日不再进入该分支。
        if (stored.stream().anyMatch(node -> node.getNodeKey() == null || node.getNodeKey().isEmpty())) {
            diff.setRebuild(true);
            diff.setRebuildDeleteIds(collectIds(stored));
            diff.getInserts().addAll(target);
            return diff;
        }

        // 1. 留存当前计划之外的旧节点，基础节点与已撤回的派生节点均可按键复用。
        retainMissingNodes(stored, target, keys);
        Map<String, HrAttDayNode> existingMap = new HashMap<>();
        for (HrAttDayNode node : stored) {
            existingMap.put(node.getNodeKey(), node);
        }
        // 2. 保留节点复用旧 id 与 create_time，全部留存节点共用唯一序号。
        List<HrAttDayNode> retained = new ArrayList<>();
        for (HrAttDayNode node : target) {
            HrAttDayNode old = existingMap.get(node.getNodeKey());
            if (old == null) {
                diff.getInserts().add(node);
                continue;
            }
            node.setId(old.getId());
            node.setCreateTime(old.getCreateTime());
            retained.add(node);
        }

        Map<Long, HrAttDayNode> oldById = new HashMap<>();
        for (HrAttDayNode old : stored) {
            oldById.put(old.getId(), old);
        }
        for (HrAttDayNode node : retained) {
            HrAttDayNode old = oldById.get(node.getId());
            if (old != null && persistedChanged(old, node)) {
                diff.getUpdates().add(node);
            }
        }
        return diff;
    }

    /**
     * 合并不再需要的旧节点并重排全量留存序号，不改变目标计划的有效性。
     *
     * @param stored 当前库中全部节点
     * @param target 本次待同步节点
     * @param keys 本次计划已有的业务键
     */
    private static void retainMissingNodes(List<HrAttDayNode> stored, List<HrAttDayNode> target, Set<String> keys) {
        for (HrAttDayNode old : stored) {
            if (!keys.contains(old.getNodeKey())) {
                HrAttDayNode inactive = BeanUtil.copyProperties(old, HrAttDayNode.class);
                HrAttDayNodeComposer.invalidate(inactive);
                target.add(inactive);
            }
        }
        target.sort(HrAttDayNodeComposer.order());
        for (int i = 0; i < target.size(); i++) {
            target.get(i).setSeqNo(i + 1);
        }
    }

    /**
     * 按计划落库。普通差量只插入、更新；仅旧空键数据执行一次兼容重建。
     *
     * @param diff 差量写入计划
     */
    public void persist(HrAttDayNodeSyncDiff diff) {
        if (diff == null || diff.isEmpty()) {
            return;
        }
        // 同片可同时包含兼容重建员工与普通差量员工，不能用整片 rebuild 短路。
        deleteByIds(diff.getRebuildDeleteIds());
        deleteByIds(diff.getDeletes());
        insertAll(diff.getInserts());
        updateNodes(diff.getUpdates());
    }

    /**
     * 批量回写节点全部结果字段，包括需要清空的字段。
     *
     * @param nodes 发生变化的节点
     */
    public void updateNodes(List<HrAttDayNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        Date now = new Date();
        for (HrAttDayNode node : nodes) {
            node.setUpdateTime(now);
        }
        hrAttDayNodeMapper.updateNodes(nodes);
    }

    /**
     * 批量插入节点。
     *
     * @param nodes 待插入节点，可为空
     */
    private void insertAll(List<HrAttDayNode> nodes) {
        if (nodes != null && !nodes.isEmpty()) {
            hrAttDayNodeMapper.insert(nodes);
        }
    }
    /**
     * 判断节点的持久字段是否发生变化。
     *
     * <p>不比较 id、create_time、update_time、node_key —— 前两者对同一次重算是恒定项，
     * node_key 是节点身份的判据本身。seqNo/nodeName及workPairNo仅在内存派生，
     * segmentNo、原端点和实际生成修订属于持久字段，必须比较。</p>
     *
     * @param old 数据库中的旧节点
     * @param now 本次重算出的新节点
     * @return 是否有字段需要写回
     */
    private static boolean persistedChanged(HrAttDayNode old, HrAttDayNode now) {
        return !Objects.equals(old.getValidFlag(), now.getValidFlag())
                || !Objects.equals(old.getSegmentNo(), now.getSegmentNo())
                || !Objects.equals(old.getShiftScheduledTime(), now.getShiftScheduledTime())
                || !Objects.equals(old.getGroupVersionId(), now.getGroupVersionId())
                || !Objects.equals(old.getNodeDirection(), now.getNodeDirection())
                || !Objects.equals(old.getNodeScene(), now.getNodeScene())
                || !Objects.equals(old.getNodeSource(), now.getNodeSource())
                || !Objects.equals(old.getScheduledTime(), now.getScheduledTime())
                || !Objects.equals(old.getActualTime(), now.getActualTime())
                || !Objects.equals(old.getNodeResult(), now.getNodeResult())
                || !Objects.equals(old.getEvidenceType(), now.getEvidenceType())
                || !Objects.equals(old.getEvidenceId(), now.getEvidenceId())
                || !Objects.equals(old.getWindowStart(), now.getWindowStart())
                || !Objects.equals(old.getWindowEnd(), now.getWindowEnd())
                || !Objects.equals(old.getExemptFlag(), now.getExemptFlag())
                || !Objects.equals(old.getExemptType(), now.getExemptType())
                || !Objects.equals(old.getLateMinutes(), now.getLateMinutes())
                || !Objects.equals(old.getEarlyMinutes(), now.getEarlyMinutes())
                || !Objects.equals(old.getSource(), now.getSource());
    }

    /**
     * 查询某员工业务日的原生节点。
     *
     * @param orgId          组织 ID
     * @param userId         员工 ID
     * @param attendanceDate 业务日
     * @return 原生节点列表，无数据返回空列表
     */
    public List<HrAttDayNode> listExistingNativeNodes(Long orgId, Long userId, Date attendanceDate) {
        return HrAttDayNodeComposer.describe(hrAttDayNodeMapper.selectList(new LambdaQueryWrapper<HrAttDayNode>()
                .eq(HrAttDayNode::getOrgId, orgId)
                .eq(HrAttDayNode::getUserId, userId)
                .eq(HrAttDayNode::getAttendanceDate, HrAttBusinessDate.of(attendanceDate))
                .eq(HrAttDayNode::getSource, HrAttSourceEnum.NATIVE.getCode())));
    }

    /**
     * 收集实体 ID 列表。
     *
     * @param nodes 实体集合
     * @return 非空 ID 列表
     */
    private static List<Long> collectIds(Collection<HrAttDayNode> nodes) {
        List<Long> ids = new ArrayList<>();
        for (HrAttDayNode node : nodes) {
            if (node.getId() != null) {
                ids.add(node.getId());
            }
        }
        return ids;
    }

    /**
     * 按 ID 批量删除原生节点。
     *
     * @param ids 待删除 ID
     */
    private void deleteByIds(List<Long> ids) {
        if (ids.isEmpty()) {
            return;
        }
        hrAttDayNodeMapper.deleteBatchIds(ids);
    }
}
