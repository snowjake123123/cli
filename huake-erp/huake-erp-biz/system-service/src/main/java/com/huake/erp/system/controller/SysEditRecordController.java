package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysEditRecord;
import com.huake.erp.model.system.vo.req.SysEditRecordReqVo;
import com.huake.erp.system.service.SysEditRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 修改记录表(SysEditRecord)表控制层
 *
 * @author kimi
 * @since 2023-02-13
 */
@RestController
@Api(tags = "修改记录表管理")
@RequestMapping(ApiUrlConstant.SYSTEM + "editRecord")
public class SysEditRecordController {
    /**
     * 服务对象
     */
    @Resource
    private SysEditRecordService sysEditRecordService;

    /**
     * 查询
     *
     * @param reqVo 修改记录分页筛选入参
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询修改记录表列表")
    public BaseResult<Page<SysEditRecord>> getEditRecordList(@RequestBody SysEditRecordReqVo reqVo) {
        return sysEditRecordService.getEditRecordByDataId(reqVo);
    }
}

