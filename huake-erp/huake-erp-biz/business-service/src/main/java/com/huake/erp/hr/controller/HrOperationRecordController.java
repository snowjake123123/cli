package com.huake.erp.hr.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.entity.HrOperationRecord;
import com.huake.erp.hr.service.HrOperationRecordService;
import com.huake.erp.hr.vo.req.HrLevelRecordReqVo;
import com.huake.erp.hr.vo.req.HrPostRecordReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * HR操作记录查询 控制器
 *
 * @author lwk
 * @date 2026-06-05
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "operation/record")
@Api(tags = "HR操作记录接口")
public class HrOperationRecordController {

    @Resource
    private HrOperationRecordService hrOperationRecordService;

    @PostMapping("/post/page")
    @ApiOperation("岗位操作记录分页")
    public BaseResult<Page<HrOperationRecord>> postPage(@RequestBody HrPostRecordReqVo reqVo) {
        return hrOperationRecordService.getPostPage(reqVo);
    }

    @PostMapping("/level/page")
    @ApiOperation("职级操作记录分页")
    public BaseResult<Page<HrOperationRecord>> levelPage(@RequestBody HrLevelRecordReqVo reqVo) {
        return hrOperationRecordService.getLevelPage(reqVo);
    }
}
