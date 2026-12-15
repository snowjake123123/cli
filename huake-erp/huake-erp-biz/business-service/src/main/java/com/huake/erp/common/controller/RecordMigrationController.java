package com.huake.erp.common.controller;

import com.huake.erp.common.service.RecordMigrationService;
import com.huake.erp.common.vo.req.RecordMigrationReqVo;
import com.huake.erp.common.vo.resp.RecordMigrationDetailRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 公共-跟进记录迁移控制器
 * 提供给前端调用执行各类型主体间档案记录的批量转移能力。
 */
@Api(tags = "公共-跟进记录迁移接口")
@RestController
@RequestMapping(ApiUrlConstant.COMMON + "followup/record/migration")
public class RecordMigrationController {

    @Resource
    private RecordMigrationService recordMigrationService;

    @ApiOperation(value = "执行记录迁移")
    @PostMapping("execute")
    public BaseResult<Void> executeMigration(@RequestBody @Validated RecordMigrationReqVo reqVo) {
        return recordMigrationService.executeMigration(reqVo);
    }

    @ApiOperation(value = "准备记录迁移")
    @PostMapping("countEstimated")
    public BaseResult<Integer> countEstimated(@RequestBody @Validated RecordMigrationReqVo reqVo) {
        return BaseResult.ofSuccess(recordMigrationService.prepareMigration(reqVo));
    }

    @ApiOperation(value = "查询迁移单详情（含预计迁移记录数量）")
    @GetMapping("detail")
    public BaseResult<RecordMigrationDetailRespVo> getDetail(@RequestParam Long migrationId) {
        return recordMigrationService.getDetail(migrationId);
    }
}
