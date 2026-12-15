package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttGroupPlaceMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroupPlace;
import com.huake.erp.hr.entity.attendance.HrAttPlace;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupPlaceReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPlaceRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 行政考勤组版本地点冻结明细服务。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Slf4j
@Service
public class HrAttGroupPlaceService extends ServiceImpl<HrAttGroupPlaceMapper, HrAttGroupPlace> {

    @Resource
    private HrAttPlaceService hrAttPlaceService;

    /**
     * 读取明确组版本的冻结展示明细。
     *
     * @param groupId 组版本ID
     * @param orgId   组织ID
     * @return 冻结展示明细
     */
    public List<HrAttGroupPlaceRespVo> selectPlaceRespVo(Long groupId, Long orgId) {
        return baseMapper.selectPlaceRespVo(groupId, orgId);
    }

    /**
     * 读取明确组版本的原始明细。
     *
     * @param groupId 组版本ID
     * @param orgId   组织ID
     * @return 版本明细
     */
    public List<HrAttGroupPlace> listByGroupId(Long groupId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttGroupPlace>()
                .eq(HrAttGroupPlace::getGroupVersionId, groupId)
                .eq(HrAttGroupPlace::getOrgId, orgId));
    }

    /**
     * 读取明确组版本集合的原始明细。
     *
     * @param groupIds 组版本ID集合
     * @param orgId    组织ID
     * @return 版本明细
     */
    public List<HrAttGroupPlace> listByGroupIds(List<Long> groupIds, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttGroupPlace>()
                .in(HrAttGroupPlace::getGroupVersionId, groupIds)
                .eq(HrAttGroupPlace::getOrgId, orgId));
    }

    /**
     * 统计来源在所有版本中的关联数量，不用作实时引用预检。
     *
     * @param orgId   组织ID
     * @param placeId 共享来源ID
     * @return 关联行数
     */
    public long countInOrgByPlaceId(Long orgId, Long placeId) {
        return count(new LambdaQueryWrapper<HrAttGroupPlace>()
                .eq(HrAttGroupPlace::getOrgId, orgId)
                .eq(HrAttGroupPlace::getPlaceId, placeId));
    }

    /**
     * 一次性取回组织内仍被引用的地点ID（用于级联删除判断，避免逐条 COUNT）。
     *
     * @param orgId    组织ID
     * @param placeIds 待判断的地点ID集合
     * @return 仍被引用的地点ID（引用行 delete_flag=0 即视为被引用）
     */
    public Set<Long> listReferencedPlaceIds(Long orgId, Collection<Long> placeIds) {
        if (CollUtil.isEmpty(placeIds)) {
            return Collections.emptySet();
        }
        return list(new LambdaQueryWrapper<HrAttGroupPlace>()
                .eq(HrAttGroupPlace::getOrgId, orgId)
                .in(HrAttGroupPlace::getPlaceId, placeIds))
                .stream()
                .map(HrAttGroupPlace::getPlaceId)
                .collect(Collectors.toSet());
    }

    /**
     * 清理明确版本的明细，仅用于未提交创建过程。
     *
     * @param groupId 组版本ID
     * @param orgId   组织ID
     */
    public void removeByGroupId(Long groupId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttGroupPlace>()
                .eq(HrAttGroupPlace::getGroupVersionId, groupId)
                .eq(HrAttGroupPlace::getOrgId, orgId));
    }

    /**
     * 为新组版本冻结完整地点明细。
     *
     * @param groupId  新组版本ID
     * @param places   地点请求
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @param userId   操作人
     * @param now      创建时间
     * @return 来源地点ID集合
     */
    public List<Long> saveByGroupId(Long groupId, List<HrAttGroupPlaceReqVo> places,
                                    Long orgId, Long tenantId, Long userId, Date now) {
        if (CollUtil.isEmpty(places)) {
            return new ArrayList<>();
        }
        List<HrAttGroupPlace> entities = new ArrayList<>();
        List<Long> savedPlaceIds = new ArrayList<>();
        for (HrAttGroupPlaceReqVo p : places) {
            Long placeId;
            if (p.getPlaceId() != null) {
                placeId = p.getPlaceId();
            } else {
                if (StrUtil.isBlank(p.getPlaceName()) || StrUtil.isBlank(p.getAddress())
                        || p.getLongitude() == null || p.getLatitude() == null) {
                    throw new ServiceException(HrErrorCode.HR_ATT_PLACE_GEO_REQUIRED);
                }
                placeId = hrAttPlaceService.savePlace(orgId, tenantId, userId, p.getPlaceName(),
                        p.getAddress(), p.getLongitude(), p.getLatitude(), now);
            }
            HrAttGroupPlace entity = new HrAttGroupPlace();
            entity.setGroupVersionId(groupId);
            entity.setPlaceId(placeId);
            entity.setValidRangeMeter(p.getValidRangeMeter() == null ? 300 : p.getValidRangeMeter());
            entity.setCreateBy(userId);
            entity.setCreateTime(now);
            entity.setOrgId(orgId);
            entity.setTenantId(tenantId);
            entities.add(entity);
            savedPlaceIds.add(placeId);
        }
        Map<Long, HrAttPlace> frozen = hrAttPlaceService.listByIdsInOrg(savedPlaceIds).stream()
                .collect(Collectors.toMap(HrAttPlace::getId, Function.identity()));
        entities.forEach(entity -> {
            HrAttPlace place = frozen.get(entity.getPlaceId());
            if (place == null || !Objects.equals(place.getOrgId(), orgId)) {
                throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
            }
            entity.setPlaceName(place.getPlaceName());
            entity.setAddress(place.getAddress());
            entity.setLongitude(place.getLongitude());
            entity.setLatitude(place.getLatitude());
        });
        saveBatch(entities);
        return savedPlaceIds;
    }
}
