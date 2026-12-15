package com.huake.erp.co.controller;

import com.huake.erp.co.service.CoCollaborativeOfficeService;
import com.huake.erp.co.vo.req.plan.CoCollaborativeVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 协同办公关系 服务类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "rative")
@Api(tags = "协同办公关系")
public class CoCollaborativeOfficeController {

    @Resource
    private CoCollaborativeOfficeService collaborativeOfficeService;

    /**
     * 协同办公关系新增接口
     *
     * @param coCollaborativeVo 协同关系VO
     * @return 是否有错
     */
    @ApiOperation("协同办公关系新增")
    @PostMapping("/insert")
    @SysLog(value = "协同办公关系新增", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Validated @RequestBody CoCollaborativeVo coCollaborativeVo) {
        collaborativeOfficeService.insert(coCollaborativeVo);
        return BaseResult.ofSuccess();
    }


    /**
     * 协同办公关系删除接口
     *
     * @param coCollaborativeVo 协同办公关系删除VO
     * @return 协同办公关系删除接口
     */
    @ApiOperation("协同办公关系删除接口")
    @PostMapping("/delete")
    @SysLog(value = "协同办公关系删除接口", logType = LogEnumType.DEL)
    public BaseResult<Object> commentDelete(@Validated @RequestBody CoCollaborativeVo coCollaborativeVo) {
        collaborativeOfficeService.delete(coCollaborativeVo);
        return BaseResult.ofSuccess();
    }


}
