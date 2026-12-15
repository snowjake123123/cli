package com.huake.erp.file.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.file.service.SysFileManagerService;
import com.huake.erp.file.vo.req.FileManagePageReqVo;
import com.huake.erp.file.vo.resp.FileCountRespVo;
import com.huake.erp.file.vo.resp.FileFunnelRespVo;
import com.huake.erp.file.vo.resp.FileManagePageRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 文件后台管理
 *
 * @author zhangfan
 * @since 2024-05-22
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.FILES + "manage")
@Api(tags = "文件管理")
public class SysFileManageController {

    @Resource
    private SysFileManagerService fileManagerService;

    /**
     * 文件管理-获取所有文件列表信息
     *
     * @param req 请求参数
     * @return 文件列表信息
     */
    @ApiOperation("文件管理-获取文件列表信息")
    @PostMapping("page/allFile")
    public BaseResult<Page<FileManagePageRespVo>> queryAllFilePage(@RequestBody FileManagePageReqVo req) {
        return fileManagerService.queryAllFilePage(req);
    }

    @ApiOperation("文件管理-创建人漏斗")
    @PostMapping("funnel/creator")
    public BaseResult<List<UserIdName>> creatorFunnel(@RequestBody FileManagePageReqVo req) {
        return fileManagerService.creatorFunnel(req);
    }


    /**
     * 文件管理-获取各类型文件个数
     *
     * @return 各类型文件个数
     */
    @ApiOperation("文件管理-获取各类型文件个数")
    @PostMapping("file/count")
    public BaseResult<FileCountRespVo> queryFileCount(@RequestBody FileManagePageReqVo req) {
        return fileManagerService.queryFileCount(req);
    }


    /**
     * 获取漏斗数据
     *
     * @return 漏斗数据
     */
    @ApiOperation("获取漏斗数据")
    @PostMapping("/all/funnel")
    public BaseResult<FileFunnelRespVo> funnel(@RequestBody FileManagePageReqVo req) {
        return fileManagerService.funnel(req);
    }

}

