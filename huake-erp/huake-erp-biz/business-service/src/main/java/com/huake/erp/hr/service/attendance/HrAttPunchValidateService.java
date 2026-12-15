package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.entity.attendance.HrAttAntiCheat;
import com.huake.erp.hr.entity.attendance.HrAttCheatRecord;
import com.huake.erp.hr.entity.attendance.HrAttDeviceBind;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupPlace;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.enums.attendance.HrAttPunchMethodEnum;
import com.huake.erp.hr.util.attendance.HrAttWifiUtil;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchWriteContext;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchSubmitReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWifiRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * APP 打卡方式、设备和防作弊校验服务。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Slf4j
@Service
public class HrAttPunchValidateService {

    @Resource
    private HrAttGroupPlaceService hrAttGroupPlaceService;

    @Resource
    private HrAttGroupWifiService hrAttGroupWifiService;

    @Resource
    private HrAttAntiCheatService hrAttAntiCheatService;

    @Resource
    private HrAttDeviceBindService hrAttDeviceBindService;

    @Resource
    private HrAttCheatRecordService hrAttCheatRecordService;

    @Resource
    private SysFileService sysFileService;

    /**
     * 校验现场材料，首次、更新和自动打卡共用Wi-Fi优先、GPS回退规则。
     *
     * @param group 考勤组
     * @param reqVo 打卡请求
     * @param orgId 组织ID
     * @param context 服务端写入上下文，保存实际命中的方式
     * @return 服务端命中的地点名称
     */
    public String validateMethod(HrAttGroup group, HrAttPunchSubmitReqVo reqVo, Long orgId,
                                 HrAttPunchWriteContext context) {
        log.debug("校验打卡现场，orgId={}，groupVersionId={}，nodeId={}，operateType={}",
                orgId, group.getGroupVersionId(), reqVo.getNodeId(), reqVo.getOperateType());
        boolean fieldPunch = Integer.valueOf(1).equals(reqVo.getFieldFlag());
        // 先确认外勤可用，避免已关闭外勤时误提示补交照片。
        if (fieldPunch && !Integer.valueOf(1).equals(group.getFieldPunchFlag())) {
            throw new ServiceException(HrErrorCode.HR_ATT_FIELD_PUNCH_DISABLED);
        }
        validatePhotos(group, reqVo);
        context.setMethod(null);
        // 外勤打卡：不校验考勤点位置，走外勤材料校验
        if (fieldPunch) {
            validateFieldRemark(group, reqVo);
            return reqVo.getLocationName();
        }
        return matchOnSite(group, reqVo, orgId, context);
    }

