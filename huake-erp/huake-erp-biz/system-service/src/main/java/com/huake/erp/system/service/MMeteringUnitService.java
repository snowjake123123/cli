package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysMeteringUnit;
import com.huake.erp.model.system.entity.buildin.MMeteringUnit;
import com.huake.erp.model.system.vo.req.SysMeteringUnitReqVo;
import com.huake.erp.system.dao.MMeteringUnitMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 计量单位信息表(SysMeteringUnit)表服务实现类
 *
 * @author kimi
 * @since 2022-11-22
 */
@Service
public class MMeteringUnitService extends ServiceImpl<MMeteringUnitMapper, MMeteringUnit> {

    @Resource
    private SysMeteringUnitService sysMeteringUnitService;

    /**
     * 通过ID查询单条数据
     *
     * @param unitId 主键
     * @return 实例对象
     */
    public MMeteringUnit selectMeteringUnitById(Long unitId) {
        return baseMapper.selectMeteringUnitById(unitId);
    }

    /**
     * 分页查询
     *
     * @param sysMeteringUnit 筛选条件
     * @return 查询结果
     */
    public Page<MMeteringUnit> queryPage(SysMeteringUnitReqVo sysMeteringUnit) {
        return baseMapper.selectMeteringUnitList(sysMeteringUnit,
                new Page<>(sysMeteringUnit.getPageNum(), sysMeteringUnit.getPageSize()));
    }

    /**
     * 分页查询
     *
     * @param sysMeteringUnit 筛选条件
     * @return 查询结果
     */
    public List<MMeteringUnit> queryList(SysMeteringUnitReqVo sysMeteringUnit) {
        return baseMapper.selectMeteringUnitList(sysMeteringUnit);
    }

    /**
     * 新增数据
     *
     * @param meteringUnit 实例对象
     * @return 实例对象
     */
    public BaseResult<Integer> insert(MMeteringUnit meteringUnit) {
        if (checkMeteringUnitName(meteringUnit) > 0) {
            return BaseResult.ofFail(AdminErrorCode.METERING_UNIT_EXIST);
        }
        meteringUnit.setUnitId(IdWorker.getId());
        meteringUnit.setIsBuildIn(Boolean.TRUE);
        meteringUnit.setUnitStatus(EnableDisableEnum.ENABLE.getValue());
        return BaseResult.ofSuccess(baseMapper.insert(meteringUnit));
    }

    /**
     * 校验计量单位唯一性
     *
     * @param meteringUnit 计量单位
     * @return 是否唯一
     */
    private Long checkMeteringUnitName(MMeteringUnit meteringUnit) {
        return baseMapper.selectBuildIn(meteringUnit);
    }

    /**
     * 修改数据
     *
     * @param mMeteringUnit 实例对象
     * @return 实例对象
     */
    public BaseResult<Object> update(MMeteringUnit mMeteringUnit) {
        MMeteringUnit meteringUnit = getById(mMeteringUnit.getUnitId());
        if (Objects.isNull(meteringUnit)) {
            return BaseResult.ofFail(AdminErrorCode.METERING_UNIT_NOT_EXIST);
        }
        if (checkMeteringUnitName(mMeteringUnit) > 0) {
            return BaseResult.ofFail(AdminErrorCode.METERING_UNIT_EXIST);
        }
        BeanUtil.copyProperties(mMeteringUnit, meteringUnit);
        return BaseResult.ofSuccess(baseMapper.updateById(meteringUnit));
    }

    /**
     * 删除数据
     *
     * @param unitIds 主键
     * @return 是否成功
     */
    public BaseResult<Integer> deleteMeteringUnit(List<Long> unitIds) {
        if (CollUtil.isEmpty(unitIds)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        return BaseResult.ofSuccess(baseMapper.logicBatchDelete(unitIds));
    }

    /**
     * 启用和禁用
     *
     * @param reqVo 主键
     * @return 是否成功
     */
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        return QuickSqlUtil.enableOrDisable(reqVo, getBaseMapper(), "unit_status");
    }

    /**
     * 按中文名批量解析计量单位（自建优先、内置兜底），返回中文名到单位信息的映射。
     * 统一委托 {@link SysMeteringUnitService#resolveUnitEnNameMap(Map)}：
     * 组织内自建单位优先，内置单位剔除本组织已停用项；同中文名多候选时按自建优先取值。
     *
     * @param unitNameList 计量单位中文名集合
     * @return 中文名到单位信息（英文名/符号等）的映射，键为中文名
     */
    public Map<String, MMeteringUnit> getUnitEnNameMap(Set<String> unitNameList) {
        Map<String, MMeteringUnit> unitList = new HashMap<>();
        if (unitNameList == null || unitNameList.isEmpty()) {
            return unitList;
        }
        Map<String, String> cnToEnMap = new HashMap<>(unitNameList.size());
        unitNameList.forEach(cnName -> cnToEnMap.put(cnName, null));
        Map<String, SysMeteringUnit> resolvedMap = sysMeteringUnitService.resolveUnitEnNameMap(cnToEnMap);
        resolvedMap.forEach((cnName, unit) -> {
            MMeteringUnit meteringUnit = new MMeteringUnit();
            BeanUtil.copyProperties(unit, meteringUnit);
            unitList.put(cnName, meteringUnit);
        });
        return unitList;
    }
}
