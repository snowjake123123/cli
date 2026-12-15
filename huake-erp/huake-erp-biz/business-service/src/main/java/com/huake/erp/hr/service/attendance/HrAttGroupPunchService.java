package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.annotation.attendance.HrAttLog;
import com.huake.erp.hr.dao.attendance.HrAttGroupMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupPlace;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttGroupWifi;
import com.huake.erp.hr.entity.attendance.HrAttPlace;
import com.huake.erp.hr.entity.attendance.HrAttWifi;
import com.huake.erp.hr.enums.attendance.HrAttGroupPunchModeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.hr.util.attendance.HrAttWifiUtil;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupPlaceReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupWifiReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPlaceSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttWifiSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPlaceRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPunchDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWifiRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 行政考勤组定位维护：共用主档版本CAS，A阶段兼容现有身份行和待生效行。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Slf4j
@Service
public class HrAttGroupPunchService {

    @Resource
    private HrAttGroupMapper hrAttGroupMapper;
    @Resource
    private HrAttGroupService hrAttGroupService;
    @Resource
    private HrAttGroupPlaceService hrAttGroupPlaceService;
    @Resource
    private HrAttGroupWifiService hrAttGroupWifiService;
    @Resource
    private HrAttPlaceService hrAttPlaceService;
    @Resource
    private HrAttWifiService hrAttWifiService;

    @Resource
    private HrAttGroupVersionService versionService;
    @Resource
    private HrAttGroupVersionStore versionStore;

    // ==================== 查询 ====================

