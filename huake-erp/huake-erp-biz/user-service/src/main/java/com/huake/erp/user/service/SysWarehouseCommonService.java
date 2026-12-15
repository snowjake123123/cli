package com.huake.erp.user.service;

import cn.hutool.core.exceptions.UtilException;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.entity.SysCodeRuleBill;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.system.event.OrgWarehouseInitializedEvent;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysWarehouseCommonMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 仓库处理
 *
 * @author heyangyang
 * @since 2023-09-22
 */
@Service
@Slf4j
public class SysWarehouseCommonService extends ServiceImpl<SysWarehouseCommonMapper, SysWarehouse> {
    @Resource
    IService<SysCodeRuleBill> codeRuleBillService = SpringUtil.getBean("codeRuleBillService");

    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    /**
     * 初始化仓库信息
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    public void initWarehouse(Long tenantId, Long orgId) {
        log.info("Initialize the warehouse information\n");
        List<SysWarehouse> warehouseList = Lists.newArrayList();
        warehouseList.add(getWarehouse(tenantId, orgId, WarehouseTypeEnum.GIVEAWAYS, Boolean.TRUE));
        warehouseList.add(getWarehouse(tenantId, orgId, WarehouseTypeEnum.DEFECTIVE, Boolean.TRUE));
        warehouseList.add(getWarehouse(tenantId, orgId, WarehouseTypeEnum.FACTORY_DIRECT, Boolean.FALSE));
        warehouseList.add(getWarehouse(tenantId, orgId, WarehouseTypeEnum.STANDARD, Boolean.TRUE));
        saveBatch(warehouseList);
        publishInitializedEvent(tenantId, orgId, warehouseList);
    }

    /**
     * 初始化仓库信息
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    public void initFactoryDirectWarehouse(Long tenantId, Long orgId) {
        log.info("Initialize the warehouse information");
        List<SysWarehouse> warehouseList = Lists.newArrayList();
        warehouseList.add(getWarehouse(tenantId, orgId, WarehouseTypeEnum.FACTORY_DIRECT, Boolean.FALSE));
        saveBatch(warehouseList);
        publishInitializedEvent(tenantId, orgId, warehouseList);
    }

    /**
     * 初始化仓库落库后发布事件，由库存侧在事务提交后补推 WMS 仓库快照，
     * 弥补初始化建仓不走仓库维护入口、无同步派发的缺口。
     *
     * @param tenantId     租户id
     * @param orgId        组织id
     * @param warehouseList 本次初始化落库的仓库集合
     */
    private void publishInitializedEvent(Long tenantId, Long orgId, List<SysWarehouse> warehouseList) {
        applicationEventPublisher.publishEvent(new OrgWarehouseInitializedEvent(tenantId, orgId,
                warehouseList.stream().map(SysWarehouse::getWarehouseId).collect(Collectors.toList())));
    }

    /**
     * 获取仓库信息
     *
     * @param tenantId          租户id
     * @param orgId             组织id
     * @param warehouseTypeEnum 类型
     * @param show              是否展示 true 显示 false 不显示
     * @return 仓库信息
     */
    private SysWarehouse getWarehouse(Long tenantId, Long orgId, WarehouseTypeEnum warehouseTypeEnum, Boolean show) {
        SecurityUserInfo user = SecurityUtil.getUser();
        SysWarehouse sysWarehouse = new SysWarehouse();
        sysWarehouse.setWarehouseName(warehouseTypeEnum.getDescription());
        sysWarehouse.setWarehouseCode(warehouseTypeEnum.getCode());
        sysWarehouse.setWarehouseStatus(EnableDisableEnum.ENABLE.getValue());
        sysWarehouse.setWarehouseType(warehouseTypeEnum.getValue());
        sysWarehouse.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        sysWarehouse.setIsShow(show);
        if (Objects.equals(warehouseTypeEnum.getValue(), WarehouseTypeEnum.STANDARD.getValue())) {
            sysWarehouse.setWarehouseId(IdWorker.getId());
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.WAREHOUSE, BizSourceBillTypeEnum.ORG_WAREHOUSE, sysWarehouse.getWarehouseId(),
                    sysWarehouse.getWarehouseCode(), orgId, tenantId);
            try {
                sysWarehouse.setWarehouseCode(ReflectUtil.invoke(codeRuleBillService, "getCodeAndValidRepeat", paramVo));
            } catch (UtilException e) {
                if (e.getCause().getCause() != null) {
                    Throwable cause = e.getCause().getCause();
                    if (cause instanceof ServiceException se) {
                        throw se;
                    }
                }
                throw new ServiceException(CommonErrorCode.CODE_RULE_GENERATE_ERROR, e);
            }
        }
        sysWarehouse.setCreateBy(user.getUserId());
        sysWarehouse.setPositionManagement(EnableDisableEnum.DISABLE.getValue());
        sysWarehouse.setCreateTime(new Date());
        sysWarehouse.setUpdateBy(user.getUserId());
        sysWarehouse.setUpdateTime(new Date());
        sysWarehouse.setOrgId(orgId);
        sysWarehouse.setTenantId(tenantId);
        return sysWarehouse;
    }
}
