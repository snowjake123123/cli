package com.huake.erp.ops;

import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 运维管理-白名单请求接口
 *
 * @author xiaokang
 * @since 2024-12-25
 */
@RestController
@Api(tags = "运维管理")
@RequestMapping(ApiUrlConstant.OPS)
public class OpsRequestController {

    @Resource
    private SysFileService sysFileService;


    /**
     * 修复文件名称
     */
    @ApiOperation("修复文件名称")
    @GetMapping("repair/file/name")
    public BaseResult<Object> repairFileName() throws Exception {
        return sysFileService.repairFileName();
    }


}