    /**
     * 维护页回显（GPS/Wi-Fi 开关 + 地点/Wi-Fi 引用集合 + 并发凭据，PRD §3.5 打开时记录版本）。
     *
     * @param orgId   组织ID
     * @param groupId 考勤组ID
     * @return 维护回显
     */
    public BaseResult<HrAttGroupPunchDetailRespVo> punchDetail(Long orgId, Long groupId) {
        HrAttGroup group = requireGroup(orgId, groupId);
        HrAttGroupPunchDetailRespVo resp = new HrAttGroupPunchDetailRespVo();
        resp.setGroupId(group.getId());
        resp.setGpsPunchFlag(group.getGpsPunchFlag());
        resp.setWifiPunchFlag(group.getWifiPunchFlag());
        resp.setVersionNo(group.getVersionNo());
        resp.setPendingFlag(group.getEffectiveTime() != null && group.getEffectiveTime().after(new Date()) ? 1 : 0);
        resp.setPlaces(buildPlaceResp(group.getGroupVersionId(), orgId));
        resp.setWifis(buildWifiResp(group.getGroupVersionId(), orgId));
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 保存组内 GPS 配置（开关 + 地点引用集合；窗口期双写身份行与影子行）。
     *
     * @param user  当前用户
     * @param reqVo 保存请求
     * @return 操作结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.GROUP, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttGroupService.class, method = "detail", nameField = "groupName",
            idField = "groupId", summary = "修改考勤组GPS设置")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> savePlaceConfig(SimpleUserInfo user, HrAttPlaceSaveReqVo reqVo) {
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        Long userId = user.getUserId();
        versionService.lockOrganization(orgId);
        HrAttGroup group = requireGroup(orgId, reqVo.getGroupId());
        if (!isZeroOrOne(reqVo.getGpsPunchFlag())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 1. 组内重叠校验 + inline 新地点校验（PRD 3.2.8.2 场景1/2 阻止）
        hrAttGroupService.validatePlaceOverlap(reqVo.getPlaces());
        Date now = new Date();
        // 2. 主档 CAS：定位维护与整组保存共用 version_no（方案 4.4）
        casPunchFields(group, user, reqVo.getVersionNo());
        // 3. 解析地点引用（inline 先入组织级地点库）
        List<HrAttGroupPlace> places = resolvePlaces(orgId, tenantId, userId, reqVo.getPlaces(), now);
        // 4. 重写身份行地点引用 + 更新开关/冗余列/版本
        group.setGpsPunchFlag(reqVo.getGpsPunchFlag());
        saveVersion(group, places, null, user);
        return BaseResult.ofSuccess();
    }

    /**
     * 保存组内 Wi-Fi 配置（开关 + Wi-Fi 引用集合）。
     *
     * @param user  当前用户
     * @param reqVo 保存请求
     * @return 操作结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.GROUP, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttGroupService.class, method = "detail", nameField = "groupName",
            idField = "groupId", summary = "修改考勤组Wi-Fi设置")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> saveWifiConfig(SimpleUserInfo user, HrAttWifiSaveReqVo reqVo) {
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        Long userId = user.getUserId();
        HrAttGroup group = requireGroup(orgId, reqVo.getGroupId());
        if (!isZeroOrOne(reqVo.getWifiPunchFlag())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Date now = new Date();
        // 1. 与整组保存共用客户端版本，冲突时整笔事务回滚。
        casPunchFields(group, user, reqVo.getVersionNo());
        // 2. 解析 Wi-Fi 引用（inline 现场采集 upsert + 组内 BSSID 去重）
        List<HrAttGroupWifi> wifis = resolveWifis(orgId, tenantId, userId, reqVo.getWifis(), now, group.getGroupVersionId());
        // 3. 重写身份行 Wi-Fi 引用 + 级联删除采集 + 更新开关/冗余列/版本
        group.setWifiPunchFlag(reqVo.getWifiPunchFlag());
        saveVersion(group, null, wifis, user);
        return BaseResult.ofSuccess();
    }

    // ==================== 私有 ====================

    /**
     * 主档级 CAS：GPS/Wi-Fi 保存使用客户端提交的 versionNo 参与更新条件并原子递增。
     *
     * <p>定位维护与整组保存共用主档版本，旧页面冲突后必须刷新。</p>
     *
     * @param group           身份行/稳定主档
     * @param user            当前用户
     * @param clientVersionNo 客户端提交的主档版本号
     */
    private void casPunchFields(HrAttGroup group, SimpleUserInfo user, Integer clientVersionNo) {
        if (clientVersionNo == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
        }
        int rows = hrAttGroupMapper.update(null, new LambdaUpdateWrapper<HrAttGroup>()
                .eq(HrAttGroup::getId, group.getId())
                .eq(HrAttGroup::getOrgId, user.getOrgId())
                .eq(HrAttGroup::getVersionNo, clientVersionNo)
                .eq(HrAttGroup::getDeleteFlag, NumberConstants.INTEGER_ZERO)
                .set(HrAttGroup::getVersionNo, clientVersionNo + 1)
                .set(HrAttGroup::getUpdateBy, user.getUserId())
                .set(HrAttGroup::getUpdateTime, new Date()));
        if (rows != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
        }
        group.setVersionNo(clientVersionNo + 1);
    }

    /**
     * 更新本次定位配置字段；版本已在前置 CAS 递增，不整行覆盖其他组设置。
     *
     * @param group 已完成 CAS 的考勤组
     * @param gpsFlag GPS 开关；为空表示不改
     * @param wifiFlag Wi-Fi 开关；为空表示不改
     * @param user 当前用户
     * @param now 本次保存时刻
     */


    /**
     * 解析地点引用：placeId 复用（校验组织），placeId 空 inline 入库（名称/经纬度必填校验）。
     */
    private List<HrAttGroupPlace> resolvePlaces(Long orgId, Long tenantId, Long userId,
                                                List<HrAttGroupPlaceReqVo> placeReqs, Date now) {
        if (CollUtil.isEmpty(placeReqs)) {
            return Collections.emptyList();
        }
        List<HrAttGroupPlace> result = new ArrayList<>();
        for (HrAttGroupPlaceReqVo req : placeReqs) {
            Long placeId;
            if (req.getPlaceId() != null) {
                placeId = req.getPlaceId();
            } else {
                if (StrUtil.isBlank(req.getPlaceName()) || StrUtil.isBlank(req.getAddress())
                        || req.getLongitude() == null || req.getLatitude() == null) {
                    throw new ServiceException(HrErrorCode.HR_ATT_PLACE_GEO_REQUIRED);
                }
                placeId = hrAttPlaceService.savePlace(orgId, tenantId, userId, req.getPlaceName(),
                        req.getAddress(), req.getLongitude(), req.getLatitude(), now);
            }
            HrAttGroupPlace ref = new HrAttGroupPlace();
            ref.setPlaceId(placeId);
            ref.setValidRangeMeter(req.getValidRangeMeter() == null ? 300 : req.getValidRangeMeter());
            result.add(ref);
        }
        return result;
    }

    /**
     * 解析 Wi-Fi 引用：wifiId 复用（校验组织），wifiId 空现场采集（ssid/bssid 必填、格式与组内去重）。
     */
    private List<HrAttGroupWifi> resolveWifis(Long orgId, Long tenantId, Long userId,
                                              List<HrAttGroupWifiReqVo> wifiReqs, Date now, Long groupId) {
        if (CollUtil.isEmpty(wifiReqs)) {
            return Collections.emptyList();
        }
        Set<Long> seen = new HashSet<>();
        List<HrAttGroupWifi> result = new ArrayList<>();
        for (HrAttGroupWifiReqVo req : wifiReqs) {
            Long wifiId;
            if (req.getWifiId() != null) {
                wifiId = req.getWifiId();
            } else {
                wifiId = hrAttWifiService.collect(HrAttDayCalcService.buildUser(tenantId, orgId, userId), req, groupId, now);
            }
            // 组内 BSSID 去重（PRD 3.2.8.3 同组按 BSSID 去重）
            if (!seen.add(wifiId)) {
                throw new ServiceException(HrErrorCode.HR_ATT_WIFI_GROUP_DUPLICATE);
            }
            HrAttGroupWifi ref = new HrAttGroupWifi();
            ref.setWifiId(wifiId);
            result.add(ref);
        }
        return result;
    }

    /**
     * 重写地点引用：先删旧引用（地点保留组织级库），再批量插入。
     */


    /**
     * 重写 Wi-Fi 引用：删旧引用，被移除且无其他组引用的采集级联删除，再批量插入（PRD 3.2.8.3）。
     */


    /**
     * 组内地点引用回显（含组织级地点详情，供地图展示）。
     */
    private List<HrAttGroupPlaceRespVo> buildPlaceResp(Long versionId, Long orgId) {
        return hrAttGroupPlaceService.selectPlaceRespVo(versionId, orgId);
    }

    /**
     * 组内 Wi-Fi 引用回显（含 SSID/BSSID）。
     */
    private List<HrAttGroupWifiRespVo> buildWifiResp(Long versionId, Long orgId) {
        return hrAttGroupWifiService.selectWifiRespVo(versionId, orgId);
    }

    private HrAttGroup requireGroup(Long orgId, Long groupId) {
        HrAttGroup group = hrAttGroupService.getById(groupId);
        if (group == null || !Objects.equals(group.getOrgId(), orgId)
                || NumberConstants.INTEGER_ONE.equals(group.getDeleteFlag())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        return group;
    }


    /**
     * 部分设置保存仍生成完整版本，沿用最新管理内容的生效日期和固定范围。
     */
    private void saveVersion(HrAttGroup group, List<HrAttGroupPlace> places, List<HrAttGroupWifi> wifis,
                             SimpleUserInfo user) {
        HrAttGroupVersion old = versionService.getById(group.getGroupVersionId());
        HrAttGroupSnapshot snapshot = versionService.decode(old);
        snapshot.setGroup(group);
        if (CollUtil.isNotEmpty(places)) {
            List<Long> ids = places.stream().map(HrAttGroupPlace::getPlaceId).toList();
            Map<Long, HrAttPlace> source = hrAttPlaceService.listByIdsInOrg(ids).stream()
                    .filter(row -> Objects.equals(row.getOrgId(), user.getOrgId())).collect(Collectors.toMap(HrAttPlace::getId, row -> row));
            places.forEach(row -> {
                HrAttPlace place = source.get(row.getPlaceId());
                if (place == null) {
                    throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
                }
                row.setPlaceName(place.getPlaceName());
                row.setAddress(place.getAddress());
                row.setLongitude(place.getLongitude());
                row.setLatitude(place.getLatitude());
            });
        }
        // null 表示本次不改地点；空集合仍需覆盖旧引用，只有查询要求集合非空。
        if (places != null) {
            snapshot.setPlaces(places);
        }
        if (CollUtil.isNotEmpty(wifis)) {
            List<Long> ids = wifis.stream().map(HrAttGroupWifi::getWifiId).toList();
            Map<Long, HrAttWifi> source = hrAttWifiService.listByIds(ids).stream()
                    .filter(row -> Objects.equals(row.getOrgId(), user.getOrgId())).collect(Collectors.toMap(HrAttWifi::getId, row -> row));
            wifis.forEach(row -> {
                HrAttWifi wifi = source.get(row.getWifiId());
                if (wifi == null) {
                    throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
                }
                // 新版本冻结前复核已有采集，非法值整笔事务回滚。
                HrAttWifiUtil.requireValidSsid(wifi.getSsid());
                row.setSsid(wifi.getSsid());
                row.setBssid(HrAttWifiUtil.requireValidBssid(wifi.getBssid()));
            });
        }
        // null 表示本次不改 Wi-Fi；空集合表示清空。
        if (wifis != null) {
            snapshot.setWifis(wifis);
        }
        group.setPunchMode(resolvePunchMode(group.getGpsPunchFlag(), group.getWifiPunchFlag()));
        LocalDate actionDay = HrAttBusinessDate.of(new Date());
        HrAttGroupVersion version = versionService.append(group, user, old.getEffectiveBusinessDate().isBefore(actionDay)
                ? actionDay : old.getEffectiveBusinessDate(), old.getEffectiveBusinessDate().isAfter(actionDay));
        versionStore.copyDetails(snapshot, version, user);
        versionService.complete(version, user);
    }

    private boolean isZeroOrOne(Integer value) {
        return value == null || value == 0 || value == 1;
    }

    private Integer resolvePunchMode(Integer gpsFlag, Integer wifiFlag) {
        if (gpsFlag != null && gpsFlag == 1 && wifiFlag != null && wifiFlag == 1) {
            return HrAttGroupPunchModeEnum.PLACE_WIFI.getCode();
        }
        if (gpsFlag != null && gpsFlag == 1) {
            return HrAttGroupPunchModeEnum.PLACE.getCode();
        }
        if (wifiFlag != null && wifiFlag == 1) {
            return HrAttGroupPunchModeEnum.WIFI.getCode();
        }
        return HrAttGroupPunchModeEnum.NONE.getCode();
    }
}
