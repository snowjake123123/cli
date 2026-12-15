package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.annotation.attendance.HrAttLog;
import com.huake.erp.hr.dao.attendance.HrAttAntiCheatMapper;
import com.huake.erp.hr.entity.attendance.HrAttAntiCheat;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.vo.req.attendance.HrAttAntiCheatSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttAntiCheatRespVo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Objects;

/**
 * 行政考勤防作弊配置服务。
 *
 * <p>组织级唯一配置（uk tenant_id + org_id），考勤组不可覆盖；
 * 命中疑似作弊只记录、不拦截打卡；保存成功后立即对当前组织全部考勤组的新打卡生效。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Service
public class HrAttAntiCheatService extends ServiceImpl<HrAttAntiCheatMapper, HrAttAntiCheat> {

    /**
     * 开关取值：0否
     */
    private static final int FLAG_OFF = 0;
    /**
     * 开关取值：1是
     */
    private static final int FLAG_ON = 1;
    /**
     * 默认可绑定设备数
     */
    private static final int DEFAULT_MAX_DEVICE_COUNT = 2;

    /**
     * 查询当前组织防作弊设置（无配置时返回默认开启配置）。
     *
     * @return 防作弊设置
     */
    public BaseResult<HrAttAntiCheatRespVo> detail() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttAntiCheat config = getEffectiveByOrgId(user.getOrgId());
        HrAttAntiCheatRespVo respVo = new HrAttAntiCheatRespVo();
        BeanUtil.copyProperties(config, respVo);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 查询防作弊配置实体（操作日志切面取快照用）。
     *
     * @param id 配置ID
     * @return 实体
     */
    public HrAttAntiCheat getById(Long id) {
        return baseMapper.selectById(id);
    }

    /**
     * 保存防作弊全局设置（组织级 upsert，保存后立即对全部考勤组生效）。
     *
     * @param reqVo 保存请求
     * @return 配置ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.ANTI_CHEAT, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttAntiCheatService.class, method = "detail", nameField = "", orgScoped = true,
            effectiveModeField = "", summary = "修改全局防作弊设置")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(HrAttAntiCheatSaveReqVo reqVo) {
        // 开启总开关时必须至少勾选一种判定类型
        if (Integer.valueOf(FLAG_ON).equals(reqVo.getEnabledFlag())
                && Integer.valueOf(FLAG_OFF).equals(reqVo.getProxyPunchFlag())
                && Integer.valueOf(FLAG_OFF).equals(reqVo.getChangeDeviceFlag())) {
            throw new ServiceException(HrErrorCode.HR_ATT_ANTICHEAT_RULE_REQUIRED);
        }
        if (reqVo.getMaxDeviceCount() == null || reqVo.getMaxDeviceCount() < 1 || reqVo.getMaxDeviceCount() > 10) {
            throw new ServiceException(HrErrorCode.HR_ATT_ANTICHEAT_DEVICE_COUNT_INVALID);
        }

        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Date now = new Date();
        HrAttAntiCheat config = getByOrgId(user.getOrgId());
        if (config == null) {
            config = new HrAttAntiCheat();
            // 配置主键与隔离字段完全由服务端决定，忽略客户端兼容字段
            BeanUtil.copyProperties(reqVo, config, "id", "orgId", "tenantId");
            config.setId(null);
            config.setOrgId(user.getOrgId());
            config.setTenantId(user.getTenantId());
            config.setCreateBy(user.getUserId());
            config.setCreateTime(now);
            config.setUpdateBy(user.getUserId());
            config.setUpdateTime(now);
            try {
                baseMapper.insert(config);
                return BaseResult.ofSuccess(config.getId());
            } catch (DuplicateKeyException e) {
                // 并发首次保存时另一请求已插入；锁定读取可绕过当前事务的一致性快照看到最新行
                config = getOne(new LambdaQueryWrapper<HrAttAntiCheat>()
                        .eq(HrAttAntiCheat::getOrgId, user.getOrgId())
                        .last("FOR UPDATE"), false);
                if (config == null) {
                    throw e;
                }
            }
        }
        updateCurrentOrg(config, reqVo, user, now);
        return BaseResult.ofSuccess(config.getId());
    }

    /**
     * 只更新当前登录组织的配置，客户端传入的主键、组织和租户均不参与覆盖。
     *
     * @param config 当前组织已存在的配置
     * @param reqVo  保存请求
     * @param user   当前登录用户
     * @param now    修改时间
     */
    private void updateCurrentOrg(HrAttAntiCheat config, HrAttAntiCheatSaveReqVo reqVo,
                                  SimpleUserInfo user, Date now) {
        BeanUtil.copyProperties(reqVo, config, "id", "orgId", "tenantId");
        config.setUpdateBy(user.getUserId());
        config.setUpdateTime(now);
        int updatedRows = baseMapper.update(config, new LambdaUpdateWrapper<HrAttAntiCheat>()
                .eq(HrAttAntiCheat::getId, config.getId())
                .eq(HrAttAntiCheat::getOrgId, user.getOrgId()));
        if (updatedRows != 1) {
            throw new ServiceException(CommonErrorCode.EDIT_FAIL);
        }
    }

    /**
     * 按组织ID获取有效防作弊配置；数据库无记录时返回统一的默认开启配置，不隐式写库。
     *
     * @param orgId 组织ID，可为 null
     * @return 已保存配置或默认配置
     */
    public HrAttAntiCheat getEffectiveByOrgId(Long orgId) {
        HrAttAntiCheat config = getByOrgId(orgId);
        return config == null ? buildDefaultConfig() : config;
    }

    /**
     * 构建防作弊默认配置，供运行时缺省读取与新组织初始化共用。
     *
     * @return 默认配置实体，主键、审计及隔离字段由调用方按场景处理
     */
    HrAttAntiCheat buildDefaultConfig() {
        HrAttAntiCheat config = new HrAttAntiCheat();
        config.setEnabledFlag(FLAG_ON);
        config.setProxyPunchFlag(FLAG_ON);
        config.setChangeDeviceFlag(FLAG_ON);
        config.setMaxDeviceCount(DEFAULT_MAX_DEVICE_COUNT);
        return config;
    }

    /**
     * 按组织ID取防作弊配置（保存与初始化判断是否存在时使用，不抛异常）。
     *
     * @param orgId 组织ID，可为 null
     * @return 配置，可为 null
     */
    public HrAttAntiCheat getByOrgId(Long orgId) {
        if (Objects.isNull(orgId)) {
            return null;
        }
        LambdaQueryWrapper<HrAttAntiCheat> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HrAttAntiCheat::getOrgId, orgId);
        // 唯一键保证组织级唯一，第二参 false 表示多条时取首条兜底
        return getOne(wrapper, false);
    }
}
