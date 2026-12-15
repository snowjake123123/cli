package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttGroupMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupWifiMapper;
import com.huake.erp.hr.dao.attendance.HrAttWifiMapper;
import com.huake.erp.hr.entity.attendance.HrAttWifi;
import com.huake.erp.hr.util.attendance.HrAttWifiUtil;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupWifiReqVo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.Objects;

/**
 * 行政考勤Wi-Fi采集（组织级）服务。
 *
 * <p>PC 只读，APP 现场采集；同一组织 BSSID 唯一（uk_ten_org_bssid），
 * 同 BSSID 重新采集按覆盖处理（SSID 变更需重采集，仅改备注不影响匹配，PRD 3.2.8.3）。</p>
 *
 * @author lwk
 * @since 2026-09-15
 */
@Service
@Slf4j
public class HrAttWifiService extends ServiceImpl<HrAttWifiMapper, HrAttWifi> {

    @Resource
    private HrAttGroupMapper groupMapper;
    @Resource
    private HrAttGroupWifiMapper groupWifiMapper;
    @Resource
    private HrAttGroupVersionService versionService;

    /**
     * 采集/更新组织级 Wi-Fi（按 BSSID upsert，保留 id）。
     *
     * @param user            组织与采集人身份
     * @param request         采集的名称、BSSID与备注
     * @param editedVersionId 本次正在替换的组版本，不跳过该组其他生效日期
     * @param now             采集时间
     * @return 采集行ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long collect(SimpleUserInfo user, HrAttGroupWifiReqVo request, Long editedVersionId, Date now) {
        String ssid = request.getSsid();
        // 保存前统一拦截系统无效占位值，并以规范化BSSID执行组织内upsert。
        HrAttWifiUtil.requireValidSsid(ssid);
        String bssid = HrAttWifiUtil.requireValidBssid(request.getBssid());
        Long orgId = user.getOrgId();
        versionService.lockOrganization(orgId);
        Long tenantId = user.getTenantId();
        Long userId = user.getUserId();
        String remark = request.getRemark();
        HrAttWifi exist = getOne(new LambdaQueryWrapper<HrAttWifi>()
                .eq(HrAttWifi::getOrgId, orgId)
                .eq(HrAttWifi::getBssid, bssid));
        if (exist != null) {
            boolean changed = !Objects.equals(exist.getSsid(), ssid) || !Objects.equals(exist.getRemark(), remark);
            exist.setSsid(ssid);
            exist.setRemark(remark);
            exist.setCollectBy(userId);
            exist.setCollectTime(now);
            exist.setUpdateBy(userId);
            exist.setUpdateTime(now);
            updateById(exist);
            if (changed) {
                versionService.refreshWifi(exist, user, editedVersionId);
                log.info("共享Wi-Fi配置传播完成，orgId={}, wifiId={}", orgId, exist.getId());
            }
            return exist.getId();
        }
        HrAttWifi wifi = new HrAttWifi();
        wifi.setSsid(ssid);
        wifi.setBssid(bssid);
        wifi.setRemark(remark);
        wifi.setCollectBy(userId);
        wifi.setCollectTime(now);
        wifi.setCreateBy(userId);
        wifi.setCreateTime(now);
        wifi.setUpdateBy(userId);
        wifi.setUpdateTime(now);
        wifi.setOrgId(orgId);
        wifi.setTenantId(tenantId);
        save(wifi);
        return wifi.getId();
    }

    /**
     * 校验 Wi-Fi 属于当前组织（引用合法性校验）。
     *
     * @param orgId  组织ID
     * @param wifiId 采集ID
     * @return 采集行
     */
    public HrAttWifi requireInOrg(Long orgId, Long wifiId) {
        HrAttWifi wifi = getById(wifiId);
        if (wifi == null || !Objects.equals(wifi.getOrgId(), orgId)) {
            return null;
        }
        return wifi;
    }
}
