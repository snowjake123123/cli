package com.huake.erp.system.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouseShelf;
import com.huake.erp.model.system.vo.req.SysWarehouseShelfUpsertVo;
import com.huake.erp.system.service.SysWarehouseShelfService;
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
 * 仓库货架信息表 服务类
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "/warehouse/shelf")
@Api(tags = "仓库货架管理")
public class SysWarehouseShelfController {

    @Resource
    private SysWarehouseShelfService sysWarehouseShelfService;

    /**
     * 新增/修改 仓库货架信息
     *
     * @param upsertVo 仓库货架信息
     * @return 是否成功
     */
    @PostMapping("upsert")
    @ApiOperation(value = "仓库货架新增/修改")
    @SysLog(value = "仓库货架新增/修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> upsert(@RequestBody @Validated SysWarehouseShelfUpsertVo upsertVo) {
        return sysWarehouseShelfService.upsert(upsertVo);
    }

    /**
     * 根据仓库区域id获取仓库货架信息
     *
     * @param warehouseAreaId 仓库区域id
     * @return 仓库货架信息
     */
    @GetMapping("/area/{id}")
    @ApiOperation(value = "根据仓库信息获取仓库区域信息")
    public BaseResult<List<SysWarehouseShelf>> list(@PathVariable("id") Long warehouseAreaId) {
        return sysWarehouseShelfService.getSysWarehouseAreaByWarehouseAreaId(warehouseAreaId);
    }

    /**
     * 删除货架信息
     *
     * @param shelfIds 货架id集合
     * @return 是否成功
     */
    @PostMapping("/delete")
    @ApiOperation(value = "删除货架信息")
    @SysLog(value = "删除货架信息", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> shelfIds) {
        return sysWarehouseShelfService.delete(shelfIds);
    }

}
