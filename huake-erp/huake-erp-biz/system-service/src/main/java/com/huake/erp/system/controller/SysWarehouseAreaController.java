package com.huake.erp.system.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouseArea;
import com.huake.erp.model.system.vo.req.SysWarehouseAreaUpsertVo;
import com.huake.erp.system.service.SysWarehouseAreaService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 仓库信息表 服务类
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "/warehouse/area")
@Api(tags = "仓库区域管理")
public class SysWarehouseAreaController {

    @Resource
    private SysWarehouseAreaService sysWarehouseAreaService;

    /**
     * 新增/修改 仓库区域信息
     *
     * @param upsertVo 仓库区域信息
     * @return 是否成功
     */
    @PostMapping("upsert")
    @ApiOperation(value = "仓库区域新增/修改")
    @SysLog(value = "仓库区域新增/修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> upsert(@RequestBody @Validated SysWarehouseAreaUpsertVo upsertVo) {
        return sysWarehouseAreaService.upsert(upsertVo);
    }

    /**
     * 根据仓库信息获取仓库区域信息
     *
     * @param warehouseId 仓库id
     * @return 仓库区域信息
     */
    @GetMapping("/warehouse/{id}")
    @ApiOperation(value = "根据仓库信息获取仓库区域信息")
    public BaseResult<List<SysWarehouseArea>> list(@PathVariable("id") Long warehouseId) {
        return sysWarehouseAreaService.getSysWarehouseAreaByWarehouseId(warehouseId);
    }

    /**
     * 删除区域信息
     *
     * @param areaIds 区域id集合
     * @return 是否成功
     */
    @PostMapping("/delete")
    @ApiOperation(value = "删除区域信息")
    @SysLog(value = "删除区域信息", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> areaIds) {
        return sysWarehouseAreaService.delete(areaIds);
    }
}
