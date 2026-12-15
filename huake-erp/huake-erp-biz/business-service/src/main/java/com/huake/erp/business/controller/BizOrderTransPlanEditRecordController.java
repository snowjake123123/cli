package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizOrderTransPlanEditRecord;
import com.huake.erp.business.service.BizOrderTransPlanEditRecordService;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditRecordReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

@Api(tags = "运输方案卡片修改记录")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "transPlan/editRecord")
public class BizOrderTransPlanEditRecordController {
    @Resource
    private BizOrderTransPlanEditRecordService recordService;

    @PostMapping
    public BaseResult<Page<BizOrderTransPlanEditRecord>> getPage(@Valid @RequestBody BizOrderTransPlanEditRecordReqVo reqVo) {
        return BaseResult.ofSuccess(recordService.getPage(reqVo));
    }
}
