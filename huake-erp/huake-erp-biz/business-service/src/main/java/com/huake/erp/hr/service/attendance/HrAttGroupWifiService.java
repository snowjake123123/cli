package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttGroupVersionMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupWifiMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupWifi;
import com.huake.erp.hr.entity.attendance.HrAttWifi;
import com.huake.erp.hr.util.attendance.HrAttWifiUtil;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupWifiReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWifiRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 行政考勤组版本Wi-Fi冻结明细服务。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Slf4j
@Service
public class HrAttGroupWifiService extends ServiceImpl<HrAttGroupWifiMapper, HrAttGroupWifi> {

    @Resource
    private HrAttWifiService hrAttWifiService;
    @Resource
    private HrAttGroupVersionMapper versionMapper;

    /**
     * 读取明确组版本的冻结展示明细。
     *
     * @param groupId 组版本ID
     * @param orgId   组织ID
     * @return 冻结展示明细
     */
    public List<HrAttGroupWifiRespVo> selectWifiRespVo(Long groupId, Long orgId) {
        return baseMapper.selectWifiRespVo(groupId, orgId);
    }

    /**
     * 读取明确组版本的原始明细。
     *
     * @param groupId 组版本ID
     * @param orgId   组织ID
     * @return 版本明细
     */
    public List<HrAttGroupWifi> listByGroupId(Long groupId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttGroupWifi>()
                .eq(HrAttGroupWifi::getGroupVersionId, groupId)
                .eq(HrAttGroupWifi::getOrgId, orgId));
    }

    /**
     * 读取明确组版本集合的原始明细。
     *
     * @param groupIds 组版本ID集合
     * @param orgId    组织ID
     * @return 版本明细
     */
    public List<HrAttGroupWifi> listByGroupIds(List<Long> groupIds, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttGroupWifi>()
                .in(HrAttGroupWifi::getGroupVersionId, groupIds)
                .eq(HrAttGroupWifi::getOrgId, orgId));
    }

    /**
     * 清理明确版本的明细，仅用于未提交创建过程。
     *
     * @param groupId 组版本ID
     * @param orgId   组织ID
     */
    public void removeByGroupId(Long groupId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttGroupWifi>()
                .eq(HrAttGroupWifi::getGroupVersionId, groupId)
                .eq(HrAttGroupWifi::getOrgId, orgId));
    }

    /**
     * 统计来源在所有版本中的关联数量，不用作实时引用预检。
     *
     * @param orgId  组织ID
     * @param wifiId 共享来源ID
     * @return 关联行数
     */
    public long countInOrgByWifiId(Long orgId, Long wifiId) {
        return count(new LambdaQueryWrapper<HrAttGroupWifi>()
                .eq(HrAttGroupWifi::getOrgId, orgId)
                .eq(HrAttGroupWifi::getWifiId, wifiId));
    }

    /**
     * 一次性取回组织内仍被引用的Wi-Fi采集ID（用于级联删除判断，避免逐条 COUNT）。
     *
     * @param orgId   组织ID
     * @param wifiIds 待判断的采集ID集合
     * @return 仍被引用的采集ID（引用行 delete_flag=0 即视为被引用）
     */
    public Set<Long> listReferencedWifiIds(Long orgId, Collection<Long> wifiIds) {
        if (CollUtil.isEmpty(wifiIds)) {
            return Collections.emptySet();
        }
        return list(new LambdaQueryWrapper<HrAttGroupWifi>()
                .eq(HrAttGroupWifi::getOrgId, orgId)
                .in(HrAttGroupWifi::getWifiId, wifiIds))
                .stream()
                .map(HrAttGroupWifi::getWifiId)
                .collect(Collectors.toSet());
    }

    /**
     * 保存考勤组Wi-Fi引用（wifiId空=APP现场采集，先upsert采集行再建引用；组内BSSID去重）。
     *
     * @param groupId  考勤组行ID
     * @param wifis    Wi-Fi请求列表
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @param userId   操作人ID
     * @param now      当前时间
     * @return 本次入库的采集ID列表（用于级联删除判断）
     */
    public List<Long> saveByGroupId(Long groupId, List<HrAttGroupWifiReqVo> wifis,
                                    Long orgId, Long tenantId, Long userId, Date now) {
        if (CollUtil.isEmpty(wifis)) {
            return new ArrayList<>();
        }
        Set<Long> wifiIdSeen = new HashSet<>();
        List<HrAttGroupWifi> entities = new ArrayList<>();
        List<Long> savedWifiIds = new ArrayList<>();
        for (HrAttGroupWifiReqVo w : wifis) {
            Long wifiId;
            if (w.getWifiId() != null) {
                wifiId = w.getWifiId();
            } else {
                wifiId = hrAttWifiService.collect(HrAttDayCalcService.buildUser(tenantId, orgId, userId), w, groupId, now);
            }
            if (!wifiIdSeen.add(wifiId)) {
                throw new ServiceException(HrErrorCode.HR_ATT_WIFI_GROUP_DUPLICATE);
            }
            HrAttGroupWifi entity = new HrAttGroupWifi();
            entity.setGroupVersionId(groupId);
            entity.setWifiId(wifiId);
            entity.setCreateBy(userId);
            entity.setCreateTime(now);
            entity.setOrgId(orgId);
            entity.setTenantId(tenantId);
            entities.add(entity);
            savedWifiIds.add(wifiId);
        }
        Map<Long, HrAttWifi> frozen = hrAttWifiService.listByIds(savedWifiIds).stream()
                .filter(wifi -> Objects.equals(wifi.getOrgId(), orgId))
                .collect(Collectors.toMap(HrAttWifi::getId, Function.identity()));
        entities.forEach(entity -> {
            HrAttWifi wifi = frozen.get(entity.getWifiId());
            if (wifi == null) {
                throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
            }
            // 已有采集引用也必须重新校验，防止历史无效值进入新的生效版本。
            HrAttWifiUtil.requireValidSsid(wifi.getSsid());
            entity.setSsid(wifi.getSsid());
            entity.setBssid(HrAttWifiUtil.requireValidBssid(wifi.getBssid()));
        });
        saveBatch(entities);
        return savedWifiIds;
    }
}
