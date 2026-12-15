package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttPlaceMapper;
import com.huake.erp.hr.entity.attendance.HrAttPlace;
import com.huake.erp.hr.vo.resp.attendance.HrAttPlaceNearbyRespVo;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 行政考勤地点（组织级地点库）服务。
 *
 * <p>跨考勤组可复用；组内直接新增的地点同样入库（组织级），再建立组引用；
 * 20 米内跨组复用提示（PRD 3.2.8.2），组内不适用 20 米复用。</p>
 *
 * @author lwk
 * @since 2026-09-15
 */
@Service
public class HrAttPlaceService extends ServiceImpl<HrAttPlaceMapper, HrAttPlace> {

    /**
     * 跨组复用提示距离（米，PRD 3.2.8.2）。
     */
    private static final int REUSE_DISTANCE_METER = 20;

    /**
     * 组织内全部地点。
     *
     * @param orgId 组织ID
     * @return 地点列表
     */
    public List<HrAttPlace> listByOrgId(Long orgId) {
        return list(new LambdaQueryWrapper<HrAttPlace>()
                .eq(HrAttPlace::getOrgId, orgId));
    }

    /**
     * 按ID集合批量查询并校验全部属于当前组织（引用合法性校验）。
     *
     * @param orgId    组织ID
     * @param placeIds 地点ID集合
     * @return 地点列表
     */
    public List<HrAttPlace> listByIdsInOrg(List<Long> placeIds) {
        if (CollUtil.isEmpty(placeIds)) {
            return Collections.emptyList();
        }
        return listByIds(placeIds);
    }

    /**
     * 保存组织级地点（组内直接新增 / APP 采集共用，名称与经纬度在前置VO校验）。
     *
     * @param orgId     组织ID
     * @param tenantId  租户ID
     * @param userId    操作人ID
     * @param placeName 地点名称
     * @param address   详细地址
     * @param longitude 经度
     * @param latitude  纬度
     * @param now       创建时间
     * @return 新建地点ID
     */
    public Long savePlace(Long orgId, Long tenantId, Long userId, String placeName, String address,
                          BigDecimal longitude, BigDecimal latitude, java.util.Date now) {
        HrAttPlace place = new HrAttPlace();
        place.setPlaceName(placeName);
        place.setAddress(address);
        place.setLongitude(longitude);
        place.setLatitude(latitude);
        place.setCreateBy(userId);
        place.setCreateTime(now);
        place.setUpdateBy(userId);
        place.setUpdateTime(now);
        place.setOrgId(orgId);
        place.setTenantId(tenantId);
        save(place);
        return place.getId();
    }

    /**
     * 跨组 20 米复用提示：SQL动态查已引用地点ID（groupId为空不排除），Java侧做距离过滤与排序。
     *
     * @param orgId           组织ID
     * @param excludedGroupId 考勤组ID（为空不排除）
     * @param longitude       经度
     * @param latitude        纬度
     * @return 附近地点列表（按距离升序）
     */
    public List<HrAttPlaceNearbyRespVo> nearby(Long orgId, Long excludedGroupId,
                                               BigDecimal longitude, BigDecimal latitude) {
        List<HrAttPlaceNearbyRespVo> hrAttPlaces = baseMapper.selectPlaceIdsByExcludeGroupId(excludedGroupId, orgId);
        return hrAttPlaces.stream()
                .peek(p -> p.setDistance(distanceMeter(p.getLongitude(), p.getLatitude(), longitude, latitude)))
                .filter(p -> p.getDistance() <= REUSE_DISTANCE_METER)
                .sorted(Comparator.comparingDouble(HrAttPlaceNearbyRespVo::getDistance))
                .collect(Collectors.toList());
    }

    /**
     * Haversine 球面距离（米，double 版，供坐标已转 double 的调用方避免反复构造 BigDecimal）。
     *
     * @param lng1 经度1
     * @param lat1 纬度1
     * @param lng2 经度2
     * @param lat2 纬度2
     * @return 距离（米）
     */
    public static double distanceMeter(double lng1, double lat1, double lng2, double lat2) {
        double radius = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * radius * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /**
     * Haversine 球面距离（米，BigDecimal 版，委托 double 版计算）。
     *
     * @param lng1 经度1
     * @param lat1 纬度1
     * @param lng2 经度2
     * @param lat2 纬度2
     * @return 距离（米）
     */
    public static double distanceMeter(BigDecimal lng1, BigDecimal lat1, BigDecimal lng2, BigDecimal lat2) {
        return distanceMeter(lng1.doubleValue(), lat1.doubleValue(), lng2.doubleValue(), lat2.doubleValue());
    }
}