    /**
     * 只尝试材料完整且组已开启、有有效明细的方式，两种均可用时Wi-Fi优先。
     *
     * @param group 当前生效组版本
     * @param reqVo 本次现场材料
     * @param orgId 可信组织ID
     * @param context 服务端写入上下文，成功后写入实际方式
     * @return 命中的地点名称
     */
    private String matchOnSite(HrAttGroup group, HrAttPunchSubmitReqVo reqVo, Long orgId,
                               HrAttPunchWriteContext context) {
        // 1. 两种材料都不可用时明确记录，仍分别输出两种方式的具体原因。
        if ((StrUtil.isBlank(reqVo.getWifiSsid()) || StrUtil.isBlank(reqVo.getWifiBssid()))
                && !validCoordinates(reqVo.getLongitude(), reqVo.getLatitude())) {
            log.info("打卡两种现场材料均不可用，orgId={}，groupVersionId={}，nodeId={}，deviceId={}，operateType={}",
                    orgId, group.getGroupVersionId(), reqVo.getNodeId(), reqVo.getDeviceId(), reqVo.getOperateType());
        }
        // 2. 仅在真实命中后确定方式，Wi-Fi失败才检查GPS，任何其他业务异常均不降级放行。
        if (tryWifi(group, reqVo, orgId)) {
            context.setMethod(HrAttPunchMethodEnum.WIFI.getCode());
            log.info("打卡范围命中Wi-Fi，groupVersionId={}，nodeId={}，deviceId={}，operateType={}，method=2，GPS=未尝试",
                    group.getGroupVersionId(), reqVo.getNodeId(), reqVo.getDeviceId(), reqVo.getOperateType());
            return reqVo.getLocationName();
        }
        HrAttGroupPlace place = tryLocation(group, reqVo, orgId);
        if (place != null) {
            context.setMethod(HrAttPunchMethodEnum.LOCATION.getCode());
            log.info("打卡范围命中GPS，groupVersionId={}，nodeId={}，deviceId={}，operateType={}，method=1，placeId={}，rangeMeter={}",
                    group.getGroupVersionId(), reqVo.getNodeId(), reqVo.getDeviceId(), reqVo.getOperateType(),
                    place.getPlaceId(), place.getValidRangeMeter());
            return place.getPlaceName();
        }
        throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_METHOD_NOT_MATCH);
    }

    /**
     * Wi-Fi先检查材料，再检查组开关及有效明细；不命中只返回false，不吞数据库或其他业务异常。
     *
     * @param group 当前生效组版本
     * @param reqVo 现场材料
     * @param orgId 可信组织ID
     * @return 是否命中组内Wi-Fi
     */
    private boolean tryWifi(HrAttGroup group, HrAttPunchSubmitReqVo reqVo, Long orgId) {
        String reason;
        Integer configured = null;
        if (StrUtil.isBlank(reqVo.getWifiSsid()) || StrUtil.isBlank(reqVo.getWifiBssid())) {
            reason = "WIFI_INPUT_INCOMPLETE：SSID或BSSID未提供";
        } else if (!Integer.valueOf(1).equals(group.getWifiPunchFlag())) {
            reason = "WIFI_DISABLED：生效组未开启Wi-Fi打卡";
        } else {
            // 请求中的系统占位值直接拒绝，不再降级为其他方式或写入有效打卡事实。
            HrAttWifiUtil.requireValidSsid(reqVo.getWifiSsid());
            String normalizedBssid = HrAttWifiUtil.requireValidBssid(reqVo.getWifiBssid());
            List<HrAttGroupWifiRespVo> wifis = hrAttGroupWifiService.selectWifiRespVo(group.getGroupVersionId(), orgId).stream()
                    .filter(wifi -> wifi != null && HrAttWifiUtil.isValidSsid(wifi.getSsid())
                            && HrAttWifiUtil.normalizeBssid(wifi.getBssid()) != null).toList();
            configured = wifis.size();
            if (configured == 0) {
                reason = "WIFI_NOT_CONFIGURED：生效组没有有效Wi-Fi明细";
            } else if (matchesWifi(wifis, reqVo.getWifiSsid(), normalizedBssid)) {
                return true;
            } else {
                reason = "WIFI_NOT_MATCHED：SSID与BSSID未命中同一条配置";
            }
        }
        log.info("打卡Wi-Fi未命中，groupVersionId={}，nodeId={}，deviceId={}，operateType={}，reason={}，validWifiCount={}",
                group.getGroupVersionId(), reqVo.getNodeId(), reqVo.getDeviceId(), reqVo.getOperateType(), reason, configured);
        return false;
    }

    /**
     * GPS仅在坐标合法、开关开启且存在有效地点时匹配范围，零经纬度仍是合法坐标。
     *
     * @param group 当前生效组版本
     * @param reqVo 现场材料
     * @param orgId 可信组织ID
     * @return 范围内最近地点，未命中为空
     */
    private HrAttGroupPlace tryLocation(HrAttGroup group, HrAttPunchSubmitReqVo reqVo, Long orgId) {
        String reason;
        Integer configured = null;
        if (reqVo.getLongitude() == null || reqVo.getLatitude() == null) {
            reason = "GPS_INPUT_INCOMPLETE：经度或纬度未提供";
        } else if (!validCoordinates(reqVo.getLongitude(), reqVo.getLatitude())) {
            reason = "GPS_INPUT_INVALID：经纬度不是有限数值或超出合法范围";
        } else if (!Integer.valueOf(1).equals(group.getGpsPunchFlag())) {
            reason = "GPS_DISABLED：生效组未开启GPS打卡";
        } else {
            List<HrAttGroupPlace> places = hrAttGroupPlaceService.listByGroupId(group.getGroupVersionId(), orgId).stream()
                    .filter(this::validPlace).toList();
            configured = places.size();
            if (configured == 0) {
                reason = "GPS_NOT_CONFIGURED：生效组没有有效GPS地点明细";
            } else {
                HrAttGroupPlace place = findLocation(places, reqVo.getLongitude(), reqVo.getLatitude());
                if (place != null) {
                    return place;
                }
                reason = "GPS_OUT_OF_RANGE：未进入任何配置地点的有效范围";
            }
        }
        log.info("打卡GPS未命中，groupVersionId={}，nodeId={}，deviceId={}，operateType={}，reason={}，validPlaceCount={}",
                group.getGroupVersionId(), reqVo.getNodeId(), reqVo.getDeviceId(), reqVo.getOperateType(), reason, configured);
        return null;
    }

    /**
     * 校验设备风险。
     *
     * @param orgId    组织ID
     * @param userId   用户ID
     * @param deviceId 设备标识
     * @return 风险位掩码
     */
    public int assessDeviceRisk(Long orgId, Long userId, String deviceId) {
        return assessDeviceRisk(orgId, userId, deviceId, listActiveBindings(orgId, userId));
    }

    /**
     * 使用调用方已查出的有效绑定评估设备风险，避免重复查询。
     *
     * @param orgId               组织ID
     * @param userId              用户ID
     * @param deviceId            设备标识
     * @param currentUserBindings 当前人员的全部有效绑定
     * @return 风险位掩码
     */
    public int assessDeviceRisk(Long orgId, Long userId, String deviceId,
                                List<HrAttDeviceBind> currentUserBindings) {
        HrAttAntiCheat config = hrAttAntiCheatService.getEffectiveByOrgId(orgId);
        if (!Integer.valueOf(1).equals(config.getEnabledFlag())) {
            return 0;
        }
        boolean currentDevice = currentUserBindings.stream()
                .anyMatch(bind -> Objects.equals(bind.getDeviceId(), deviceId));
        HrAttDeviceBind owner = hrAttDeviceBindService.findDeviceOwner(orgId, deviceId);
        boolean proxy = Integer.valueOf(1).equals(config.getProxyPunchFlag())
                && owner != null && !Objects.equals(owner.getUserId(), userId);
        boolean changed = Integer.valueOf(1).equals(config.getChangeDeviceFlag())
                && !currentUserBindings.isEmpty() && !currentDevice;
        return (proxy ? 1 : 0) | (changed ? 2 : 0);
    }

    /**
     * 校验自动打卡设备开关。
     *
     * @param orgId    组织ID
     * @param userId   用户ID
     * @param deviceId 设备标识
     */
    public void requireAutoEnabled(Long orgId, Long userId, String deviceId) {
        requireAutoEnabled(findActiveBinding(orgId, userId, deviceId));
    }

    /**
     * 使用调用方已查出的绑定校验自动打卡开关。
     *
     * @param bind 当前设备的有效绑定，可为空
     */
    public void requireAutoEnabled(HrAttDeviceBind bind) {
        if (bind == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_DEVICE_NOT_BOUND);
        }
        if (!Integer.valueOf(1).equals(bind.getAutoPunchFlag())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_AUTO_DISABLED);
        }
    }

    /**
     * 成功打卡后刷新或建立设备绑定。
     *
     * @param orgId         组织ID
     * @param tenantId      租户ID
     * @param userId        用户ID
     * @param employeeId    员工档案ID
     * @param deviceId      设备标识
     * @param deviceSummary 设备型号摘要
     */
    public void bindAfterSuccess(Long orgId, Long tenantId, Long userId, Long employeeId,
                                 String deviceId, String deviceSummary) {
        hrAttDeviceBindService.bindDevice(orgId, tenantId, userId, employeeId,
                deviceId, deviceSummary, null, true);
    }

    /**
     * 用户锁内复核资格，再在设备归属锁内记录风险和绑定；失效人员跳过设备后置处理。
     *
     * @param event 打卡事实
     * @param nodeId 节点ID
     * @param deviceId 设备标识
     * @param deviceSummary 设备型号
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void processDeviceAfterPunch(HrAttPunchEvent event, Long nodeId, String deviceId, String deviceSummary) {
        if (!hrAttDeviceBindService.lockAndCheckBindingUser(event.getTenantId(), event.getOrgId(), event.getUserId(),
                event.getEmployeeId())) {
            log.info("跳过失效人员的设备后置处理，eventId={}，orgId={}，userId={}",
                    event.getId(), event.getOrgId(), event.getUserId());
            return;
        }
        hrAttDeviceBindService.lockDevice(event.getTenantId(), event.getOrgId(), deviceId);
        HrAttDeviceBind owner = hrAttDeviceBindService.findDeviceOwner(event.getOrgId(), deviceId);
        int risk = assessDeviceRisk(event.getOrgId(), event.getUserId(), deviceId);
        HrAttActiveUserVo employee = new HrAttActiveUserVo();
        employee.setEmployeeId(event.getEmployeeId());
        employee.setEmployeeName(event.getEmployeeName());
        employee.setDeptId(event.getDeptId());
        employee.setDeptName(event.getDeptName());
        recordRisk(event, nodeId, employee, risk);
        if (owner == null || Objects.equals(owner.getUserId(), event.getUserId())) {
            bindAfterSuccess(event.getOrgId(), event.getTenantId(), event.getUserId(),
                    event.getEmployeeId(), deviceId, deviceSummary);
        }
    }

    /**
     * 保存疑似作弊记录，同日同类型已存在时保留首条。
     *
     * <p>PRD 3.7.3: 同一次打卡同时命中代打与换机时，只生成一条疑似作弊记录，
     * 主类型记为他人代打卡，附加说明为当前设备未绑定本人；不拦截打卡。</p>
     *
     * @param event    打卡事实
     * @param nodeId   节点ID
     * @param employee 员工快照
     * @param risk     风险位掩码（1他人代打卡 2更换手机打卡 3同时命中）
     */
    public void recordRisk(HrAttPunchEvent event, Long nodeId, HrAttActiveUserVo employee, int risk) {
        if (risk == 0) {
            return;
        }
        long exists = hrAttCheatRecordService.count(new LambdaQueryWrapper<HrAttCheatRecord>()
                .eq(HrAttCheatRecord::getOrgId, event.getOrgId())
                .eq(HrAttCheatRecord::getUserId, event.getUserId())
                .eq(HrAttCheatRecord::getAttendanceDate, event.getAttendanceDate())
                .eq(HrAttCheatRecord::getCheatType, risk));
        if (exists > 0) {
            return;
        }
        HrAttCheatRecord record = new HrAttCheatRecord();
        record.setUserId(event.getUserId());
        record.setEmployeeName(employee.getEmployeeName());
        record.setAttendanceDate(event.getAttendanceDate());
        record.setEmployeeId(employee.getEmployeeId());
        record.setPunchEventId(event.getId());
        record.setNodeId(nodeId);
        record.setCheatType(risk);
        record.setDeviceId(event.getDeviceId());
        if (risk == 3) {
            record.setResultNote("已记录（他人代打卡：当前设备未绑定本人）");
        } else if (risk == 1) {
            record.setResultNote("已记录（他人代打卡）");
        } else if (risk == 2) {
            record.setResultNote("已记录（更换手机打卡）");
        } else {
            record.setResultNote("已记录");
        }
        record.setCreateTime(new Date());
        record.setOrgId(event.getOrgId());
        record.setTenantId(event.getTenantId());
        hrAttCheatRecordService.save(record);
    }

    /**
     * 查询当前有效设备绑定。
     *
     * @param orgId    组织ID
     * @param userId   用户ID
     * @param deviceId 设备标识
     * @return 设备绑定
     */
    public HrAttDeviceBind findActiveBinding(Long orgId, Long userId, String deviceId) {
        return hrAttDeviceBindService.findActiveBinding(orgId, userId, deviceId);
    }

    /**
     * 查询当前人员的全部有效设备绑定。
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return 有效绑定列表
     */
    public List<HrAttDeviceBind> listActiveBindings(Long orgId, Long userId) {
        return hrAttDeviceBindService.listActiveBindings(orgId, userId);
    }

    /**
     * 共用地点范围匹配，保留最近优先、等距时较早创建优先的口径，不访问数据库。
     *
     * @param references 本组版本地点
     * @param longitude 合法经度
     * @param latitude 合法纬度
     * @return 范围内最近地点，未命中为空
     */
    private HrAttGroupPlace findLocation(List<HrAttGroupPlace> references, Double longitude, Double latitude) {
        // 批量取地点后按“距离升序 + 创建时间升序”选最近点，等距时取创建更早的地点（设计 9.1）
        HrAttGroupPlace nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (HrAttGroupPlace reference : references) {
            HrAttGroupPlace place = reference;
            if (!validPlace(place)) {
                continue;
            }
            double distance = HrAttPlaceService.distanceMeter(longitude, latitude,
                    place.getLongitude().doubleValue(), place.getLatitude().doubleValue());
            if (!Double.isFinite(distance) || distance > reference.getValidRangeMeter() || distance > nearestDistance) {
                continue;
            }
            boolean earlierCreated = nearest != null && distance == nearestDistance
                    && place.getCreateTime() != null && nearest.getCreateTime() != null
                    && place.getCreateTime().before(nearest.getCreateTime());
            if (nearest == null || distance < nearestDistance || earlierCreated) {
                nearest = place;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    /**
     * 手动与自动共用SSID精确、BSSID规范化后的双字段匹配，不访问数据库。
     *
     * @param wifis 本组版本有效Wi-Fi明细
     * @param ssid 完整的SSID
     * @param bssid 已规范化的请求BSSID
     * @return 是否命中同一条配置
     */
    private boolean matchesWifi(List<HrAttGroupWifiRespVo> wifis, String ssid, String bssid) {
        // 单条 JOIN 取出组内 Wi-Fi 的 SSID 与 BSSID，避免按 wifiId 逐条查询
        for (HrAttGroupWifiRespVo groupWifi : wifis) {
            if (groupWifi == null) {
                continue;
            }
            String configuredBssid = HrAttWifiUtil.normalizeBssid(groupWifi.getBssid());
            if (HrAttWifiUtil.isValidSsid(groupWifi.getSsid()) && configuredBssid != null
                    && ssid.equals(groupWifi.getSsid()) && bssid.equals(configuredBssid)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 坐标必须完整且为合法有限数值，防止NaN绕过距离比较。
     *
     * @param longitude 经度
     * @param latitude 纬度
     * @return 是否可用于范围匹配
     */
    private boolean validCoordinates(Double longitude, Double latitude) {
        return longitude != null && latitude != null && Double.isFinite(longitude) && Double.isFinite(latitude)
                && longitude >= -180 && longitude <= 180 && latitude >= -90 && latitude <= 90;
    }

    /**
     * 有效地点须包含合法坐标及非负范围，缺失或损坏的明细不参与匹配。
     *
     * @param place 本组版本地点明细
     * @return 是否有效
     */
    private boolean validPlace(HrAttGroupPlace place) {
        return place != null && place.getLongitude() != null && place.getLatitude() != null
                && place.getValidRangeMeter() != null && place.getValidRangeMeter() >= 0
                && validCoordinates(place.getLongitude().doubleValue(), place.getLatitude().doubleValue());
    }

    private void validateFieldRemark(HrAttGroup group, HrAttPunchSubmitReqVo reqVo) {
        // 外勤需审批时不在此预检流程配置：模型部署实例由协同模块按单据类型绑定，
        // 打卡链路无模型ID 可查。改为在打卡事务内发起流程时判定，
        // 未配置则抛 HR_ATT_FIELD_FLOW_NOT_CONFIGURED 并连同打卡事实一起回滚，
        // 不会留下「有事实无流程」的脏数据。
        if (Integer.valueOf(1).equals(group.getFieldRemarkFlag()) && StrUtil.isBlank(reqVo.getRemark())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
    }

    /**
     * 校验可选打卡照片及外勤必传照片。
     *
     * @param group 当前考勤组
     * @param reqVo 打卡请求
     */
    private void validatePhotos(HrAttGroup group, HrAttPunchSubmitReqVo reqVo) {
        BizFileReq fileReq = reqVo.getFileReq();
        List<SysFileRelated> files = fileReq == null || fileReq.getAddFileList() == null
                ? List.of() : fileReq.getAddFileList();
        if (fileReq != null && (CollUtil.isNotEmpty(fileReq.getDeleteIdList())
                || CollUtil.isNotEmpty(fileReq.getUpdateFileList()))) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        boolean required = Integer.valueOf(1).equals(reqVo.getFieldFlag())
                && Integer.valueOf(1).equals(group.getFieldPhotoFlag());
        if (files.isEmpty()) {
            if (required) {
                throw new ServiceException(HrErrorCode.HR_ATT_FIELD_PHOTO_REQUIRED);
            }
            return;
        }
        List<Long> fileIds = files.stream().filter(Objects::nonNull)
                .map(SysFileRelated::getFileId).filter(Objects::nonNull).toList();
        if (fileIds.size() != files.size() || fileIds.size() > 9
                || fileIds.size() != fileIds.stream().distinct().count()
                || sysFileService.selectUnDelFileByFileIds(fileIds).size() != fileIds.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
    }
}
